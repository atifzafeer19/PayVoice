package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment
import java.util.UUID

class GenericUPIParser : PaymentParser {
    companion object {
        const val PACKAGE_NAME_BHIM = "in.org.npci.upiapp"
        const val SOURCE_APP_BHIM = "BHIM"
        const val SOURCE_APP_GENERIC = "UPI / Bank"
        const val CURRENCY_INR = "INR"

        private val INCOMING_REGEX = Regex(
            """\b(?:received|credited)\b""",
            RegexOption.IGNORE_CASE
        )
        private val OUTGOING_REGEX = Regex(
            """\b(?:sent|paid|debited|requested|request|declined|failed)\b""",
            RegexOption.IGNORE_CASE
        )
        private val SENDER_REGEX = Regex(
            """\bfrom\s+([A-Za-z0-9\s]+?)(?:\s+(?:via|on|for|ref|upi)\b|[.,;:(₹|]|\s+(?:rs\.?|inr)|\s*${'$'})""",
            RegexOption.IGNORE_CASE
        )
    }

    override fun canParse(packageName: String): Boolean {
        return packageName == PACKAGE_NAME_BHIM
    }

    override fun parse(notification: NotificationData): Payment? {
        val textCandidates = listOfNotNull(notification.text, notification.bigText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        if (textCandidates.isEmpty()) {
            return null
        }

        val fullText = textCandidates.joinToString(" ")

        if (OUTGOING_REGEX.containsMatchIn(fullText)) {
            return null
        }

        if (!INCOMING_REGEX.containsMatchIn(fullText)) {
            return null
        }

        val amount = AmountExtractor.extract(fullText) ?: return null

        val senderName = SENDER_REGEX.find(fullText)
            ?.groupValues
            ?.get(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val sourceApp = if (notification.packageName == PACKAGE_NAME_BHIM) {
            SOURCE_APP_BHIM
        } else {
            SOURCE_APP_GENERIC
        }

        return Payment(
            id = UUID.randomUUID().toString(),
            amount = amount,
            currency = CURRENCY_INR,
            senderName = senderName,
            sourceApp = sourceApp,
            transactionReference = null,
            receivedAt = notification.timestamp
        )
    }
}

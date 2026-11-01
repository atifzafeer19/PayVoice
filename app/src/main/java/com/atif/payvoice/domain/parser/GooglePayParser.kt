package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment
import java.util.UUID

class GooglePayParser : PaymentParser {
    companion object {
        const val PACKAGE_NAME = "com.google.android.apps.nbu.paisa.user"
        const val SOURCE_APP = "Google Pay"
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
        return packageName == PACKAGE_NAME
    }

    override fun parse(notification: NotificationData): Payment? {
        if (!canParse(notification.packageName)) {
            return null
        }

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

        return Payment(
            id = UUID.randomUUID().toString(),
            amount = amount,
            currency = CURRENCY_INR,
            senderName = senderName,
            sourceApp = SOURCE_APP,
            transactionReference = null,
            receivedAt = notification.timestamp
        )
    }
}

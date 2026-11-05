package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment
import java.util.UUID

class PhonePeParser : PaymentParser {
    companion object {
        const val PACKAGE_NAME = "com.phonepe.app"
        const val PACKAGE_NAME_CONSUMER = "com.phonepe.app"
        const val PACKAGE_NAME_BUSINESS = "com.phonepe.app.business"
        const val SOURCE_APP = "PhonePe"
        const val CURRENCY_INR = "INR"

        // Outgoing, requested, or failed payments: MUST BE IGNORED
        private val OUTGOING_REGEX = Regex(
            """\b(?:you\s+paid|paid\s+to|payment\s+to|you\s+sent|sent\s+to|debited|requested|request\s+from|declined|failed)\b|^paid\s+(?:₹|rs\.?|inr|\d)|^sent\s+(?:₹|rs\.?|inr|\d)""",
            RegexOption.IGNORE_CASE
        )

        // Real PhonePe format: "<Sender> has sent ₹<amount> to your bank account..."
        // Log examples: "PRITHA MAHINDAR has sent ₹80 to your bank account Indian Overseas Bank-6348"
        // Log examples: "SHRABANTI  KHAN has sent ₹300 to your bank account Indian Overseas Bank-6348"
        private val HAS_SENT_REGEX = Regex(
            """^([A-Za-z0-9\s]+?)\s+has\s+sent\s+(?:₹|\b(?:rs\.?|inr))\s*([\d,]+(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        )

        // Standard incoming keywords: "received", "credited", "money received", "payment received"
        private val INCOMING_KEYWORD_REGEX = Regex(
            """\b(?:received|credited|money\s+received|payment\s+received)\b""",
            RegexOption.IGNORE_CASE
        )

        // Sender extraction for "from <Sender>"
        private val SENDER_FROM_REGEX = Regex(
            """\bfrom\s+([A-Za-z0-9\s]+?)(?:\s+(?:via|on|for|ref|upi|to)\b|[.,;:(₹|]|\s+(?:rs\.?|inr)|\s*${'$'})""",
            RegexOption.IGNORE_CASE
        )
    }

    override fun canParse(packageName: String): Boolean {
        return packageName == PACKAGE_NAME_CONSUMER || packageName == PACKAGE_NAME_BUSINESS
    }

    override fun parse(notification: NotificationData): Payment? {
        if (!canParse(notification.packageName)) {
            return null
        }

        // Include title, text, and bigText so information in title is never missed
        val textCandidates = listOfNotNull(notification.title, notification.text, notification.bigText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        if (textCandidates.isEmpty()) {
            return null
        }

        val fullText = textCandidates.joinToString(" ")

        // Check if any candidate signals an outgoing/failed transaction
        for (candidate in textCandidates) {
            if (OUTGOING_REGEX.containsMatchIn(candidate)) {
                return null
            }
        }

        // 1. Try real PhonePe format: "<Sender> has sent ₹<amount> to your bank account..."
        for (candidate in textCandidates) {
            val hasSentMatch = HAS_SENT_REGEX.find(candidate)
            if (hasSentMatch != null) {
                val rawSender = hasSentMatch.groupValues[1].replace(Regex("\\s+"), " ").trim()
                val amountStr = hasSentMatch.groupValues[2].replace(",", "").trim()
                val amount = amountStr.toDoubleOrNull() ?: AmountExtractor.extract(candidate) ?: continue
                return Payment(
                    id = UUID.randomUUID().toString(),
                    amount = amount,
                    currency = CURRENCY_INR,
                    senderName = rawSender.takeIf { it.isNotEmpty() },
                    sourceApp = SOURCE_APP,
                    transactionReference = null,
                    receivedAt = notification.timestamp
                )
            }
        }

        // 2. Standard format: requires incoming keyword like "received" or "credited" or "money received"
        if (!INCOMING_KEYWORD_REGEX.containsMatchIn(fullText)) {
            return null
        }

        val amount = AmountExtractor.extract(fullText) ?: return null

        val senderName = SENDER_FROM_REGEX.find(fullText)
            ?.groupValues
            ?.get(1)
            ?.replace(Regex("\\s+"), " ")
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

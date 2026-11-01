package com.atif.payvoice.core.speech

import com.atif.payvoice.domain.model.Payment
import java.util.Locale

object AnnouncementBuilder {

    fun build(
        payment: Payment,
        includeSender: Boolean = true,
        includeAmount: Boolean = true
    ): String {
        val cleanSender = if (includeSender) {
            payment.senderName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

        return when {
            includeAmount && cleanSender != null -> {
                val formattedAmount = formatAmount(payment.amount)
                "Payment received. $formattedAmount rupees from $cleanSender."
            }
            includeAmount && cleanSender == null -> {
                val formattedAmount = formatAmount(payment.amount)
                "Payment received. $formattedAmount rupees."
            }
            !includeAmount && cleanSender != null -> {
                "Payment received from $cleanSender."
            }
            else -> {
                "Payment received."
            }
        }
    }

    private fun formatAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }
}

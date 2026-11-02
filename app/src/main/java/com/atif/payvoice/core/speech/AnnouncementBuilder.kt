package com.atif.payvoice.core.speech

import com.atif.payvoice.domain.model.Payment
import java.util.Locale
import kotlin.math.roundToLong

object AnnouncementBuilder {

    fun build(
        payment: Payment,
        includeSender: Boolean = true,
        includeAmount: Boolean = true,
        inWords: Boolean = false
    ): String {
        val cleanSender = if (includeSender) {
            payment.senderName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

        return when {
            includeAmount && cleanSender != null -> {
                val formattedAmountPhrase = formatAmountPhrase(payment.amount, inWords)
                "Payment received. $formattedAmountPhrase from $cleanSender."
            }
            includeAmount && cleanSender == null -> {
                val formattedAmountPhrase = formatAmountPhrase(payment.amount, inWords)
                "Payment received. $formattedAmountPhrase."
            }
            !includeAmount && cleanSender != null -> {
                "Payment received from $cleanSender."
            }
            else -> {
                "Payment received."
            }
        }
    }

    fun formatAmount(amount: Double, inWords: Boolean = false): String {
        return if (inWords) {
            val totalCents = (amount * 100.0).roundToLong()
            val rupees = totalCents / 100L
            val paise = totalCents % 100L
            val rupeesWords = NumberToWordsConverter.convertIntegerToWords(rupees)
            if (paise > 0L) {
                val paiseWords = NumberToWordsConverter.convertIntegerToWords(paise)
                "$rupeesWords and $paiseWords paise"
            } else {
                rupeesWords
            }
        } else if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }

    private fun formatAmountPhrase(amount: Double, inWords: Boolean): String {
        return if (inWords) {
            val totalCents = (amount * 100.0).roundToLong()
            val rupees = totalCents / 100L
            val paise = totalCents % 100L
            val rupeesWords = NumberToWordsConverter.convertIntegerToWords(rupees)
            if (paise > 0L) {
                val paiseWords = NumberToWordsConverter.convertIntegerToWords(paise)
                "$rupeesWords rupees and $paiseWords paise"
            } else {
                "$rupeesWords rupees"
            }
        } else {
            val formatted = formatAmount(amount, inWords = false)
            "$formatted rupees"
        }
    }
}

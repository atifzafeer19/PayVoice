package com.atif.payvoice.core.speech

import java.util.Locale
import kotlin.math.roundToLong

object NumberToWordsConverter {

    private val UNITS = arrayOf(
        "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen"
    )

    private val TENS = arrayOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    )

    /**
     * Converts a numeric payment amount to natural Indian English words.
     * Examples:
     * - 500.0 -> "five hundred"
     * - 1250.0 -> "one thousand two hundred and fifty"
     * - 150000.0 -> "one lakh fifty thousand"
     */
    fun convertIntegerToWords(amount: Long): String {
        if (amount == 0L) return "zero"
        if (amount < 0L) return "minus " + convertIntegerToWords(-amount)

        val parts = mutableListOf<String>()

        val crores = amount / 10_000_000L
        var remainder = amount % 10_000_000L
        if (crores > 0) {
            parts.add(convertUnderThousand(crores) + " crore")
        }

        val lakhs = remainder / 100_000L
        remainder %= 100_000L
        if (lakhs > 0) {
            parts.add(convertUnderThousand(lakhs) + " lakh")
        }

        val thousands = remainder / 1_000L
        remainder %= 1_000L
        if (thousands > 0) {
            parts.add(convertUnderThousand(thousands) + " thousand")
        }

        val hundreds = remainder / 100L
        val underHundred = remainder % 100L
        if (hundreds > 0) {
            parts.add(UNITS[hundreds.toInt()] + " hundred")
        }

        if (underHundred > 0) {
            val underHundredWords = convertUnderHundred(underHundred.toInt())
            if (parts.isNotEmpty()) {
                parts.add("and $underHundredWords")
            } else {
                parts.add(underHundredWords)
            }
        }

        return parts.joinToString(" ")
    }

    /**
     * Converts an amount with rupees and optional paise into natural speech words.
     * e.g., 500.0 -> "five hundred"
     * e.g., 500.50 -> "five hundred rupees and fifty paise"
     */
    fun convertAmountToSpeechWords(amount: Double): String {
        val totalCents = (amount * 100.0).roundToLong()
        val rupees = totalCents / 100L
        val paise = totalCents % 100L

        val rupeesWords = convertIntegerToWords(rupees)

        return if (paise > 0L) {
            val paiseWords = convertIntegerToWords(paise)
            "$rupeesWords rupees and $paiseWords paise"
        } else {
            rupeesWords
        }
    }

    private fun convertUnderThousand(n: Long): String {
        val hundreds = n / 100L
        val rem = (n % 100L).toInt()
        val parts = mutableListOf<String>()

        if (hundreds > 0) {
            parts.add(UNITS[hundreds.toInt()] + " hundred")
        }
        if (rem > 0) {
            val remWords = convertUnderHundred(rem)
            if (parts.isNotEmpty()) {
                parts.add("and $remWords")
            } else {
                parts.add(remWords)
            }
        }
        return parts.joinToString(" ")
    }

    private fun convertUnderHundred(n: Int): String {
        return if (n < 20) {
            UNITS[n]
        } else {
            val tens = TENS[n / 10]
            val unit = UNITS[n % 10]
            if (unit.isNotEmpty()) "$tens $unit" else tens
        }
    }
}

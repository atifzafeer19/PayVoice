package com.atif.payvoice.domain.parser

object AmountExtractor {
    private val AMOUNT_REGEX = Regex(
        """(?:₹|\b(?:rs\.?|inr))\s*((?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d+)?)(?:\s*/\s*-)?""",
        RegexOption.IGNORE_CASE
    )

    fun extract(text: String): Double? {
        if (text.isBlank()) return null
        val match = AMOUNT_REGEX.find(text) ?: return null
        val numberString = match.groupValues[1].replace(",", "").trim()
        return numberString.toDoubleOrNull()
    }
}

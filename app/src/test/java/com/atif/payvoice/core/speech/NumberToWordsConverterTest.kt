package com.atif.payvoice.core.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class NumberToWordsConverterTest {

    @Test
    fun `converts single digit numbers`() {
        assertEquals("zero", NumberToWordsConverter.convertIntegerToWords(0))
        assertEquals("one", NumberToWordsConverter.convertIntegerToWords(1))
        assertEquals("five", NumberToWordsConverter.convertIntegerToWords(5))
        assertEquals("nine", NumberToWordsConverter.convertIntegerToWords(9))
    }

    @Test
    fun `converts teens and double digits`() {
        assertEquals("ten", NumberToWordsConverter.convertIntegerToWords(10))
        assertEquals("eleven", NumberToWordsConverter.convertIntegerToWords(11))
        assertEquals("fifteen", NumberToWordsConverter.convertIntegerToWords(15))
        assertEquals("twenty", NumberToWordsConverter.convertIntegerToWords(20))
        assertEquals("twenty five", NumberToWordsConverter.convertIntegerToWords(25))
        assertEquals("ninety nine", NumberToWordsConverter.convertIntegerToWords(99))
    }

    @Test
    fun `converts hundreds`() {
        assertEquals("one hundred", NumberToWordsConverter.convertIntegerToWords(100))
        assertEquals("five hundred", NumberToWordsConverter.convertIntegerToWords(500))
        assertEquals("five hundred and fifty", NumberToWordsConverter.convertIntegerToWords(550))
        assertEquals("seven hundred and five", NumberToWordsConverter.convertIntegerToWords(705))
    }

    @Test
    fun `converts thousands`() {
        assertEquals("one thousand", NumberToWordsConverter.convertIntegerToWords(1000))
        assertEquals("one thousand two hundred and fifty", NumberToWordsConverter.convertIntegerToWords(1250))
        assertEquals("ten thousand five hundred", NumberToWordsConverter.convertIntegerToWords(10500))
        assertEquals("twenty five thousand", NumberToWordsConverter.convertIntegerToWords(25000))
    }

    @Test
    fun `converts lakhs in Indian system`() {
        assertEquals("one lakh", NumberToWordsConverter.convertIntegerToWords(100000))
        assertEquals("one lakh fifty thousand", NumberToWordsConverter.convertIntegerToWords(150000))
        assertEquals("twenty five lakh", NumberToWordsConverter.convertIntegerToWords(2500000))
    }

    @Test
    fun `converts crores in Indian system`() {
        assertEquals("one crore", NumberToWordsConverter.convertIntegerToWords(10000000))
        assertEquals("two crore fifty lakh", NumberToWordsConverter.convertIntegerToWords(25000000))
    }

    @Test
    fun `converts amount with paise`() {
        assertEquals("five hundred", NumberToWordsConverter.convertAmountToSpeechWords(500.0))
        assertEquals("five hundred rupees and fifty paise", NumberToWordsConverter.convertAmountToSpeechWords(500.50))
        assertEquals("one hundred rupees and five paise", NumberToWordsConverter.convertAmountToSpeechWords(100.05))
    }
}

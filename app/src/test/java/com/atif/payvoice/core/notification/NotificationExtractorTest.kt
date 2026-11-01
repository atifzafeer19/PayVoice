package com.atif.payvoice.core.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationExtractorTest {

    @Test
    fun `extract with all fields populated returns populated NotificationData`() {
        val packageName = "com.google.android.apps.nbu.paisa.user"
        val title: CharSequence = "Payment Received"
        val text: CharSequence = "Received ₹500 from Alice"
        val bigText: CharSequence = "Received ₹500 from Alice via UPI ref 1234567890"
        val timestamp = 1700000000000L
        val key = "0|com.google.android.apps.nbu.paisa.user|1|null|10001"

        val result = NotificationExtractor.extract(
            packageName = packageName,
            title = title,
            text = text,
            bigText = bigText,
            timestamp = timestamp,
            key = key
        )

        assertEquals(packageName, result.packageName)
        assertEquals("Payment Received", result.title)
        assertEquals("Received ₹500 from Alice", result.text)
        assertEquals("Received ₹500 from Alice via UPI ref 1234567890", result.bigText)
        assertEquals(timestamp, result.timestamp)
        assertEquals(key, result.key)
    }

    @Test
    fun `extract with null optional fields returns nulls in NotificationData`() {
        val packageName = "com.phonepe.app"
        val timestamp = 1700000001000L
        val key = "phonepe_key_123"

        val result = NotificationExtractor.extract(
            packageName = packageName,
            title = null,
            text = null,
            bigText = null,
            timestamp = timestamp,
            key = key
        )

        assertEquals(packageName, result.packageName)
        assertNull(result.title)
        assertNull(result.text)
        assertNull(result.bigText)
        assertEquals(timestamp, result.timestamp)
        assertEquals(key, result.key)
    }

    @Test
    fun `extract converts CharSequence objects to regular String`() {
        val charSequenceTitle: CharSequence = StringBuilder("Dynamic Title")
        val charSequenceText: CharSequence = StringBuilder("Dynamic Text")
        val charSequenceBigText: CharSequence = StringBuilder("Dynamic Big Text")

        val result = NotificationExtractor.extract(
            packageName = "net.one97.paytm",
            title = charSequenceTitle,
            text = charSequenceText,
            bigText = charSequenceBigText,
            timestamp = 1700000002000L,
            key = "paytm_key_456"
        )

        assertEquals("Dynamic Title", result.title)
        assertEquals("Dynamic Text", result.text)
        assertEquals("Dynamic Big Text", result.bigText)
    }

    @Test
    fun `extract handles empty CharSequence strings`() {
        val result = NotificationExtractor.extract(
            packageName = "com.example.bank",
            title = "",
            text = "",
            bigText = "",
            timestamp = 123456789L,
            key = "key_empty"
        )

        assertEquals("", result.title)
        assertEquals("", result.text)
        assertEquals("", result.bigText)
    }
}

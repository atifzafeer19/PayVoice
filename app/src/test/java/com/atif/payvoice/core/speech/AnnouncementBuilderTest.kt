package com.atif.payvoice.core.speech

import com.atif.payvoice.domain.model.Payment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementBuilderTest {

    @Test
    fun `build with whole amount and sender`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true)
        assertEquals("Payment received. 500 rupees from Rahul.", result)
    }

    @Test
    fun `build with decimal amount and sender`() {
        val payment = Payment(
            id = "1",
            amount = 500.50,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true)
        assertEquals("Payment received. 500.50 rupees from Rahul.", result)
    }

    @Test
    fun `build with decimal amount without extra trailing decimals`() {
        val payment = Payment(
            id = "1",
            amount = 1234.75,
            currency = "INR",
            senderName = "Amit",
            sourceApp = "PhonePe",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true)
        assertEquals("Payment received. 1234.75 rupees from Amit.", result)
    }

    @Test
    fun `build with amount only when includeSender is false`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = false, includeAmount = true)
        assertEquals("Payment received. 500 rupees.", result)
    }

    @Test
    fun `build with amount only when sender is null`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = null,
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true)
        assertEquals("Payment received. 500 rupees.", result)
        assertFalse(result.contains("null", ignoreCase = true))
    }

    @Test
    fun `build with amount only when sender is blank`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "   ",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true)
        assertEquals("Payment received. 500 rupees.", result)
    }

    @Test
    fun `build with sender only when includeAmount is false`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = false)
        assertEquals("Payment received from Rahul.", result)
    }

    @Test
    fun `build with neither amount nor sender when both are false`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = false, includeAmount = false)
        assertEquals("Payment received.", result)
    }

    @Test
    fun `build with neither amount nor sender when sender is null and amount is disabled`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = null,
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = false)
        assertEquals("Payment received.", result)
    }

    @Test
    fun `build uses default arguments`() {
        val payment = Payment(
            id = "1",
            amount = 100.0,
            currency = "INR",
            senderName = "Priya",
            sourceApp = "Paytm",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment)
        assertEquals("Payment received. 100 rupees from Priya.", result)
    }

    @Test
    fun `build trims sender name whitespace`() {
        val payment = Payment(
            id = "1",
            amount = 750.0,
            currency = "INR",
            senderName = "  Sunil Kumar  ",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment)
        assertEquals("Payment received. 750 rupees from Sunil Kumar.", result)
    }

    @Test
    fun `build with amount in words`() {
        val payment = Payment(
            id = "1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true, inWords = true)
        assertEquals("Payment received. five hundred rupees from Rahul.", result)
    }

    @Test
    fun `build with amount in words and paise`() {
        val payment = Payment(
            id = "1",
            amount = 1250.50,
            currency = "INR",
            senderName = "Priya",
            sourceApp = "PhonePe",
            transactionReference = null,
            receivedAt = 0L
        )
        val result = AnnouncementBuilder.build(payment, includeSender = true, includeAmount = true, inWords = true)
        assertEquals("Payment received. one thousand two hundred and fifty rupees and fifty paise from Priya.", result)
    }
}

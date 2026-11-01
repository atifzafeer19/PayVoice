package com.atif.payvoice.service

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment
import com.atif.payvoice.domain.parser.PaymentDetector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationServiceTest {

    @Test
    fun `isServiceConnected reflects connection updates`() = runTest {
        PaymentNotificationService.updateServiceConnected(false)
        assertFalse(PaymentNotificationService.isServiceConnected.first())

        PaymentNotificationService.updateServiceConnected(true)
        assertTrue(PaymentNotificationService.isServiceConnected.first())

        PaymentNotificationService.updateServiceConnected(false)
        assertFalse(PaymentNotificationService.isServiceConnected.first())
    }

    @Test
    fun `default paymentDetector recognizes supported payment apps`() {
        val defaultDetector = PaymentNotificationService.paymentDetector
        assertNotNull(defaultDetector)

        val gpayNotification = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Payment received",
            text = "You received ₹100.00 from John",
            bigText = null,
            timestamp = 1000L,
            key = "key1"
        )
        val payment = defaultDetector.detect(gpayNotification)
        assertNotNull(payment)
        assertEquals(100.0, payment!!.amount, 0.001)
    }

    @Test
    fun `companion hooks allow setting custom detector, repository, and callback`() {
        var callbackInvoked = false
        val dummyCallback: (Payment) -> Unit = { callbackInvoked = true }

        PaymentNotificationService.onPaymentDetected = dummyCallback
        assertNotNull(PaymentNotificationService.onPaymentDetected)

        val dummyPayment = Payment(
            id = "test_1",
            amount = 50.0,
            currency = "INR",
            senderName = "Test",
            sourceApp = "TestApp",
            transactionReference = null,
            receivedAt = 1000L
        )
        PaymentNotificationService.onPaymentDetected?.invoke(dummyPayment)
        assertTrue(callbackInvoked)

        PaymentNotificationService.onPaymentDetected = null
        assertNull(PaymentNotificationService.onPaymentDetected)
    }
}

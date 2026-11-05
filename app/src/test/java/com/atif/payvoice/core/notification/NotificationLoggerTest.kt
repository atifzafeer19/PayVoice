package com.atif.payvoice.core.notification

import android.content.Context
import com.atif.payvoice.domain.model.Payment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class NotificationLoggerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class MockContext(
        private val baseDir: File
    ) : android.content.ContextWrapper(null) {
        override fun getFilesDir(): File = baseDir
        override fun getExternalFilesDir(type: String?): File = File(baseDir, "external").apply { mkdirs() }
    }

    @Test
    fun `logNotification writes app id, title, and text to file`() {
        val baseDir = tempFolder.newFolder("logs_test_1")
        val context = MockContext(baseDir)

        val notification = NotificationData(
            packageName = "com.phonepe.app",
            title = "Payment Received",
            text = "Received ₹500 from Rahul",
            bigText = null,
            timestamp = 1700000000000L,
            key = "phonepe_key_1"
        )
        val payment = Payment(
            id = "p1",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "PhonePe",
            transactionReference = null,
            receivedAt = 1700000000000L
        )

        NotificationLogger.logNotification(context, notification, payment)

        val logContent = NotificationLogger.readLogs(context)
        assertTrue(logContent.contains("com.phonepe.app"))
        assertTrue(logContent.contains("Payment Received"))
        assertTrue(logContent.contains("Received ₹500 from Rahul"))
        assertTrue(logContent.contains("[DETECTED] Amount=₹500.0"))
    }

    @Test
    fun `logNotification records ignored result when payment is null`() {
        val baseDir = tempFolder.newFolder("logs_test_2")
        val context = MockContext(baseDir)

        val notification = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Cashback offer",
            text = "Earn up to ₹50 on your next scan",
            bigText = null,
            timestamp = 1700000000000L,
            key = "gpay_promo_1"
        )

        NotificationLogger.logNotification(context, notification, null, additionalInfo = "No payment pattern matched")

        val logContent = NotificationLogger.readLogs(context)
        assertTrue(logContent.contains("com.google.android.apps.nbu.paisa.user"))
        assertTrue(logContent.contains("Cashback offer"))
        assertTrue(logContent.contains("[IGNORED / NOT_DETECTED] - No payment pattern matched"))
    }

    @Test
    fun `logEvent records system connection events`() {
        val baseDir = tempFolder.newFolder("logs_test_3")
        val context = MockContext(baseDir)

        NotificationLogger.logEvent(context, "Service connected to Android OS")

        val logContent = NotificationLogger.readLogs(context)
        assertTrue(logContent.contains("[SYSTEM] Service connected to Android OS"))
    }

    @Test
    fun `clearLogs deletes log content`() {
        val baseDir = tempFolder.newFolder("logs_test_4")
        val context = MockContext(baseDir)

        NotificationLogger.logEvent(context, "Test entry before clear")
        assertTrue(NotificationLogger.readLogs(context).contains("Test entry before clear"))

        NotificationLogger.clearLogs(context)
        val afterClear = NotificationLogger.readLogs(context)
        assertFalse(afterClear.contains("Test entry before clear"))
        assertTrue(afterClear.contains("No notifications captured yet"))
    }
}

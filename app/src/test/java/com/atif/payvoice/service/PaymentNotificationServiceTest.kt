package com.atif.payvoice.service

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.core.speech.TextToSpeechEngine
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Locale

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PaymentNotificationServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class FakeTextToSpeechEngine : TextToSpeechEngine {
        val spokenItems = mutableListOf<SpokenItem>()
        var configuredRate: Float = 1.0f
        var stopped = false
        var shutDown = false

        data class SpokenItem(
            val text: CharSequence,
            val queueMode: Int,
            val params: Bundle?,
            val utteranceId: String,
            val rate: Float
        )

        override fun setLanguage(loc: Locale): Int = TextToSpeech.LANG_AVAILABLE

        override fun setSpeechRate(rate: Float): Int {
            configuredRate = rate
            return TextToSpeech.SUCCESS
        }

        override fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int {
            spokenItems.add(SpokenItem(text, queueMode, params, utteranceId, configuredRate))
            return TextToSpeech.SUCCESS
        }

        override fun stop(): Int {
            stopped = true
            return TextToSpeech.SUCCESS
        }

        override fun shutdown() {
            shutDown = true
        }
    }

    private fun createTestSpeechManager(fakeEngine: FakeTextToSpeechEngine): SpeechManager {
        val manager = SpeechManager(null) { _, _ -> fakeEngine }
        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)
        return manager
    }

    private fun createTestSettingsStorage(scope: CoroutineScope): SettingsLocalStorage {
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFolder.newFile("test_settings_${System.nanoTime()}.preferences_pb") }
        )
        return SettingsLocalStorage(testDataStore)
    }

    private fun createTestPaymentRepository(
        dispatcher: CoroutineDispatcher = Dispatchers.IO
    ): PaymentRepository {
        val dir = tempFolder.newFolder("payment_repo_${System.nanoTime()}")
        return PaymentRepository(PaymentLocalStorage(dir), dispatcher)
    }

    @After
    fun tearDown() {
        PaymentNotificationService.resetForTesting()
    }

    @Test
    fun `service can be instantiated`() {
        val service = PaymentNotificationService()
        assertNotNull(service)
    }

    @Test
    fun `onCreate safely executes in test environment`() {
        val service = PaymentNotificationService()
        service.onCreate()
        assertNotNull(PaymentNotificationService.paymentDetector)
    }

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

    @Test
    fun `payment detection triggers addPayment and speechManager announce`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)

        var notifiedPayment: Payment? = null
        PaymentNotificationService.onPaymentDetected = { notifiedPayment = it }

        val service = PaymentNotificationService(
            scopeOverride = backgroundScope,
            repositoryOverride = repository,
            settingsOverride = settingsStorage,
            speechOverride = speechManager
        )

        val notification = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Payment received",
            text = "You received ₹500.00 from Alice",
            bigText = null,
            timestamp = 1000L,
            key = "gpay_1"
        )

        service.processNotification(notification)?.join()
        advanceUntilIdle()

        // 1. Saved in repository
        val payments = repository.payments.first { it.isNotEmpty() }
        assertEquals(1, payments.size)
        assertEquals(500.0, payments[0].amount, 0.001)
        assertEquals("Alice", payments[0].senderName)

        // 2. Announced via speech manager
        assertEquals(1, fakeEngine.spokenItems.size)
        assertEquals("Payment received. 500 rupees from Alice.", fakeEngine.spokenItems[0].text.toString())
        assertEquals(1.0f, fakeEngine.spokenItems[0].rate)

        // 3. Callback invoked
        assertNotNull(notifiedPayment)
        assertEquals(500.0, notifiedPayment!!.amount, 0.001)
    }

    @Test
    fun `voice disabled setting prevents speech announcement but still saves payment`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)
        settingsStorage.setVoiceEnabled(false)

        var notifiedPayment: Payment? = null
        PaymentNotificationService.onPaymentDetected = { notifiedPayment = it }

        val service = PaymentNotificationService(
            scopeOverride = backgroundScope,
            repositoryOverride = repository,
            settingsOverride = settingsStorage,
            speechOverride = speechManager
        )

        val notification = NotificationData(
            packageName = "com.phonepe.app",
            title = "Payment Received",
            text = "Received ₹250.00 from Bob",
            bigText = null,
            timestamp = 2000L,
            key = "phonepe_1"
        )

        service.processNotification(notification)?.join()
        advanceUntilIdle()

        // Payment saved
        val payments = repository.payments.first { it.isNotEmpty() }
        assertEquals(1, payments.size)
        assertEquals(250.0, payments[0].amount, 0.001)

        // Speech NOT announced
        assertTrue(fakeEngine.spokenItems.isEmpty())

        // Callback invoked
        assertNotNull(notifiedPayment)
    }

    @Test
    fun `unparseable notifications trigger neither save nor announcement`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)

        var callbackInvoked = false
        PaymentNotificationService.onPaymentDetected = { callbackInvoked = true }

        val service = PaymentNotificationService(
            scopeOverride = backgroundScope,
            repositoryOverride = repository,
            settingsOverride = settingsStorage,
            speechOverride = speechManager
        )

        // Non-payment notification (e.g. chat or system app)
        val chatNotification = NotificationData(
            packageName = "com.whatsapp",
            title = "Alice",
            text = "Hey, are you free?",
            bigText = null,
            timestamp = 3000L,
            key = "whatsapp_1"
        )

        service.processNotification(chatNotification)?.join()
        advanceUntilIdle()

        assertTrue(repository.payments.value.isEmpty())
        assertTrue(fakeEngine.spokenItems.isEmpty())
        assertFalse(callbackInvoked)

        // Outgoing debit notification should also not produce a payment
        val debitNotification = NotificationData(
            packageName = "com.phonepe.app",
            title = "Payment Sent",
            text = "Paid ₹300 to Bob",
            bigText = null,
            timestamp = 3001L,
            key = "phonepe_debit"
        )

        service.processNotification(debitNotification)?.join()
        advanceUntilIdle()

        assertTrue(repository.payments.value.isEmpty())
        assertTrue(fakeEngine.spokenItems.isEmpty())
        assertFalse(callbackInvoked)
    }

    @Test
    fun `custom speech settings are respected during announcement`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)

        settingsStorage.setSpeechRate(1.5f)
        settingsStorage.setIncludeSenderName(false)

        val service = PaymentNotificationService(
            scopeOverride = backgroundScope,
            repositoryOverride = repository,
            settingsOverride = settingsStorage,
            speechOverride = speechManager
        )

        val notification = NotificationData(
            packageName = "net.one97.paytm",
            title = "Money Received",
            text = "Received ₹100 from Charlie",
            bigText = null,
            timestamp = 4000L,
            key = "paytm_1"
        )

        service.processNotification(notification)?.join()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        // Since includeSenderName is false, announcement does not mention sender
        assertEquals("Payment received. 100 rupees.", fakeEngine.spokenItems[0].text.toString())
        assertEquals(1.5f, fakeEngine.spokenItems[0].rate)
    }

    @Test
    fun `includeAmount false excludes amount from speech announcement`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)

        settingsStorage.setIncludeAmount(false)

        val service = PaymentNotificationService(
            scopeOverride = backgroundScope,
            repositoryOverride = repository,
            settingsOverride = settingsStorage,
            speechOverride = speechManager
        )

        val notification = NotificationData(
            packageName = "net.one97.paytm",
            title = "Money Received",
            text = "Received ₹100 from Charlie",
            bigText = null,
            timestamp = 4001L,
            key = "paytm_no_amount"
        )

        service.processNotification(notification)?.join()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        assertEquals("Payment received from Charlie.", fakeEngine.spokenItems[0].text.toString())
    }

    @Test
    fun `companion object dependencies are used when no constructor overrides are provided`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val repository = createTestPaymentRepository(StandardTestDispatcher(testScheduler))
        val settingsStorage = createTestSettingsStorage(backgroundScope)

        PaymentNotificationService.speechManager = speechManager
        PaymentNotificationService.paymentRepository = repository
        PaymentNotificationService.settingsLocalStorage = settingsStorage

        val service = PaymentNotificationService(scopeOverride = backgroundScope)

        val notification = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Payment received",
            text = "You received ₹750.00 from Dave",
            bigText = null,
            timestamp = 5000L,
            key = "gpay_companion"
        )

        service.processNotification(notification)?.join()
        advanceUntilIdle()

        assertEquals(1, repository.payments.value.size)
        assertEquals(750.0, repository.payments.value[0].amount, 0.001)
        assertEquals(1, fakeEngine.spokenItems.size)
        assertEquals("Payment received. 750 rupees from Dave.", fakeEngine.spokenItems[0].text.toString())
    }

    @Test
    fun `onDestroy shuts down speechManager and updates connection state`() = runTest {
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createTestSpeechManager(fakeEngine)
        val localScope = CoroutineScope(SupervisorJob())
        val service = PaymentNotificationService(
            scopeOverride = localScope,
            speechOverride = speechManager
        )

        PaymentNotificationService.updateServiceConnected(true)
        assertTrue(PaymentNotificationService.isServiceConnected.first())

        service.onDestroy()

        assertTrue(fakeEngine.shutDown)
        assertFalse(PaymentNotificationService.isServiceConnected.first())
    }

    @Test
    fun `onNotificationPosted with null does nothing`() {
        val service = PaymentNotificationService()
        service.onNotificationPosted(null)
    }

    @Test
    fun `listener connection lifecycle updates isServiceConnected`() {
        val service = PaymentNotificationService()

        service.onListenerConnected()
        assertTrue(PaymentNotificationService.isServiceConnected.value)

        service.onListenerDisconnected()
        assertFalse(PaymentNotificationService.isServiceConnected.value)
    }
}

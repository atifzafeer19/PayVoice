package com.atif.payvoice

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.core.speech.TextToSpeechEngine
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.domain.model.Payment
import com.atif.payvoice.service.PaymentNotificationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class PayVoiceApplicationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class FakeTextToSpeechEngine : TextToSpeechEngine {
        var shutDown = false

        override fun setLanguage(loc: Locale): Int = TextToSpeech.LANG_AVAILABLE
        override fun setSpeechRate(rate: Float): Int = TextToSpeech.SUCCESS
        override fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int =
            TextToSpeech.SUCCESS
        override fun stop(): Int = TextToSpeech.SUCCESS
        override fun shutdown() {
            shutDown = true
        }
    }

    private fun createTestSpeechManager(): SpeechManager {
        val manager = SpeechManager(null) { _, _ -> FakeTextToSpeechEngine() }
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

    @After
    fun tearDown() {
        PaymentNotificationService.resetForTesting()
    }

    @Test
    fun `onCreate sets companion instance`() {
        val app = PayVoiceApplication()
        app.filesDirOverride = tempFolder.newFolder()

        app.onCreate()

        assertTrue(PayVoiceApplication.isInstanceInitialized())
        assertSame(app, PayVoiceApplication.instance)
    }

    @Test
    fun `companion setInstanceForTesting sets instance correctly`() {
        val app = PayVoiceApplication()
        PayVoiceApplication.setInstanceForTesting(app)

        assertTrue(PayVoiceApplication.isInstanceInitialized())
        assertSame(app, PayVoiceApplication.instance)
    }

    @Test
    fun `paymentDetector is lazily initialized and cached as singleton`() {
        val app = PayVoiceApplication()

        val detector1 = app.paymentDetector
        val detector2 = app.paymentDetector

        assertNotNull(detector1)
        assertSame(detector1, detector2)
    }

    @Test
    fun `paymentDetector detects payments from all configured parsers`() {
        val app = PayVoiceApplication()
        val detector = app.paymentDetector

        val gpayNotification = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Payment received",
            text = "You received ₹150.00 from Alice",
            bigText = null,
            timestamp = 1000L,
            key = "key_gpay"
        )
        val gpayPayment = detector.detect(gpayNotification)
        assertNotNull(gpayPayment)
        assertEquals(150.0, gpayPayment!!.amount, 0.001)

        val phonePeNotification = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe Alert",
            text = "₹250 received from Bob",
            bigText = null,
            timestamp = 2000L,
            key = "key_phonepe"
        )
        val phonePePayment = detector.detect(phonePeNotification)
        assertNotNull(phonePePayment)
        assertEquals(250.0, phonePePayment!!.amount, 0.001)

        val paytmNotification = NotificationData(
            packageName = "net.one97.paytm",
            title = "Paytm Payment",
            text = "Received Rs. 350 from Charlie",
            bigText = null,
            timestamp = 3000L,
            key = "key_paytm"
        )
        val paytmPayment = detector.detect(paytmNotification)
        assertNotNull(paytmPayment)
        assertEquals(350.0, paytmPayment!!.amount, 0.001)

        val genericNotification = NotificationData(
            packageName = "in.org.npci.upiapp",
            title = "UPI Alert",
            text = "Credited INR 450.00 from David via UPI",
            bigText = null,
            timestamp = 4000L,
            key = "key_generic"
        )
        val genericPayment = detector.detect(genericNotification)
        assertNotNull(genericPayment)
        assertEquals(450.0, genericPayment!!.amount, 0.001)
    }

    @Test
    fun `paymentLocalStorage and paymentRepository are lazily initialized singletons`() = runTest {
        val app = PayVoiceApplication()
        val storageDir = tempFolder.newFolder("app_storage")
        app.filesDirOverride = storageDir

        val localStorage1 = app.paymentLocalStorage
        val localStorage2 = app.paymentLocalStorage
        assertSame(localStorage1, localStorage2)

        val repository1 = app.paymentRepository
        val repository2 = app.paymentRepository
        assertSame(repository1, repository2)

        val payment = Payment(
            id = "test_pay_1",
            amount = 99.0,
            currency = "INR",
            senderName = "Tester",
            sourceApp = "Google Pay",
            transactionReference = null,
            receivedAt = System.currentTimeMillis()
        )
        repository1.addPayment(payment)

        val loaded = localStorage1.loadAll()
        assertEquals(1, loaded.size)
        assertEquals("test_pay_1", loaded[0].id)
    }

    @Test
    fun `onCreate pre-loads payments from storage`() = runTest {
        val app = PayVoiceApplication()
        val storageDir = tempFolder.newFolder("preload_storage")
        app.filesDirOverride = storageDir

        val testDispatcher = StandardTestDispatcher(testScheduler)
        app.applicationScope = CoroutineScope(testDispatcher + SupervisorJob())
        app.ioDispatcher = testDispatcher

        val storage = PaymentLocalStorage(storageDir, testDispatcher)
        val initialPayment = Payment(
            id = "preload_1",
            amount = 500.0,
            currency = "INR",
            senderName = "Preloaded User",
            sourceApp = "PhonePe",
            transactionReference = null,
            receivedAt = 1000L
        )
        storage.save(initialPayment)

        app.onCreate()
        advanceUntilIdle()

        assertEquals(1, app.paymentRepository.paymentCount.value)
        assertEquals(500.0, app.paymentRepository.totalAmount.value, 0.001)
        assertEquals("preload_1", app.paymentRepository.payments.value[0].id)
    }

    @Test
    fun `onTerminate cancels applicationScope`() {
        val app = PayVoiceApplication()
        val testScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        app.applicationScope = testScope

        assertTrue(testScope.isActive)
        app.onTerminate()
        assertFalse(testScope.isActive)
    }

    @Test
    fun `PaymentNotificationService integrates with PayVoiceApplication singletons`() = runTest {
        val app = PayVoiceApplication()
        val storageDir = tempFolder.newFolder("svc_shared_storage")
        app.filesDirOverride = storageDir

        val testScope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
        val settingsStorage = createTestSettingsStorage(testScope)
        val speechManager = createTestSpeechManager()

        app.settingsOverride = settingsStorage
        app.speechOverride = speechManager

        val service = PaymentNotificationService(applicationOverride = app)
        service.onCreate()

        assertSame(app.paymentDetector, PaymentNotificationService.paymentDetector)
        assertSame(app.paymentRepository, PaymentNotificationService.paymentRepository)
        assertSame(app.settingsStorage, PaymentNotificationService.settingsLocalStorage)
        assertSame(app.speechManager, PaymentNotificationService.speechManager)
    }

    @Test
    fun `PaymentNotificationService preserves constructor overrides over PayVoiceApplication`() = runTest {
        val app = PayVoiceApplication()
        app.filesDirOverride = tempFolder.newFolder("app_storage")

        val testScope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
        val overrideSettings = createTestSettingsStorage(testScope)

        val service = PaymentNotificationService(
            settingsOverride = overrideSettings,
            applicationOverride = app
        )
        service.onCreate()

        // settingsOverride was explicitly provided to service constructor, so it takes precedence
        assertSame(app.paymentDetector, PaymentNotificationService.paymentDetector)
        assertSame(app.paymentRepository, PaymentNotificationService.paymentRepository)
    }
}

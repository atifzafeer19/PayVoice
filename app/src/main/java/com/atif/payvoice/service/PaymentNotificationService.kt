package com.atif.payvoice.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.atif.payvoice.PayVoiceApplication
import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.core.notification.NotificationExtractor
import com.atif.payvoice.core.speech.AnnouncementBuilder
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import com.atif.payvoice.domain.parser.GooglePayParser
import com.atif.payvoice.domain.parser.PaymentDetector
import com.atif.payvoice.domain.parser.PaytmParser
import com.atif.payvoice.domain.parser.PhonePeParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PaymentNotificationService(
    scopeOverride: CoroutineScope? = null,
    private val detectorOverride: PaymentDetector? = null,
    private val repositoryOverride: PaymentRepository? = null,
    private val settingsOverride: SettingsLocalStorage? = null,
    private val speechOverride: SpeechManager? = null,
    private val applicationOverride: PayVoiceApplication? = null
) : NotificationListenerService() {

    private val customScope: CoroutineScope? = scopeOverride
    private var serviceScope: CoroutineScope =
        scopeOverride ?: CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var attachedApp: PayVoiceApplication? = null

    private val currentDetector: PaymentDetector
        get() = detectorOverride ?: paymentDetector

    private val currentRepository: PaymentRepository?
        get() = repositoryOverride ?: paymentRepository

    private val currentSettings: SettingsLocalStorage?
        get() = settingsOverride ?: settingsLocalStorage

    private val currentSpeechManager: SpeechManager?
        get() = speechOverride ?: speechManager

    override fun onCreate() {
        try {
            super.onCreate()
        } catch (_: Throwable) {
            // Ignored for testing environments where super is a stub
        }

        if (customScope == null) {
            serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        }

        val app: PayVoiceApplication? = try {
            (application as? PayVoiceApplication) ?: applicationOverride
        } catch (_: Throwable) {
            applicationOverride
        }
        attachedApp = app

        if (app != null) {
            if (detectorOverride == null) {
                paymentDetector = app.paymentDetector
            }
            if (repositoryOverride == null) {
                paymentRepository = app.paymentRepository
            }
            if (settingsOverride == null) {
                settingsLocalStorage = app.settingsStorage
            }
            if (speechOverride == null) {
                speechManager = app.speechManager
            }
        } else {
            if (speechManager == null && currentSpeechManager == null) {
                try {
                    val ctx = applicationContext ?: this
                    speechManager = SpeechManager(ctx).apply { initialize() }
                } catch (e: Exception) {
                    logError(TAG, "Failed to initialize SpeechManager in onCreate", e)
                }
            }

            if (settingsLocalStorage == null && currentSettings == null) {
                try {
                    val ctx = applicationContext ?: this
                    settingsLocalStorage = SettingsLocalStorage(ctx)
                } catch (e: Exception) {
                    logError(TAG, "Failed to initialize SettingsLocalStorage in onCreate", e)
                }
            }

            if (paymentRepository == null && currentRepository == null) {
                try {
                    val dir = filesDir
                    if (dir != null) {
                        val repo = PaymentRepository(PaymentLocalStorage(dir))
                        paymentRepository = repo
                        serviceScope.launch {
                            try {
                                repo.loadPayments()
                            } catch (e: Exception) {
                                logError(TAG, "Failed to load payments", e)
                            }
                        }
                    }
                } catch (e: Exception) {
                    logError(TAG, "Failed to initialize PaymentRepository in onCreate", e)
                }
            }
        }
    }

    override fun onListenerConnected() {
        try {
            super.onListenerConnected()
        } catch (_: Throwable) {
            // Ignored for testing environments
        }
        _isServiceConnected.value = true
        logDebug(TAG, "Notification listener connected")
    }

    override fun onListenerDisconnected() {
        try {
            super.onListenerDisconnected()
        } catch (_: Throwable) {
            // Ignored for testing environments
        }
        _isServiceConnected.value = false
        logDebug(TAG, "Notification listener disconnected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        try {
            super.onNotificationPosted(sbn)
        } catch (_: Throwable) {
            // Ignored for testing environments
        }
        if (sbn == null) return

        try {
            val notificationData = notificationExtractor(sbn)
            processNotification(notificationData)
        } catch (e: Exception) {
            logError(TAG, "Error processing notification", e)
        }
    }

    fun processNotification(notificationData: NotificationData): kotlinx.coroutines.Job? {
        try {
            val payment = currentDetector.detect(notificationData) ?: return null

            return serviceScope.launch {
                try {
                    currentRepository?.addPayment(payment)

                    val settings = currentSettings
                    val isVoiceEnabled = settings?.voiceEnabled?.first() ?: SettingsLocalStorage.DEFAULT_VOICE_ENABLED
                    val includeSender = settings?.includeSenderName?.first() ?: SettingsLocalStorage.DEFAULT_INCLUDE_SENDER_NAME
                    val includeAmount = settings?.includeAmount?.first() ?: SettingsLocalStorage.DEFAULT_INCLUDE_AMOUNT
                    val speechRate = settings?.speechRate?.first() ?: SettingsLocalStorage.DEFAULT_SPEECH_RATE

                    if (isVoiceEnabled) {
                        val announcementText = AnnouncementBuilder.build(
                            payment = payment,
                            includeSender = includeSender,
                            includeAmount = includeAmount
                        )
                        currentSpeechManager?.announce(announcementText, speechRate)
                    }

                    onPaymentDetected?.invoke(payment)
                } catch (e: Exception) {
                    logError(TAG, "Failed to persist or announce payment", e)
                }
            }
        } catch (e: Exception) {
            logError(TAG, "Error detecting payment", e)
            return null
        }
    }

    override fun onDestroy() {
        if (attachedApp == null || speechOverride != null) {
            try {
                currentSpeechManager?.shutdown()
            } catch (e: Exception) {
                logError(TAG, "Failed to shutdown SpeechManager", e)
            }
        }
        serviceScope.cancel()
        _isServiceConnected.value = false
        try {
            super.onDestroy()
        } catch (_: Throwable) {
            // Ignored for testing environments
        }
    }

    private fun logDebug(tag: String, msg: String) {
        try {
            Log.d(tag, msg)
        } catch (_: Throwable) {
            // Android Log not available on JVM unit test runner
        }
    }

    private fun logError(tag: String, msg: String, tr: Throwable? = null) {
        try {
            if (tr != null) Log.e(tag, msg, tr) else Log.e(tag, msg)
        } catch (_: Throwable) {
            // Android Log not available on JVM unit test runner
        }
    }

    companion object {
        private const val TAG = "PaymentNotificationSvc"

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        var paymentDetector: PaymentDetector = PaymentDetector(
            listOf(
                GooglePayParser(),
                PhonePeParser(),
                PaytmParser()
            )
        )

        var paymentRepository: PaymentRepository? = null
        var settingsLocalStorage: SettingsLocalStorage? = null
        var speechManager: SpeechManager? = null

        var onPaymentDetected: ((Payment) -> Unit)? = null

        var notificationExtractor: (StatusBarNotification) -> NotificationData =
            NotificationExtractor::extract

        internal fun updateServiceConnected(connected: Boolean) {
            _isServiceConnected.value = connected
        }

        fun resetForTesting() {
            _isServiceConnected.value = false
            paymentDetector = PaymentDetector(
                listOf(
                    GooglePayParser(),
                    PhonePeParser(),
                    PaytmParser()
                )
            )
            paymentRepository = null
            settingsLocalStorage = null
            speechManager = null
            onPaymentDetected = null
            notificationExtractor = NotificationExtractor::extract
        }
    }
}

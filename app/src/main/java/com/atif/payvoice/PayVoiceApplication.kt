package com.atif.payvoice

import android.app.Application
import android.util.Log
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.parser.GenericUPIParser
import com.atif.payvoice.domain.parser.GooglePayParser
import com.atif.payvoice.domain.parser.PaymentDetector
import com.atif.payvoice.domain.parser.PaytmParser
import com.atif.payvoice.domain.parser.PhonePeParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

open class PayVoiceApplication : Application() {

    internal var filesDirOverride: File? = null
    internal var repositoryOverride: PaymentRepository? = null
    internal var settingsOverride: SettingsLocalStorage? = null
    internal var detectorOverride: PaymentDetector? = null
    internal var speechOverride: SpeechManager? = null
    internal var ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO

    override fun getFilesDir(): File {
        return filesDirOverride ?: try {
            super.getFilesDir()
        } catch (_: Throwable) {
            null
        } ?: File(System.getProperty("java.io.tmpdir") ?: ".", "payvoice_data")
    }

    val paymentLocalStorage: PaymentLocalStorage by lazy {
        PaymentLocalStorage(filesDir, ioDispatcher)
    }

    val paymentRepository: PaymentRepository
        get() = repositoryOverride ?: lazyPaymentRepository

    private val lazyPaymentRepository: PaymentRepository by lazy {
        PaymentRepository(paymentLocalStorage, ioDispatcher)
    }

    val settingsStorage: SettingsLocalStorage
        get() = settingsOverride ?: lazySettingsStorage

    private val lazySettingsStorage: SettingsLocalStorage by lazy {
        SettingsLocalStorage(this)
    }

    val paymentDetector: PaymentDetector
        get() = detectorOverride ?: lazyPaymentDetector

    private val lazyPaymentDetector: PaymentDetector by lazy {
        PaymentDetector(
            parsers = listOf(
                GooglePayParser(),
                PhonePeParser(),
                PaytmParser(),
                GenericUPIParser()
            ),
            // Bank SMS messages from message app disabled/commented out for now as requested
            fallbackParser = null // GenericUPIParser() commented out to focus on Google Pay and PhonePe
        )
    }

    val speechManager: SpeechManager
        get() = speechOverride ?: lazySpeechManager

    private val lazySpeechManager: SpeechManager by lazy {
        SpeechManager(this).apply { initialize() }
    }

    internal var applicationScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        try {
            super.onCreate()
        } catch (_: Throwable) {
            // Ignored in test environments where super is a stub
        }
        instance = this

        try {
            val repo = paymentRepository
            applicationScope.launch {
                try {
                    repo.loadPayments()
                } catch (e: Exception) {
                    try {
                        Log.e(TAG, "Failed to pre-load payments", e)
                    } catch (_: Throwable) {
                        // Android Log not available on JVM test runner
                    }
                }
            }
        } catch (_: Throwable) {
            // Ignored in test environments
        }
    }

    override fun onTerminate() {
        applicationScope.cancel()
        try {
            super.onTerminate()
        } catch (_: Throwable) {
            // Ignored in test environments
        }
    }

    companion object {
        private const val TAG = "PayVoiceApplication"

        lateinit var instance: PayVoiceApplication
            private set

        fun setInstanceForTesting(app: PayVoiceApplication) {
            instance = app
        }

        fun isInstanceInitialized(): Boolean = ::instance.isInitialized
    }
}

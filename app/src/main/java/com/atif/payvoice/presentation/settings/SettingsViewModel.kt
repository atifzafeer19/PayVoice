package com.atif.payvoice.presentation.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.atif.payvoice.core.speech.AnnouncementBuilder
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.core.util.NotificationAccessChecker
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val voiceEnabled: Boolean = true,
    val includeSenderName: Boolean = true,
    val includeAmount: Boolean = true,
    val speechRate: Float = 1.0f,
    val notificationAccessEnabled: Boolean = false
)

class SettingsViewModel(
    private val settingsStorage: SettingsLocalStorage,
    private val speechManager: SpeechManager,
    application: Application = Application(),
    private val accessChecker: (Context) -> Boolean = { NotificationAccessChecker.isEnabled(it) },
    sharingStarted: SharingStarted = SharingStarted.Eagerly
) : AndroidViewModel(application) {

    private val appContext: Context = try {
        application.applicationContext ?: application
    } catch (_: Exception) {
        application
    }

    private val _notificationAccessEnabled = MutableStateFlow(checkAccess())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStorage.voiceEnabled,
        settingsStorage.includeSenderName,
        settingsStorage.includeAmount,
        settingsStorage.speechRate,
        _notificationAccessEnabled
    ) { voiceEnabled, includeSenderName, includeAmount, speechRate, accessEnabled ->
        SettingsUiState(
            voiceEnabled = voiceEnabled,
            includeSenderName = includeSenderName,
            includeAmount = includeAmount,
            speechRate = speechRate,
            notificationAccessEnabled = accessEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = sharingStarted,
        initialValue = SettingsUiState(
            voiceEnabled = SettingsLocalStorage.DEFAULT_VOICE_ENABLED,
            includeSenderName = SettingsLocalStorage.DEFAULT_INCLUDE_SENDER_NAME,
            includeAmount = SettingsLocalStorage.DEFAULT_INCLUDE_AMOUNT,
            speechRate = SettingsLocalStorage.DEFAULT_SPEECH_RATE,
            notificationAccessEnabled = _notificationAccessEnabled.value
        )
    )

    private fun checkAccess(): Boolean {
        return try {
            accessChecker(appContext)
        } catch (_: Exception) {
            false
        }
    }

    fun setVoiceEnabled(enabled: Boolean): Job = viewModelScope.launch {
        settingsStorage.setVoiceEnabled(enabled)
    }

    fun setIncludeSenderName(include: Boolean): Job = viewModelScope.launch {
        settingsStorage.setIncludeSenderName(include)
    }

    fun setIncludeAmount(include: Boolean): Job = viewModelScope.launch {
        settingsStorage.setIncludeAmount(include)
    }

    fun setSpeechRate(rate: Float): Job = viewModelScope.launch {
        settingsStorage.setSpeechRate(rate)
    }

    fun refreshNotificationAccess() {
        _notificationAccessEnabled.value = checkAccess()
    }

    fun testVoice() {
        val currentState = uiState.value
        val samplePayment = Payment(
            id = "test_sample",
            amount = 500.0,
            currency = "INR",
            senderName = "Rahul",
            sourceApp = "PayVoice",
            transactionReference = null,
            receivedAt = System.currentTimeMillis()
        )
        val text = AnnouncementBuilder.build(
            payment = samplePayment,
            includeSender = currentState.includeSenderName,
            includeAmount = currentState.includeAmount
        )
        speechManager.announce(text, currentState.speechRate)
    }

    companion object {
        fun provideFactory(
            settingsStorage: SettingsLocalStorage,
            speechManager: SpeechManager,
            application: Application,
            accessChecker: (Context) -> Boolean = { NotificationAccessChecker.isEnabled(it) }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    settingsStorage = settingsStorage,
                    speechManager = speechManager,
                    application = application,
                    accessChecker = accessChecker
                ) as T
            }
        }

        fun provideFactory(
            settingsStorage: SettingsLocalStorage,
            speechManager: SpeechManager,
            context: Context,
            accessChecker: (Context) -> Boolean = { NotificationAccessChecker.isEnabled(it) }
        ): ViewModelProvider.Factory = provideFactory(
            settingsStorage = settingsStorage,
            speechManager = speechManager,
            application = context.applicationContext as? Application ?: Application(),
            accessChecker = accessChecker
        )
    }
}

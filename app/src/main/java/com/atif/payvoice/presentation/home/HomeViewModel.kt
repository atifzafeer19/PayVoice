package com.atif.payvoice.presentation.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.atif.payvoice.core.util.NotificationAccessChecker
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isListening: Boolean = false,
    val notificationAccessGranted: Boolean = false,
    val voiceEnabled: Boolean = true,
    val totalAmount: Double = 0.0,
    val paymentCount: Int = 0,
    val recentPayments: List<Payment> = emptyList()
)

class HomeViewModel(
    private val repository: PaymentRepository,
    private val settingsStorage: SettingsLocalStorage,
    application: Application = Application(),
    private val accessChecker: (Context) -> Boolean = { NotificationAccessChecker.isEnabled(it) },
    sharingStarted: SharingStarted = SharingStarted.Eagerly
) : AndroidViewModel(application) {

    private val appContext: Context = try {
        application.applicationContext ?: application
    } catch (_: Exception) {
        application
    }

    private val _notificationAccessGranted = MutableStateFlow(checkAccess())

    val uiState: StateFlow<HomeUiState> = combine(
        repository.payments,
        repository.totalAmount,
        repository.paymentCount,
        settingsStorage.voiceEnabled,
        _notificationAccessGranted
    ) { payments, totalAmount, paymentCount, voiceEnabled, accessGranted ->
        HomeUiState(
            isListening = accessGranted,
            notificationAccessGranted = accessGranted,
            voiceEnabled = voiceEnabled,
            totalAmount = totalAmount,
            paymentCount = paymentCount,
            recentPayments = payments.take(5)
        )
    }.stateIn(
        scope = viewModelScope,
        started = sharingStarted,
        initialValue = HomeUiState(
            isListening = _notificationAccessGranted.value,
            notificationAccessGranted = _notificationAccessGranted.value,
            voiceEnabled = SettingsLocalStorage.DEFAULT_VOICE_ENABLED,
            totalAmount = repository.totalAmount.value,
            paymentCount = repository.paymentCount.value,
            recentPayments = repository.payments.value.take(5)
        )
    )

    init {
        viewModelScope.launch {
            try {
                repository.loadPayments()
            } catch (_: Exception) {
                // Handled gracefully in tests or missing storage
            }
        }
    }

    private fun checkAccess(): Boolean {
        return try {
            accessChecker(appContext)
        } catch (_: Exception) {
            false
        }
    }

    fun refreshStatus() {
        _notificationAccessGranted.value = checkAccess()
        viewModelScope.launch {
            try {
                repository.loadPayments()
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: PaymentRepository,
            settingsStorage: SettingsLocalStorage,
            context: Context,
            accessChecker: (Context) -> Boolean = { NotificationAccessChecker.isEnabled(it) }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = context.applicationContext as? Application ?: Application()
                return HomeViewModel(
                    repository = repository,
                    settingsStorage = settingsStorage,
                    application = app,
                    accessChecker = accessChecker
                ) as T
            }
        }
    }
}

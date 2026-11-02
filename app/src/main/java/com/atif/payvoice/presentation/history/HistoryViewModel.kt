package com.atif.payvoice.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: PaymentRepository
) : ViewModel() {

    val payments: StateFlow<List<Payment>> = repository.payments
    val totalAmount: StateFlow<Double> = repository.totalAmount
    val paymentCount: StateFlow<Int> = repository.paymentCount

    init {
        loadPayments()
    }

    fun loadPayments(): Job = viewModelScope.launch {
        try {
            repository.loadPayments()
        } catch (_: Exception) {
            // Handled gracefully
        }
    }

    fun clearHistory(): Job = viewModelScope.launch {
        try {
            repository.clearHistory()
        } catch (_: Exception) {
            // Handled gracefully
        }
    }

    companion object {
        fun provideFactory(repository: PaymentRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(repository = repository) as T
                }
            }
    }
}

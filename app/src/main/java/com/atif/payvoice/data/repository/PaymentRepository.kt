package com.atif.payvoice.data.repository

import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PaymentRepository(
    private val storage: PaymentLocalStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    private val mutex = Mutex()

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()

    private val _totalAmount = MutableStateFlow(0.0)
    val totalAmount: StateFlow<Double> = _totalAmount.asStateFlow()

    private val _paymentCount = MutableStateFlow(0)
    val paymentCount: StateFlow<Int> = _paymentCount.asStateFlow()

    suspend fun loadPayments(): Unit = withContext(ioDispatcher) {
        mutex.withLock {
            val loaded = storage.loadAll()
            _payments.value = loaded
            _totalAmount.value = loaded.sumOf { it.amount }
            _paymentCount.value = loaded.size
        }
    }

    suspend fun addPayment(payment: Payment): Unit = withContext(ioDispatcher) {
        mutex.withLock {
            storage.save(payment)
            val updated = listOf(payment) + _payments.value
            _payments.value = updated
            _totalAmount.value += payment.amount
            _paymentCount.value += 1
        }
    }

    suspend fun clearHistory(): Unit = withContext(ioDispatcher) {
        mutex.withLock {
            storage.clear()
            _payments.value = emptyList()
            _totalAmount.value = 0.0
            _paymentCount.value = 0
        }
    }
}

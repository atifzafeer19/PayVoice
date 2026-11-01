package com.atif.payvoice.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.atif.payvoice.core.notification.NotificationExtractor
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
import kotlinx.coroutines.launch

class PaymentNotificationService(
    scopeOverride: CoroutineScope? = null
) : NotificationListenerService() {

    private val customScope: CoroutineScope? = scopeOverride
    private var serviceScope: CoroutineScope =
        scopeOverride ?: CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        if (customScope == null) {
            serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isServiceConnected.value = true
        Log.d(TAG, "Notification listener connected")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isServiceConnected.value = false
        Log.d(TAG, "Notification listener disconnected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        try {
            val notificationData = NotificationExtractor.extract(sbn)
            val payment = paymentDetector.detect(notificationData) ?: return

            serviceScope.launch {
                try {
                    paymentRepository?.addPayment(payment)
                    onPaymentDetected?.invoke(payment)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist or notify payment", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing notification", e)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        _isServiceConnected.value = false
        super.onDestroy()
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

        var onPaymentDetected: ((Payment) -> Unit)? = null

        internal fun updateServiceConnected(connected: Boolean) {
            _isServiceConnected.value = connected
        }
    }
}

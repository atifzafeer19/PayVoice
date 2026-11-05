package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment
import java.util.concurrent.ConcurrentHashMap

class PaymentDetector(
    private val parsers: List<PaymentParser>,
    private val fallbackParser: GenericUPIParser? = null,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val DEDUP_WINDOW_MS = 30_000L
        const val EXPIRATION_WINDOW_MS = 60_000L

        // SMS / Messaging applications explicitly excluded from payment announcements
        val EXCLUDED_PACKAGES = setOf(
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.samsung.android.messaging"
        )
    }

    internal val dedupCache = ConcurrentHashMap<String, Long>()

    fun detect(notification: NotificationData): Payment? {
        // Exclude bank SMS messages from message apps as requested
        if (notification.packageName in EXCLUDED_PACKAGES) {
            return null
        }

        val matchingParsers = parsers.filter { it.canParse(notification.packageName) }
        val payment = if (matchingParsers.isNotEmpty()) {
            matchingParsers.firstNotNullOfOrNull { it.parse(notification) }
        } else {
            fallbackParser?.parse(notification)
        } ?: return null

        val now = timeProvider()
        synchronized(dedupCache) {
            pruneExpired(now)
            if (isDuplicate(payment, notification)) {
                return null
            }
            val key = dedupKey(notification.key, payment.amount, payment.sourceApp)
            dedupCache[key] = now
        }

        return payment
    }

    fun isDuplicate(payment: Payment, notification: NotificationData): Boolean {
        val key = dedupKey(notification.key, payment.amount, payment.sourceApp)
        val lastTimestamp = dedupCache[key] ?: return false
        val elapsed = timeProvider() - lastTimestamp
        return elapsed in 0..DEDUP_WINDOW_MS
    }

    internal fun pruneExpired(currentTime: Long = timeProvider()) {
        dedupCache.entries.removeIf { (_, timestamp) ->
            (currentTime - timestamp) > EXPIRATION_WINDOW_MS
        }
    }

    private fun dedupKey(notificationKey: String, amount: Double, sourceApp: String): String {
        return "$notificationKey|$amount|$sourceApp"
    }
}

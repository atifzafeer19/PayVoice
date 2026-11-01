package com.atif.payvoice.core.notification

import android.app.Notification
import android.service.notification.StatusBarNotification

object NotificationExtractor {

    fun extract(sbn: StatusBarNotification): NotificationData {
        val extras = sbn.notification?.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
        val postTime = sbn.postTime
        val key = sbn.key ?: "${sbn.packageName}_${sbn.id}_${postTime}"

        return extract(
            packageName = sbn.packageName,
            title = title,
            text = text,
            bigText = bigText,
            timestamp = postTime,
            key = key
        )
    }

    fun extract(
        packageName: String,
        title: CharSequence?,
        text: CharSequence?,
        bigText: CharSequence?,
        timestamp: Long,
        key: String
    ): NotificationData {
        return NotificationData(
            packageName = packageName,
            title = title?.toString(),
            text = text?.toString(),
            bigText = bigText?.toString(),
            timestamp = timestamp,
            key = key
        )
    }
}

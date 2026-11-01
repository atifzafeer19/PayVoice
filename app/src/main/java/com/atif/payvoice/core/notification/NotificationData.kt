package com.atif.payvoice.core.notification

data class NotificationData(
    val packageName: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val timestamp: Long,
    val key: String
)

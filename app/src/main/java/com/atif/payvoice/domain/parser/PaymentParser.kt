package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import com.atif.payvoice.domain.model.Payment

interface PaymentParser {
    fun canParse(packageName: String): Boolean
    fun parse(notification: NotificationData): Payment?
}

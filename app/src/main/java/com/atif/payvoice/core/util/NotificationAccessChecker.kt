package com.atif.payvoice.core.util

import android.content.Context
import androidx.core.app.NotificationManagerCompat

object NotificationAccessChecker {
    fun isEnabled(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }
}

package com.mailventure.app.data

import android.content.Context
import com.mailventure.app.AndroidAppContext

actual class NotificationStore actual constructor(namespace: String) {
    private val prefs = AndroidAppContext.context
        ?.getSharedPreferences("mailventure_notifications$namespace", Context.MODE_PRIVATE)

    actual fun lastSeenEpochMillis(): Long =
        prefs?.getLong(KEY, 0L) ?: 0L

    actual fun markSeen(epochMillis: Long) {
        prefs?.edit()?.putLong(KEY, epochMillis)?.apply()
    }

    private companion object {
        const val KEY = "last_seen_update"
    }
}

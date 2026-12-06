package com.mailventure.app.data

import java.util.prefs.Preferences

actual class NotificationStore actual constructor(namespace: String) {
    private val prefs: Preferences =
        Preferences.userRoot().node("com/mailventure/app/notifications" + namespace)

    actual fun lastSeenEpochMillis(): Long = prefs.getLong(KEY, 0L)

    actual fun markSeen(epochMillis: Long) {
        prefs.putLong(KEY, epochMillis)
    }

    private companion object {
        const val KEY = "last_seen_update"
    }
}

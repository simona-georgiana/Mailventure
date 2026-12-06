package com.mailventure.app.data

import platform.Foundation.NSUserDefaults

actual class NotificationStore actual constructor(namespace: String) {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val key = "last_seen_update$namespace"

    actual fun lastSeenEpochMillis(): Long = defaults.doubleForKey(key).toLong()

    actual fun markSeen(epochMillis: Long) {
        defaults.setDouble(epochMillis.toDouble(), forKey = key)
    }
}

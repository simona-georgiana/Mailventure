package com.mailventure.app.data

/**
 * Remembers which journey update the person has already seen.
 *
 * Only a single timestamp is stored, never journey content. [namespace] keeps
 * production and fast-demo state apart on the same device.
 */
expect class NotificationStore(namespace: String = "") {
    fun lastSeenEpochMillis(): Long
    fun markSeen(epochMillis: Long)
}

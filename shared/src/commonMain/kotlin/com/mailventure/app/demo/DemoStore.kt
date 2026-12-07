package com.mailventure.app.demo

import kotlinx.serialization.Serializable

/**
 * One letter in the local demo store.
 *
 * Journeys and events are regenerated from these fields, so only the durable
 * facts are stored. Nothing here is ever sent to a server.
 */
@Serializable
data class DemoLetterRecord(
    val id: String,
    val senderId: String,
    val recipientId: String,
    val message: String,
    val originId: String,
    val destinationId: String,
    val transport: String,
    val personality: String,
    val adventureLevel: String,
    val createdAtEpochMillis: Long,
    val journeyStartEpochMillis: Long,
    val journeyEndEpochMillis: Long,
    val isRead: Boolean = false,
)

/** Small storage boundary so the demo repository can be tested without a device. */
interface DemoLetterStorage {
    fun load(): List<DemoLetterRecord>
    fun save(records: List<DemoLetterRecord>)
    fun clear()
}

/**
 * Platform key-value storage for the local demo. [namespace] keeps the demo's
 * letters separate from any production data on the same device.
 */
expect class DemoStore(namespace: String = "") : DemoLetterStorage

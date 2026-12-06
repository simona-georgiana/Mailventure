package com.mailventure.app.util

import kotlin.math.roundToInt
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

fun formatDuration(millis: Long): String {
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L

    return when {
        days > 0L && hours > 0L -> "${days}d ${hours}h"
        days > 0L -> "${days}d"
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        minutes > 0L -> "${minutes}m"
        else -> "under a minute"
    }
}

fun formatEta(remainingMillis: Long): String = when {
    remainingMillis <= 0L -> "Arrived"
    remainingMillis < 60_000L -> "Arriving in under a minute"
    else -> "Arriving in ${formatDuration(remainingMillis)}"
}

fun formatProgress(progress: Float): String =
    "${(progress.coerceIn(0f, 1f) * 100f).roundToInt()}%"

fun formatDistance(distanceKm: Double): String {
    val rounded = distanceKm.roundToInt().coerceAtLeast(0)
    return "${groupThousands(rounded)} km"
}

private val monthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

/** Formats a journey moment as a short local date, for example "5 Dec". */
fun formatEventDate(epochMillis: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val month = monthNames.getOrElse(local.month.ordinal) { "" }
    return "${local.dayOfMonth} $month".trim()
}

/** Formats a journey moment as a local wall-clock time, for example "14:05". */
fun formatEventTime(epochMillis: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val hour = local.hour.toString().padStart(2, '0')
    val minute = local.minute.toString().padStart(2, '0')
    return "$hour:$minute"
}

/**
 * Formats a human-friendly relative timestamp for notifications and diary headers,
 * falling back to the short local date for older moments.
 */
fun formatRelativeTime(eventEpochMillis: Long, nowEpochMillis: Long): String {
    val delta = (nowEpochMillis - eventEpochMillis).coerceAtLeast(0L)
    val minute = 60_000L
    val hour = 60L * minute
    val day = 24L * hour
    return when {
        delta < minute -> "Just now"
        delta < hour -> "${delta / minute}m ago"
        delta < day -> "${delta / hour}h ago"
        delta < 2L * day -> "Yesterday"
        else -> formatEventDate(eventEpochMillis)
    }
}

/**
 * Groups events by local calendar day, returning "Today", "Yesterday" or the
 * short local date (e.g. "5 Dec").
 */
fun formatDayGroupLabel(eventEpochMillis: Long, nowEpochMillis: Long): String {
    val tz = TimeZone.currentSystemDefault()
    val eventDate = Instant.fromEpochMilliseconds(eventEpochMillis).toLocalDateTime(tz).date
    val today = Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(tz).date
    val diffDays = today.toEpochDays() - eventDate.toEpochDays()
    return when (diffDays) {
        0L -> "Today · ${formatEventDate(eventEpochMillis)}"
        1L -> "Yesterday · ${formatEventDate(eventEpochMillis)}"
        else -> formatEventDate(eventEpochMillis)
    }
}

fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "?"
    if (parts.size == 1) return parts.first().take(1).uppercase()
    return (parts.first().take(1) + parts.last().take(1)).uppercase()
}

private fun groupThousands(value: Int): String {
    val text = value.toString()
    if (text.length <= 3) return text
    return text.reversed().chunked(3).joinToString(",").reversed()
}

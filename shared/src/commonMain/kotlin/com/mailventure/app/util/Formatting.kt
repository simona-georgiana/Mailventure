package com.mailventure.app.util

import kotlin.math.roundToInt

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

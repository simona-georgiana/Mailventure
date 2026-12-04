package com.mailventure.app.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * A clock that refreshes on a fixed interval. Screens use it to keep journey
 * progress, estimated arrivals and messenger positions in sync with real time.
 */
@Composable
fun rememberNow(intervalMillis: Long = 15_000L): Long {
    var now by remember { mutableStateOf(currentTimeMillis()) }
    LaunchedEffect(intervalMillis) {
        while (true) {
            delay(intervalMillis)
            now = currentTimeMillis()
        }
    }
    return now
}

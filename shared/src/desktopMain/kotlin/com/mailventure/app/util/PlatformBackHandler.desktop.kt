package com.mailventure.app.util

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Desktop uses the in-app back controls; there is no system back gesture.
}

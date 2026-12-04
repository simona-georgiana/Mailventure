package com.mailventure.app.util

import androidx.compose.runtime.Composable

/** Handles the platform back gesture. A no-op on platforms without one. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

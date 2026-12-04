package com.mailventure.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Desktop entry point. The window is sized like a phone so the shared
 * Mailventure interface keeps its intended proportions on a larger screen.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Mailventure",
        state = rememberWindowState(width = 430.dp, height = 900.dp),
    ) {
        App()
    }
}

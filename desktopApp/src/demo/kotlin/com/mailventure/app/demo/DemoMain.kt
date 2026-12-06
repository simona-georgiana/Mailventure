package com.mailventure.app.demo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mailventure.app.App
import com.mailventure.app.AppConfig

/**
 * Fast demo entry point. It is compiled into a separate source set and is only
 * launched by the `runDemo` Gradle task, never by the normal Desktop app.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Mailventure Demo",
        state = rememberWindowState(width = 430.dp, height = 900.dp),
    ) {
        App(AppConfig.demo())
    }
}

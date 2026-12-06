package com.mailventure.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.mailventure.app.design.MailventureTheme
import com.mailventure.app.ui.MailventureRoot

@Composable
@Preview
fun App(config: AppConfig = AppConfig.production()) {
    MailventureTheme {
        val container = remember(config) { AppContainer(config) }
        MailventureRoot(container)
    }
}

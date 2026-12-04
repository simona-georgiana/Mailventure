package com.mailventure.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.mailventure.app.data.InMemoryLetterRepository
import com.mailventure.app.data.SampleData
import com.mailventure.app.design.MailventureTheme
import com.mailventure.app.ui.AppNavigator
import com.mailventure.app.ui.MailventureApp
import com.mailventure.app.util.currentTimeMillis

@Composable
@Preview
fun App() {
    MailventureTheme {
        val repository = remember {
            InMemoryLetterRepository(SampleData.letters(currentTimeMillis()))
        }
        val navigator = remember { AppNavigator() }
        MailventureApp(
            repository = repository,
            navigator = navigator,
        )
    }
}

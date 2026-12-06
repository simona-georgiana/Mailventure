package com.mailventure.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidAppContext.init(this)

        setContent {
            App(if (BuildConfig.DEMO) AppConfig.demo() else AppConfig.production())
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}

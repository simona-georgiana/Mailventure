package com.mailventure.app

import com.mailventure.app.data.remote.SupabaseConfig
import com.mailventure.app.demo.DemoBackend

/**
 * Which backend the app talks to.
 *
 * Production is the default everywhere. Only explicit demo entry points create
 * [AppConfig.demo], so a normal user never gets the shortened demo backend or
 * the demo sign-in shortcuts.
 */
data class AppConfig(
    val supabaseUrl: String,
    val supabaseKey: String,
    val isDemo: Boolean = false,
) {
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && supabaseKey.isNotBlank()

    companion object {
        fun production(): AppConfig =
            AppConfig(SupabaseConfig.URL, SupabaseConfig.ANON_KEY)

        fun demo(): AppConfig =
            AppConfig(DemoBackend.URL, DemoBackend.ANON_KEY, isDemo = true)
    }
}

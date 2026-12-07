package com.mailventure.app

import com.mailventure.app.data.remote.SupabaseConfig
import com.mailventure.app.demo.DemoBackend

/**
 * Which backend the app talks to.
 *
 * Production is the default everywhere. Only explicit demo entry points create
 * [AppConfig.demo], so a normal user never gets the shortened demo journeys or
 * the demo account shortcuts.
 *
 * [isLocalDemo] is the self-contained showcase: Ada and Sam share letters
 * entirely on this device, with no network, Supabase project or API key. It is
 * selected automatically when [DemoBackend] is left blank. If a separate hosted
 * demo project is configured, the demo build uses that instead.
 */
data class AppConfig(
    val supabaseUrl: String,
    val supabaseKey: String,
    val isDemo: Boolean = false,
    val isLocalDemo: Boolean = false,
) {
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && supabaseKey.isNotBlank()

    companion object {
        fun production(): AppConfig =
            AppConfig(SupabaseConfig.URL, SupabaseConfig.ANON_KEY)

        fun demo(): AppConfig = AppConfig(
            supabaseUrl = DemoBackend.URL,
            supabaseKey = DemoBackend.ANON_KEY,
            isDemo = true,
            isLocalDemo = !DemoBackend.isConfigured,
        )
    }
}

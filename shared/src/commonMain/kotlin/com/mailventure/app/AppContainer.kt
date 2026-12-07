package com.mailventure.app

import com.mailventure.app.data.InMemoryLetterRepository
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.data.NotificationStore
import com.mailventure.app.data.SampleData
import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.data.auth.SessionStore
import com.mailventure.app.data.profile.ProfileRepository
import com.mailventure.app.data.remote.RemoteLetterRepository
import com.mailventure.app.data.remote.SupabaseClient
import com.mailventure.app.demo.DemoSession
import com.mailventure.app.demo.DemoStore
import com.mailventure.app.demo.LocalDemoLetterRepository
import com.mailventure.app.util.currentTimeMillis

/**
 * Manual composition root. It selects the configured backend, falling back to
 * the offline sample data when no credentials are available.
 *
 * The fast demo is the one exception: even with no credentials it gets its own
 * local Ada/Sam letter store rather than the read-only sample showcase.
 */
class AppContainer(
    val config: AppConfig = AppConfig.production(),
) {
    val isConfigured: Boolean = config.isConfigured
    val isDemo: Boolean = config.isDemo
    val isLocalDemo: Boolean = config.isLocalDemo

    private val api = SupabaseClient(config.supabaseUrl, config.supabaseKey)
    private val sessionStore = SessionStore(if (isDemo) "-demo" else "")

    val auth = AuthRepository(api, sessionStore)
    val profiles = ProfileRepository(api, auth)
    val notifications = NotificationStore(if (isDemo) "-demo" else "")

    val demoSession: DemoSession? = if (isLocalDemo) DemoSession() else null
    val demoLetters: LocalDemoLetterRepository? = if (isLocalDemo && demoSession != null) {
        LocalDemoLetterRepository(
            session = demoSession,
            storage = DemoStore("-demo"),
        )
    } else {
        null
    }

    val letters: LetterRepository = when {
        demoLetters != null -> demoLetters
        isConfigured -> RemoteLetterRepository(api, auth)
        else -> InMemoryLetterRepository(SampleData.letters(currentTimeMillis()))
    }

    fun close() {
        api.close()
    }
}

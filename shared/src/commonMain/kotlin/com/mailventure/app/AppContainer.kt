package com.mailventure.app

import com.mailventure.app.data.InMemoryLetterRepository
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.data.SampleData
import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.data.profile.ProfileRepository
import com.mailventure.app.data.remote.RemoteLetterRepository
import com.mailventure.app.data.remote.SupabaseClient
import com.mailventure.app.data.remote.SupabaseConfig
import com.mailventure.app.util.currentTimeMillis

/**
 * Manual composition root. It chooses the real backend when credentials are
 * present and falls back to the offline demo otherwise, so the UI can always be
 * explored.
 */
class AppContainer(
    val isConfigured: Boolean = SupabaseConfig.isConfigured,
) {
    private val api = SupabaseClient()

    val auth = AuthRepository(api)
    val profiles = ProfileRepository(api, auth)
    val letters: LetterRepository = if (isConfigured) {
        RemoteLetterRepository(api, auth)
    } else {
        InMemoryLetterRepository(SampleData.letters(currentTimeMillis()))
    }

    fun close() {
        api.close()
    }
}

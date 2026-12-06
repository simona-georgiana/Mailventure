package com.mailventure.app.data.auth

import android.content.Context
import com.mailventure.app.AndroidAppContext
import com.mailventure.app.data.remote.MailventureJson

actual class SessionStore actual constructor(namespace: String) {
    private val prefs = AndroidAppContext.context
        ?.getSharedPreferences("mailventure_session$namespace", Context.MODE_PRIVATE)

    actual fun load(): StoredSession? {
        val raw = prefs?.getString(KEY, null) ?: return null
        return runCatching {
            MailventureJson.decodeFromString<StoredSession>(raw)
        }.getOrNull()
    }

    actual fun save(session: StoredSession) {
        prefs?.edit()
            ?.putString(KEY, MailventureJson.encodeToString(session))
            ?.apply()
    }

    actual fun clear() {
        prefs?.edit()?.remove(KEY)?.apply()
    }

    private companion object {
        const val KEY = "stored_session"
    }
}

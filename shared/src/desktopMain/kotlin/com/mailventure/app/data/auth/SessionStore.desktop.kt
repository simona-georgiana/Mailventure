package com.mailventure.app.data.auth

import com.mailventure.app.data.remote.MailventureJson
import java.util.prefs.Preferences

actual class SessionStore actual constructor(namespace: String) {
    private val prefs: Preferences = Preferences.userRoot().node(NODE + namespace)

    actual fun load(): StoredSession? {
        val raw = prefs.get(KEY, null) ?: return null
        return runCatching {
            MailventureJson.decodeFromString<StoredSession>(raw)
        }.getOrNull()
    }

    actual fun save(session: StoredSession) {
        prefs.put(KEY, MailventureJson.encodeToString(session))
    }

    actual fun clear() {
        prefs.remove(KEY)
    }

    private companion object {
        const val NODE = "com/mailventure/app"
        const val KEY = "stored_session"
    }
}

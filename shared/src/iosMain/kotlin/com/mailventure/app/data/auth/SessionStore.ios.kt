package com.mailventure.app.data.auth

import com.mailventure.app.data.remote.MailventureJson
import platform.Foundation.NSUserDefaults

actual class SessionStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun load(): StoredSession? {
        val raw = defaults.stringForKey(KEY) ?: return null
        return runCatching {
            MailventureJson.decodeFromString<StoredSession>(raw)
        }.getOrNull()
    }

    actual fun save(session: StoredSession) {
        defaults.setObject(MailventureJson.encodeToString(session), forKey = KEY)
    }

    actual fun clear() {
        defaults.removeObjectForKey(KEY)
    }

    private companion object {
        const val KEY = "stored_session"
    }
}

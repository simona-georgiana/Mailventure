package com.mailventure.app.data.auth

import com.mailventure.app.data.remote.MailventureJson
import platform.Foundation.NSUserDefaults

actual class SessionStore actual constructor(namespace: String) {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val key = KEY + namespace

    actual fun load(): StoredSession? {
        val raw = defaults.stringForKey(key) ?: return null
        return runCatching {
            MailventureJson.decodeFromString<StoredSession>(raw)
        }.getOrNull()
    }

    actual fun save(session: StoredSession) {
        defaults.setObject(MailventureJson.encodeToString(session), forKey = key)
    }

    actual fun clear() {
        defaults.removeObjectForKey(key)
    }

    private companion object {
        const val KEY = "stored_session"
    }
}

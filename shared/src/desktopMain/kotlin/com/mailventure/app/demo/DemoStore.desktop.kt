package com.mailventure.app.demo

import com.mailventure.app.data.remote.MailventureJson
import java.util.prefs.Preferences

actual class DemoStore actual constructor(namespace: String) : DemoLetterStorage {
    private val prefs: Preferences =
        Preferences.userRoot().node("com/mailventure/app/demo" + namespace)

    override fun load(): List<DemoLetterRecord> {
        val raw = prefs.get(KEY, null) ?: return emptyList()
        return runCatching {
            MailventureJson.decodeFromString<List<DemoLetterRecord>>(raw)
        }.getOrDefault(emptyList())
    }

    override fun save(records: List<DemoLetterRecord>) {
        prefs.put(KEY, MailventureJson.encodeToString(records))
    }

    override fun clear() {
        prefs.remove(KEY)
    }

    private companion object {
        const val KEY = "letters"
    }
}

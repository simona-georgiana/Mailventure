package com.mailventure.app.demo

import android.content.Context
import com.mailventure.app.AndroidAppContext
import com.mailventure.app.data.remote.MailventureJson

actual class DemoStore actual constructor(namespace: String) : DemoLetterStorage {
    private val prefs = AndroidAppContext.context
        ?.getSharedPreferences("mailventure_demo$namespace", Context.MODE_PRIVATE)

    override fun load(): List<DemoLetterRecord> {
        val raw = prefs?.getString(KEY, null) ?: return emptyList()
        return runCatching {
            MailventureJson.decodeFromString<List<DemoLetterRecord>>(raw)
        }.getOrDefault(emptyList())
    }

    override fun save(records: List<DemoLetterRecord>) {
        prefs?.edit()
            ?.putString(KEY, MailventureJson.encodeToString(records))
            ?.apply()
    }

    override fun clear() {
        prefs?.edit()?.remove(KEY)?.apply()
    }

    private companion object {
        const val KEY = "letters"
    }
}

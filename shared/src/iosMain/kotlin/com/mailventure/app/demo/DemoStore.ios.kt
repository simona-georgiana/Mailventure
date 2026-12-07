package com.mailventure.app.demo

import com.mailventure.app.data.remote.MailventureJson
import platform.Foundation.NSUserDefaults

actual class DemoStore actual constructor(namespace: String) : DemoLetterStorage {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val key = "demo_letters$namespace"

    override fun load(): List<DemoLetterRecord> {
        val raw = defaults.stringForKey(key) ?: return emptyList()
        return runCatching {
            MailventureJson.decodeFromString<List<DemoLetterRecord>>(raw)
        }.getOrDefault(emptyList())
    }

    override fun save(records: List<DemoLetterRecord>) {
        defaults.setObject(MailventureJson.encodeToString(records), forKey = key)
    }

    override fun clear() {
        defaults.removeObjectForKey(key)
    }
}

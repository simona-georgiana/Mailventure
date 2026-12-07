package com.mailventure.app.demo

import com.mailventure.app.model.Profile

/**
 * Optional hosted demo backend.
 *
 * The fast demo works without this: when both values are blank the demo entry
 * points run a completely local, on-device simulation (see
 * [LocalDemoLetterRepository]). Filling them in switches the demo to a separate
 * Free-plan Supabase project, which is useful when you want two physical
 * devices to exchange a letter.
 *
 * Both values are public and safe to commit. Never put a service_role key here.
 */
object DemoBackend {
    const val URL: String = ""
    const val ANON_KEY: String = ""

    val isConfigured: Boolean
        get() = URL.isNotBlank() && ANON_KEY.isNotBlank()
}

/**
 * One of the two travellers in the showcase.
 *
 * [email] and [password] are only used by the optional hosted demo backend.
 * The default local demo never sends them anywhere; it simply switches the
 * active traveller on this device.
 */
data class DemoAccount(
    val id: String,
    val email: String,
    val password: String,
    val handle: String,
    val displayName: String,
    val role: String,
) {
    fun toProfile(): Profile = Profile(
        id = id,
        handle = handle,
        displayName = displayName,
    )
}

/**
 * Ada and Sam are fixed demo identities. In the local demo they are not
 * Supabase users at all; they are two roles that share one on-device letter
 * store. If you configure the optional hosted backend, create matching
 * accounts in that separate project.
 */
object DemoAccounts {
    val sender = DemoAccount(
        id = "demo-ada",
        email = "mailventure.demo.sender@example.com",
        password = "MailventureDemoSender1!",
        handle = "ada_demo",
        displayName = "Ada",
        role = "sender",
    )

    val recipient = DemoAccount(
        id = "demo-sam",
        email = "mailventure.demo.recipient@example.com",
        password = "MailventureDemoRecipient1!",
        handle = "sam_demo",
        displayName = "Sam",
        role = "recipient",
    )

    val all: List<DemoAccount> = listOf(sender, recipient)

    fun byEmail(email: String?): DemoAccount? =
        all.firstOrNull { it.email.equals(email, ignoreCase = true) }

    fun byId(id: String?): DemoAccount? =
        all.firstOrNull { it.id == id }

    fun byHandle(handle: String?): DemoAccount? =
        all.firstOrNull { it.handle.equals(handle, ignoreCase = true) }

    /** The other traveller, used for the one-tap account switch. */
    fun otherThan(account: DemoAccount): DemoAccount =
        all.first { it.id != account.id }

    /**
     * Handle search for the compose screen. The current traveller is excluded
     * so the demo always sends to the opposite side of the conversation.
     */
    fun search(query: String, excludeId: String? = null): List<Profile> {
        val trimmed = query.trim().lowercase()
        if (trimmed.length < 2) return emptyList()
        return all
            .filter { it.id != excludeId }
            .filter {
                it.handle.lowercase().contains(trimmed) ||
                    it.displayName.lowercase().contains(trimmed)
            }
            .map { it.toProfile() }
    }
}

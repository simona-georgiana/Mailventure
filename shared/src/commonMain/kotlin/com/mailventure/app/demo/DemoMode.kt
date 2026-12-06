package com.mailventure.app.demo

/**
 * The public, disposable demo backend.
 *
 * These values are only selected by the demo entry points (the Android `demo`
 * build type and the Desktop `runDemo` task). The production app always uses
 * [com.mailventure.app.data.remote.SupabaseConfig] instead.
 *
 * Fill in the URL and publishable key of the separate Free-plan demo project.
 * Both are public and safe to commit. Never put a service_role key here.
 */
object DemoBackend {
    const val URL: String = ""
    const val ANON_KEY: String = ""

    val isConfigured: Boolean
        get() = URL.isNotBlank() && ANON_KEY.isNotBlank()
}

/** One of the two real accounts that live in the demo project. */
data class DemoAccount(
    val email: String,
    val password: String,
    val handle: String,
    val displayName: String,
    val role: String,
)

/**
 * The two real Supabase accounts used by the showcase. They are created in the
 * demo project only; their passwords are public on purpose and grant access to
 * nothing but disposable demo data.
 */
object DemoAccounts {
    val sender = DemoAccount(
        email = "mailventure.demo.sender@example.com",
        password = "MailventureDemoSender1!",
        handle = "ada_demo",
        displayName = "Ada",
        role = "sender",
    )

    val recipient = DemoAccount(
        email = "mailventure.demo.recipient@example.com",
        password = "MailventureDemoRecipient1!",
        handle = "sam_demo",
        displayName = "Sam",
        role = "recipient",
    )

    val all: List<DemoAccount> = listOf(sender, recipient)

    fun byEmail(email: String?): DemoAccount? =
        all.firstOrNull { it.email.equals(email, ignoreCase = true) }
}

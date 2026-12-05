package com.mailventure.app.data.remote

/**
 * Connection details for the free Supabase project.
 *
 * Both values are safe to ship inside the app:
 *  - the project URL is public;
 *  - the `anon` key is a public client key, and every table is protected by
 *    row-level security.
 *
 * The `service_role` key must never be placed here or committed anywhere.
 *
 * Leave both values blank to run the app in offline demo mode. Fill them in
 * after creating a free Supabase project; see docs/SUPABASE_SETUP.md.
 */
object SupabaseConfig {
    const val URL: String = "https://semuomsckffowaqjyyun.supabase.co"
    const val ANON_KEY: String = "sb_publishable_4J3Dhj9_fitubx7ageU8AQ_JGSvnRQo"

    val isConfigured: Boolean
        get() = URL.isNotBlank() && ANON_KEY.isNotBlank()
}

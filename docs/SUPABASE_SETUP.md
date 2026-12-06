# Connecting Mailventure to a free Supabase backend

Mailventure talks to [Supabase](https://supabase.com) using only the **free
plan**. No credit card, billing account, subscription or trial is involved. The
free tier is enough for the contest:

- 500 MB Postgres database
- 50,000 monthly active users
- 5 GB egress per month
- 2 projects per organisation
- The project pauses after 7 days without activity and can be restored for free

If a free limit is ever reached, the app degrades (shows an error) instead of
incurring a charge.

> **This repository is already connected.** The values in `SupabaseConfig.kt`
> point at a live free project. Follow this guide when creating a fresh project
> or a fork; the steps are the same.

## 1. Create the project

1. Sign up at <https://supabase.com> with an email address.
2. Choose **New project**.
3. Pick an organisation, a project name (for example `mailventure`), a strong
   database password, and the region closest to you.
4. Confirm the plan is **Free**. Do not add a payment method.
5. Wait for the project to finish provisioning (about two minutes).

## 2. Disable email confirmation

Mailventure uses email + password sign-in and does **not** send confirmation
emails. This avoids the strict rate limit on Supabase's built-in email sender.

1. Open **Authentication → Providers → Email**.
2. Turn **Confirm email** off.
3. Save.

New accounts can then sign in immediately after sign-up.

## 3. Create the schema

1. Open **SQL Editor** in the Supabase dashboard.
2. Open [`supabase/migrations/0001_init.sql`](../supabase/migrations/0001_init.sql)
   from this repository.
3. Paste the whole file into the editor and click **Run**.
4. Open [`supabase/migrations/0002_journey_events.sql`](../supabase/migrations/0002_journey_events.sql)
   and run it the same way. It adds the journey diary table and the
   membership-checked event sync function without changing existing letters.
5. Both scripts are idempotent, so they are safe to run again.

This creates the tables, enables Row Level Security, installs the
server-authoritative `create_letter` function, seeds all 38 cities, and adds the
read-only journey diary. Event times are recomputed on the server from the
letter's own journey window, so a client cannot move an arrival.

## 4. Copy the public credentials

1. Open **Project Settings → API**.
2. Copy **Project URL**, for example `https://abcdefghijkl.supabase.co`.
3. Copy the **publishable** key (or the legacy **anon / public** key).

Open
[`shared/src/commonMain/kotlin/com/mailventure/app/data/remote/SupabaseConfig.kt`](../shared/src/commonMain/kotlin/com/mailventure/app/data/remote/SupabaseConfig.kt)
and fill in both values:

```kotlin
object SupabaseConfig {
    const val URL: String = "https://YOUR-PROJECT.supabase.co"
    const val ANON_KEY: String = "YOUR-ANON-KEY"
}
```

Both values are safe to commit: the URL is public and the `anon` key is a
public client key. Every table is protected by Row Level Security, so the key
cannot read anyone else's letters.

> **Never** put the `service_role` key in the app or in the repository. It
> bypasses Row Level Security.

When both values are blank the app runs in a clearly labelled offline demo
mode. Fill them in to send real letters.

## 5. Create two test travellers

1. Install the app on two devices, or run the Android emulator and the Desktop
   app side by side.
2. On each device, create an account with a different email address.
3. Choose a different handle on each device (for example `amelia` and `noah`).
4. From the first device, compose a letter and search for the other handle.
5. Send it. The recipient sees it travelling, but cannot read the words until
   the journey ends.

To test delivery quickly, choose **Airplane** between two nearby cities (for
example London → Paris). The server clamps the shortest journey to 30 minutes.

## 6. How the security works

- `letters` are readable only by their sender and recipient.
- `letter_contents` are readable by the sender at any time, and by the
  recipient only when `now() >= journey_end`. This check runs in Postgres, not
  in the client, so a modified client cannot read a sealed letter.
- Journey timestamps are computed by the `create_letter` function from the
  seeded city coordinates. The client never supplies them.
- The client only ever holds the public `anon` key plus the signed-in user's
  access token.

## 7. Troubleshooting

| Symptom | Fix |
| --- | --- |
| "Email confirmation is still enabled" | Repeat step 2. |
| "No traveller found with that handle" | The other account must finish handle onboarding first. |
| "Your session expired" | Sign in again. |
| Project paused | Open the Supabase dashboard and restore the project. |
| Offline demo banner still shows | `SupabaseConfig.URL` or `ANON_KEY` is blank. |

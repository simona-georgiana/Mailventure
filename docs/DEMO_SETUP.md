# Fast demo mode

Mailventure has two completely separate ways to run:

| Mode | Backend | Journey length | Entry point |
| --- | --- | --- | --- |
| Normal | Live production Supabase project | Real, server-calculated (30 min - 30 days) | `assembleDebug` / `:desktopApp:run` |
| Fast demo | Separate free Supabase demo project | 90-150 seconds, server-calculated | `assembleDemo` / `:desktopApp:runDemo` |

The demo is a **second Supabase project on the Free plan**. It contains no real
user data and its `create_letter()` function is the only place where journeys
are shortened. The production project, its users, its letters, its RLS policies
and its journey durations are never modified. No billing, card, trial or paid
plan is involved. The Free plan allows two active projects, so this remains
€0.

## 1. Create the demo project (about 5 minutes)

1. Open the Supabase dashboard and create a **new project**.
   - Plan: **Free**. Never add billing details.
   - Region: the closest free region (for example Frankfurt).
2. Wait until the project is ready.
3. Open **SQL Editor** and run the contents of
   [`supabase/migrations/0001_init.sql`](../supabase/migrations/0001_init.sql).
   This creates the same tables, RLS policies and city catalogue as production.
4. Run
   [`supabase/migrations/0002_journey_events.sql`](../supabase/migrations/0002_journey_events.sql)
   in the same SQL editor. This adds the journey diary table and its
   membership-checked sync function, so the demo shows the same diary as
   production.
5. Open **Authentication > Users** and create two users with **Auto Confirm
   User** enabled:

   | Role | Email | Password |
   | --- | --- | --- |
   | Sender | `mailventure.demo.sender@example.com` | `MailventureDemoSender1!` |
   | Recipient | `mailventure.demo.recipient@example.com` | `MailventureDemoRecipient1!` |

   These addresses are never emailed; confirmation is off. They exist only in
   the disposable demo project.
6. Open **SQL Editor** again and run
   [`supabase/demo/0001_demo.sql`](0001_demo.sql). This seeds the `ada_demo`
   and `sam_demo` profiles and installs the demo-only fast `create_letter()`.
   Re-running it is safe.

   **Never run this file against the production project.** It is deliberately
   stored outside `supabase/migrations` so a normal `supabase db push` cannot
   pick it up.
7. Open **Authentication > Sign In / Providers > Email** and make sure:
   - **Enable email provider** is on.
   - **Confirm email** is off (the app needs an immediate session).
   - **Allow new users to sign up** is off. The demo uses the two accounts
     above, so public sign-ups are unnecessary and can be disabled after the
     users are created.
8. Open **Project Settings > API** and copy:
   - **Project URL** (`https://<ref>.supabase.co`)
   - **Publishable key** (`sb_publishable_...`)

   Both are public and safe to ship. Never copy or commit the `service_role`
   secret.

## 2. Wire the public demo credentials

Put the URL and publishable key into
`shared/src/commonMain/kotlin/com/mailventure/app/demo/DemoMode.kt`:

```kotlin
object DemoBackend {
    const val URL = "https://<demo-ref>.supabase.co"
    const val ANON_KEY = "sb_publishable_<demo-key>"
}
```

The demo account emails, passwords, handles and display names are defined in
the same file and must match the users created in step 1.4. They are committed
on purpose: the demo project is disposable and contains no real data.

The normal build never selects this backend. `DemoMode.kt` is only read when
the demo entry point passes `AppConfig.demo()`.

## 3. Launch

Android, production (unchanged):

```bash
./gradlew :androidApp:installDebug
```

Android, fast demo (separate app id, installable next to production):

```bash
./gradlew :androidApp:installDemoDebug
```

The demo app is named **Mailventure Demo** and its package id ends in `.demo`.
If your Gradle version names the task differently, `./gradlew :androidApp:tasks`
lists the generated `assembleDemo` / `installDemo` tasks.

Desktop, production:

```bash
./gradlew :desktopApp:run
```

Desktop, fast demo:

```bash
./gradlew :desktopApp:runDemo
```

## 4. Demonstrate the full delivery

One device is enough because the demo sign-in screen has one-tap buttons for
both accounts; two devices work too.

1. Start the demo build. The sign-in screen shows **Demo mode** and two buttons.
2. Tap **Continue as Ada (sender)**. Ada is a real Supabase account in the demo
   project.
3. Compose a letter:
   - Search for `sam_demo`.
   - Choose two different cities (for example Madrid → London).
   - Pick any transport and messenger, write a short message, and send.
4. The journey screen opens with the route focused, progress moving, and the
   sender's own words visible (the sender always sees their letter).
5. Tap **Continue as Sam (recipient)** (sign out first if the button is not
   visible). Sam is a second real account, not a local simulation. His inbox
   shows the letter as travelling and the words stay sealed.
6. Open the letter as Sam. The map shows live progress and the message area says
   the words are sealed until arrival. A direct API call cannot bypass this:
   the RLS policy only releases `letter_contents` when `now() >= journey_end`.
7. Wait 90-150 seconds. The app refreshes every few seconds in demo mode. On
   arrival the letter unlocks for Sam, and the words become readable. The sender
   never had to touch the server and neither client can rewrite the timestamps.

To repeat quickly, compose another letter. To show the two sides side by side,
run the demo on Android and Desktop at the same time and sign in as Ada on one
and Sam on the other.

## 5. Safety properties

- **Real two-account communication:** both clients use Supabase Auth and
  PostgREST against the demo project.
- **Server-authoritative timing:** only `create_letter()` writes
  `journey_start` / `journey_end`; there is still no UPDATE policy on `letters`.
- **Recipient locking:** `letter_contents` keeps the production RLS rule, so the
  recipient cannot read before arrival.
- **Data isolation:** the demo project shares no tables, users or keys with
  production.
- **No secret key:** every client uses only the public publishable key.
- **Hidden from production:** the normal entry point never selects the demo
  backend and has no demo sign-in buttons. Android ships it as a separate app
  id; Desktop as a separate Gradle task and window title.

## 6. Troubleshooting

- **"Demo backend not configured":** the URL/key in `DemoMode.kt` are still
  empty or the demo build was compiled before they were filled in. Rebuild.
- **Sign-in fails:** confirm the two users exist, email confirmation is off,
  and the passwords match `DemoMode.kt`.
- **The project paused:** Free projects pause after seven days without
  activity. Open the dashboard and restore it for free; no data is lost.
- **The letter arrives too fast/slow:** the 90-150 second window lives in
  `supabase/demo/0001_demo.sql`. Change it there and re-run the file in the demo
  project only.

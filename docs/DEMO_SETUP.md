# Fast demo mode

Mailventure has two completely separate ways to run:

| Mode | Backend | Journey length | Entry point |
| --- | --- | --- | --- |
| Normal | Live production Supabase project | Real, server-calculated (30 min - 30 days) | `assembleDebug` / `:desktopApp:run` |
| Fast demo (default) | None; local on-device store | 90-150 seconds | `assembleDemo` / `:desktopApp:runDemo` |

The default Fast Demo needs **no setup at all**: no Supabase project, no API key,
no environment variable and no network connection. Ada and Sam are two roles
over one local letter store, so a judge can test both sides on a single device.
The production project, its users, its letters, its RLS policies and its journey
durations are never modified.

## 1. Run it

Android, separate app id, installable next to production:

```bash
./gradlew :androidApp:installDemo
```

Desktop, separate window titled **Mailventure Demo**:

```bash
./gradlew :desktopApp:runDemo
```

The demo app is named **Mailventure Demo** and its package id ends in `.demo`.
`./gradlew :androidApp:tasks --all` lists the generated `assembleDemo` and
`installDemo` tasks.

## 2. Demonstrate the full delivery

1. Open the demo. It starts on a traveller picker, not a sign-in form.
2. Choose **Continue as Ada · sender**.
3. Compose a letter:
   - Search for `sam_demo` and select Sam.
   - Choose two different cities (for example Madrid → London).
   - Pick any transport and messenger, write a short message, and send.
4. The journey screen opens with the route focused, progress moving, and Ada's
   own words visible. The sender always sees their letter.
5. Tap **Switch to Sam** in the banner, or use **Profile → Sign out**.
6. Open **Letters → Inbox**. Sam sees the same route, map and diary, but the
   words stay sealed.
7. Wait 90-150 seconds. The demo refreshes every second. On arrival the letter
   unseals automatically for Sam, and the card reads **Arrived · Seal broken**.
8. Switch back to Ada. The outbox shows the same letter as delivered, with the
   same journey diary.

To start clean, use **Reset demo letters** on the welcome screen. Local demo
letters persist across app restarts until they are reset or the app's storage is
cleared.

## 3. How the local demo works

- `AppConfig.demo()` selects `LocalDemoLetterRepository` whenever `DemoBackend`
  is blank.
- `DemoSession` holds the active role, Ada or Sam. Switching roles does not use
  authentication and does not contact a server.
- `DemoStore` persists the shared letter records with platform storage
  (`SharedPreferences`, `NSUserDefaults` or Java preferences), namespaced with
  `-demo`.
- The recipient view sets `message = null` until `journey_end`, mirroring the
  production sealed-letter rule. The route, timestamps and diary remain visible.
- `DemoJourney` maps the real route distance into a 90-150 second window. The
  production `JourneyMath` clamp is unchanged.
- `JourneyEventGenerator` produces the same deterministic diary used by the
  production UI.

This is a deliberate on-device simulation, not a second production backend. It
is labelled as a demo in the UI so nobody mistakes it for real delivery.

## 4. Optional hosted demo backend

Use this only if you want two physical devices to exchange a demo letter through
Supabase. It is not needed for the public demo, judging or the single-device
walkthrough above.

### 4.1 Create the demo project (about 5 minutes)

1. Open the Supabase dashboard and create a **new project**.
   - Plan: **Free**. Never add billing details.
   - Region: the closest free region (for example Frankfurt).
2. Wait until the project is ready.
3. Open **SQL Editor** and run the contents of
   [`supabase/migrations/0001_init.sql`](../supabase/migrations/0001_init.sql).
4. Run
   [`supabase/migrations/0002_journey_events.sql`](../supabase/migrations/0002_journey_events.sql)
   in the same SQL editor. This adds the journey diary table and its
   membership-checked sync function.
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
     above, so public sign-ups are unnecessary.
8. Open **Project Settings > API** and copy:
   - **Project URL** (`https://<ref>.supabase.co`)
   - **Publishable key** (`sb_publishable_...`)

   Both are public and safe to ship. Never copy or commit the `service_role`
   secret.

### 4.2 Wire the optional credentials

Put the URL and publishable key into
`shared/src/commonMain/kotlin/com/mailventure/app/demo/DemoMode.kt`:

```kotlin
object DemoBackend {
    const val URL = "https://<demo-ref>.supabase.co"
    const val ANON_KEY = "sb_publishable_<demo-key>"
}
```

The demo account emails, passwords, handles and display names are defined in
the same file and must match the users created in step 5. They are committed on
purpose: the demo project is disposable and contains no real data.

With those values filled, `AppConfig.demo()` selects the hosted demo path
instead of the local store. The normal production build never selects this
backend, and the demo sign-in screen offers one-tap buttons for the two real
demo accounts.

## 5. Safety properties

### Local demo

- **No backend:** no Supabase project, URL, key or network request is involved.
- **Separate storage:** demo letters use a `-demo` namespace and are never mixed
  with production session or notification state.
- **Production untouched:** the normal entry point never selects the demo
  repository, and Android ships the demo as a separate app id.
- **Honest simulation:** the UI labels the mode as a demo, and the sealed state
  is enforced by the demo repository rather than claimed as server security.

### Optional hosted demo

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

- **The demo shows a sign-in form:** you opened the production app or an older
  demo APK. Install the current `Mailventure-demo.apk`; it opens on the Ada/Sam
  traveller picker.
- **A demo letter is missing:** switch back to the traveller who sent it, or use
  **Reset demo letters**. Clearing the app's storage also removes local demo
  data.
- **The letter arrives too fast or too slowly:** the 90-150 second window is in
  `DemoJourney` in
  `shared/src/commonMain/kotlin/com/mailventure/app/demo/LocalDemoLetterRepository.kt`.
- **Hosted demo sign-in fails:** confirm the two users exist, email confirmation
  is off, and the passwords match `DemoMode.kt`.
- **The hosted project paused:** Free projects pause after seven days without
  activity. Open the dashboard and restore it for free; no data is lost.
- **The hosted letter arrives too fast or too slowly:** the window lives in
  `supabase/demo/0001_demo.sql`. Change it there and re-run the file in the demo
  project only.

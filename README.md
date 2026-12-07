# Mailventure

Mailventure is a Kotlin Multiplatform app about letters that travel the world.
You write a letter, choose a route, a transport and a messenger, and then follow
the journey on a hand-drawn world map. A letter is not a chat message: it has a
fixed route and arrives when its journey is complete.

The project is built for the **Kotlin Multiplatform Contest 2027** and prepared
for the **KotlinConf 2027** jury. It runs on **Android**, **iOS** and
**Desktop** from one shared Compose Multiplatform codebase.

## Demo

A 90-second walkthrough of the complete journey: compose a letter, send it
across the living atlas, follow the messenger, and open the letter after it
arrives.

https://github.com/user-attachments/assets/e2c42f51-e0f5-44f4-a163-0cb14e533555

*The same recording is kept in this repository as [`demo.mp4`](demo.mp4)
(1080p, 7.4 MB).*

---

## How to Try Mailventure

The app is already connected to its live Supabase backend. **You do not need to
create a Supabase project, set environment variables, or paste API keys.** The
public project URL and publishable key are committed in
[`SupabaseConfig.kt`](shared/src/commonMain/kotlin/com/mailventure/app/data/remote/SupabaseConfig.kt);
row-level security protects every table.

There are three ways to try it:

| Path | What you get | Setup |
|---|---|---|
| **Watch the demo** | The 90-second tour above | None |
| **Fast demo** | The complete Ada → Sam journey on one device; arrivals in 90–150 seconds | Install the demo APK. No account, backend or API key |
| **Full app** | Real accounts, two-device letters and live journeys | Install the production APK or run Desktop |

**Short on time?** Install the Fast Demo APK below. It is the quickest way to
test sending, the map, the journey diary, the sealed letter and the arrival
unlock without creating an account.

### Fast demo (recommended for judges)

The Fast Demo is a separate, side-by-side app. It runs entirely on the device:
there is no Supabase project, no environment variable and no API key to
configure. Ada and Sam are two roles over one local letter store, so you can
test both sides on a single phone.

1. Download
   [`Mailventure-demo.apk`](https://github.com/simona-georgiana/Mailventure/raw/main/apks/Mailventure-demo.apk)
   and install it:

   ```bash
   adb install -r apks/Mailventure-demo.apk
   ```

2. Open **Mailventure Demo** and choose **Continue as Ada · sender**.
3. Choose **Write a letter**, search for `sam_demo`, write a message, pick any
   route and transport, then choose **Send letter**.
4. Tap **Switch to Sam** in the banner at the top. Sam's inbox shows the same
   letter travelling, with the words sealed.
5. Wait 90–150 seconds. The app refreshes every second; on arrival the letter
   unseals automatically. Switch back to Ada to see the delivered outbox and the
   same journey diary.

Use **Profile → Sign out** to return to the traveller picker. The welcome screen
also has **Reset demo letters** for a clean start. The Fast Demo never touches
the production database or the production app.

To run the same Fast Demo on Desktop:

```bash
./gradlew :desktopApp:runDemo
```

### Full app (production backend)

#### Android

1. Download
   [`Mailventure-production-debug.apk`](https://github.com/simona-georgiana/Mailventure/raw/main/apks/Mailventure-production-debug.apk).
2. Install it by dragging the file onto an open Android Emulator window, or from
   the repository root:

   ```bash
   adb install -r apks/Mailventure-production-debug.apk
   ```

3. Open **Mailventure** and sign in or create an account.

The app requires **Android 8.0 (API 26) or newer**. The `debug` suffix only
means the APK is debug-signed; it is the real app connected to the live
production backend.

#### Desktop

Requirements: JDK 17 or newer.

```bash
./gradlew :desktopApp:run
```

The Desktop app uses the same production backend and opens the same sign-in
screen. To build a native package for the current operating system:

```bash
./gradlew :desktopApp:packageDistributionForCurrentOS
```

### Test the production Ada → Sam journey

This is the real two-account flow against the already-configured production
backend. No Supabase project or key is needed. Use two clients for the clearest
result: Android plus Desktop, two emulators or devices, or one client and switch
accounts when asked.

#### 1. Create the two accounts

On the first client:

1. Choose **Create your account**.
2. Enter any two different email addresses you can remember. No confirmation
   email is sent.
3. Choose a password of at least 6 characters.
4. Pick a handle such as `ada_demo` if it is still free, otherwise any unique
   handle, and set the display name to **Ada**.

Repeat on the second client for **Sam**, using a different email address and a
different handle such as `sam_demo`. Handles are public and unique; email
addresses are never shown to other travellers.

If you only have one client, use **Profile → Sign out** and sign in as the other
account. The letter journey continues on the server while you switch.

#### 2. Send a letter as Ada

1. On Home, choose **Write a letter**.
2. **The letter:** search for Sam's handle, select the result, write a message
   of up to 300 characters, then choose **Continue**.
3. **The route:** choose two different cities, for example Madrid → London, and
   pick a transport. The route preview shows the distance, stops and estimated
   journey time. Choose **Continue**.
4. **The messenger:** choose a messenger personality and an adventure level,
   review the summary, then choose **Send letter**.

The journey screen opens with the route focused on the map. Ada sees her own
words immediately, because the sender can always read the letter.

#### 3. Follow the journey

- The map shows the route, the messenger's current position and the remaining
  time. Use `+`, `−` and **Reset**, or drag, scroll and pinch to explore.
- The **Journey diary** fills with deterministic moments from the road, such as
  departures, city stops, cafés, weather, borders and delays.
- The bell on Home collects the latest journey updates. **Up next** shows the
  next diary moment.
- Close and reopen the app: progress is derived from server timestamps, so the
  journey keeps moving while the app is closed.

#### 4. Receive as Sam

1. Sign in as Sam on the second client.
2. Open **Letters → Inbox** and select the travelling letter.
3. Sam can see the route, progress and diary, but the message stays sealed. The
   words are withheld by Postgres row-level security until the journey ends, not
   just hidden by the client.
4. Leave the app open, or choose **Refresh journey**. On arrival the letter
   unlocks automatically and the card reads **Arrived · Seal broken**. If it has
   not opened yet, use the **Unseal letter** button.
5. Back on Ada's client, the same letter is marked **Delivered**, and both sides
   see the same journey diary.

#### Production journey timing

Production journeys are intentionally real: the server clamps them to **30
minutes – 30 days**, and no client can shorten that. A short route and a fast
transport give the quickest result, but arrival still takes at least half an
hour. Use the Fast Demo above if you want to see the complete arrival sequence
in 90–150 seconds.

### Fast demo vs production

| | Fast Demo APK | Production app |
|---|---|---|
| **Backend** | None; local on-device store | Live Supabase project, already configured |
| **Accounts** | Ada and Sam roles, switch in one tap | Real email/password accounts |
| **Arrival** | 90–150 seconds | 30 minutes – 30 days |
| **Scope** | One device, both sides of the letter | Two devices or two accounts |
| **Production data** | Never touched | Real, persistent letters |

The Fast Demo is a clearly labelled simulation for the contest. The production
app keeps the real server rules, authentication, row-level security and sealed
recipient content. Developers who specifically want two devices on a disposable
Supabase project can use the optional hosted-demo path in
[docs/DEMO_SETUP.md](docs/DEMO_SETUP.md); judges do not need it.

### What to verify

In the **Fast Demo**, verify that:

- Ada sees her own words immediately in the outbox.
- Sam sees the travelling letter, route, map and diary, but not the words.
- The banner switches between Ada and Sam without losing the journey.
- The letter arrives in 90–150 seconds and unseals automatically for Sam.
- The same diary and delivered state are visible from both sides.
- **Reset demo letters** starts a clean demo.

In the **production app**, additionally verify:

- Account creation, sign-in and session restore after restarting the app.
- Recipient discovery by handle, with email addresses kept private.
- Route preview, map focus, zoom, pan and reset.
- Journey diary entries and the Home bell update for both participants.
- Progress continues after closing and reopening the app.

### Troubleshooting

- **The Fast Demo shows a sign-in form:** you opened the production APK or an
  older demo APK. Install the current `Mailventure-demo.apk`; it opens on the
  Ada/Sam traveller picker and never asks for an account.
- **The Fast Demo letter is not there:** switch back to the traveller who sent
  it, or use **Reset demo letters** on the welcome screen. Local demo data is
  removed if you clear the app's storage.
- **The letter has not arrived in the Fast Demo:** wait the full 90–150 seconds
  shown by the journey screen. Leaving and reopening the app does not reset the
  clock; progress is derived from timestamps.
- **The app shows “Offline demo”:** the production URL or key is missing. This
  repository already contains both, so rebuild rather than creating a project.
- **Sign-in fails:** check the password length and that you are using the email
  address you signed up with. Email confirmation is disabled, so no message is
  sent.
- **A handle is rejected:** handles are 3–20 lowercase letters, numbers or `_`,
  and must be unique.
- **A production letter has not arrived:** this is expected. Production travel
  is real time, with a 30-minute minimum. Reopening the app does not skip the
  wait; use the Fast Demo to see the arrival flow quickly.

---

## Status

| Platform | Status | Notes |
|---|---|---|
| **Android** |  Built and run | Production and demo APKs build; verified on an emulator |
| **Desktop (JVM)** |  Built and run | `:desktopApp:run` and `:desktopApp:runDemo` launch the app window |
| **iOS** |  Target present, not yet run | The shared iOS framework compiles (`:shared:compileKotlinIosSimulatorArm64`), but this machine has no Xcode, so the iOS app has not been built or launched here |
| **Backend** |  Live, verified with two accounts | Free Supabase project connected; auth, profiles, handle search, letter creation, sealed content and RLS were exercised from this machine. A two-device UI run is still pending |
| **Fast Demo** |  Self-contained | Ada/Sam, sealed content and 90–150-second arrivals verified on one device; no backend or key |

Honesty matters more than a badge: iOS is a real, configured target in the
project, but it is **not claimed as verified** until it has actually been built
and run in Xcode on a Mac. Likewise, the delivery layer is implemented and
compiles on every target, and it has been exercised against a live free Supabase
project using the same REST and RPC calls the app makes. A full two-device UI
run is still pending.

The APKs in [`apks/`](apks/) were installed on an Android emulator while
preparing this guide: the production APK opens on the live sign-in screen and
the demo APK opens on the Ada/Sam traveller picker.

---

## Features

- **Real accounts** — email and password sign-up/sign-in against a free
  Supabase project, with the session restored on the next launch. Email
  confirmation is disabled, so no confirmation email is sent.
- **Public travelling identity** — each user chooses a unique handle and display
  name. Email addresses are never shown to other users.
- **Recipient discovery** — search other travellers by handle while composing a
  letter. A letter can only be sent to a registered user.
- **Compose letter flow** — recipient, message, origin and destination cities,
  transport (walking, bicycle, train, boat, airplane), messenger personality and
  adventure level.
- **Server-authoritative journeys** — the backend computes the start and end of
  each journey from the seeded city coordinates, so two devices always agree and
  a modified client cannot shorten a trip.
- **Sealed until arrival** — letter contents live in a separate table. The
  sender can always read them; the recipient only when `now() >= journey_end`,
  enforced by Postgres Row Level Security rather than the client.
- **Real-time journey** — progress, remaining time and messenger position are
  derived from wall-clock timestamps, so a journey keeps moving while the app is
  closed.
- **Geographically believable routes** — every journey is a great-circle polyline
  through real intermediate places chosen for the transport: towns and cities
  for trains, cars, bicycles and walking, coastal stops for boats, and a direct
  path for planes. The messenger follows the polyline, not a straight screen
  line.
- **Journey diary and updates** — deterministic, server-stored moments for
  departures, city stops, cafés, meetings, weather, borders, delays, approach
  and arrival. Sender and recipient read the same diary, written in the
  messenger's voice, and a bell on Home collects the latest updates.
- **Inbox and outbox** — received and sent letters are separated, each showing
  travelling and delivered states.
- **Natural Earth atlas map** — 202 real country shapes and 1,429 coastline
  paths (Natural Earth 1:50m, public domain) with borders, country labels at
  zoom, 1,251 route places, route-focused opening, visible `+` / `−` / Reset
  controls, constrained panning, wheel and drag zoom on Desktop, pinch-to-zoom
  on Android.
- **Self-contained Fast Demo** — a separate demo APK runs Ada and Sam on one
  device with a local letter store, sealed recipient content and 90–150-second
  journeys. No Supabase project, API key or network is needed, and production
  users, letters, RLS and journey durations are untouched. An optional hosted
  demo project is available for two-device demos; see
  [docs/DEMO_SETUP.md](docs/DEMO_SETUP.md).
- **Profile** — travel statistics, preferences, account details and sign-out.
- **Shared UI** — the same Compose Multiplatform screens run on Android, iOS and
  Desktop.

---

## Tech stack

- Kotlin 2.4.21
- Compose Multiplatform 1.13.0 (Material 3)
- Gradle 9.9.3, Android Gradle Plugin 9.3.1
- Android: compileSdk 37.1, minSdk 26, targetSdk 37
- JVM target 11 for the shared Android code, 17 for the Desktop app
- `kotlinx-coroutines`, `kotlinx-datetime`, `kotlinx-serialization-json`
- Ktor 3.6.2 client (OkHttp on Android, Darwin on iOS, CIO on Desktop)
- Supabase Free (Postgres, Auth, Row Level Security) — no card, no billing
- `kotlin-test` for shared tests

No paid services, subscriptions or billing are used by the project.

---

## Project structure

```
Mailventure/
├── androidApp/          Android application entry point
├── desktopApp/          Desktop (JVM) application entry point
├── iosApp/              iOS application entry point (SwiftUI + shared framework)
├── shared/              Shared Compose Multiplatform code
│   └── src/
│       ├── commonMain/  UI, models, journey maths, networking, auth
│       ├── androidMain/ Android actuals (HTTP engine, session store, back handling)
│       ├── iosMain/     iOS actuals
│       ├── desktopMain/ Desktop actuals
│       ├── commonTest/  Shared unit tests
│       ├── androidHostTest/
│       └── iosTest/
├── supabase/
│   ├── migrations/      Production Postgres schema, RLS policies and RPCs
│   └── demo/            Demo-project-only fast journey SQL (never production)
├── docs/
│   ├── SUPABASE_SETUP.md
│   └── DEMO_SETUP.md    Separate free demo project and launch instructions
├── apks/                Prebuilt demo and production debug APKs
├── gradle/libs.versions.toml
├── LICENSE              MIT
└── README.md
```

---

## Developer setup (optional)

Everything in this section is for building from source, running tests, or
working on the optional fast demo. A jury member can try the app from the
prebuilt APKs above without any of it.

### Requirements

- JDK 17 or newer (the Gradle daemon is configured for a compatible JDK)
- Android SDK for the Android app (set `ANDROID_HOME` or `local.properties`)
- Xcode on macOS only if you want to build the iOS app

### Android from source

```bash
./gradlew :androidApp:assembleDebug
```

The APK is written to
`androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

To install it on a running emulator or device:

```bash
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

### Desktop from source

```bash
./gradlew :desktopApp:run
```

### iOS

Open `iosApp/iosApp.xcodeproj` in Xcode, choose a simulator, and run the
`iosApp` scheme. The Xcode project builds the `Shared` framework from the
Gradle project.

From the command line you can verify that the shared iOS code compiles:

```bash
./gradlew :shared:compileKotlinIosSimulatorArm64
```

> iOS has not been run in this repository's development environment because
> Xcode is not installed there. Treat the iOS app as configured but unverified
> until you run it yourself.

### Tests

```bash
# Shared tests on the JVM/Desktop target
./gradlew :shared:desktopTest

# Shared tests on the Android host target
./gradlew :shared:testAndroidHostTest
```

The tests cover the journey maths (distance, duration, transport and
personality effects), journey progress, formatting helpers, profile initials,
handle validation, the sealed-letter content rule, the map camera (route fitting,
focal-point zoom, pan bounds and a Madrid-London fit), route planning through
intermediate places, antimeridian handling, deterministic journey events, the
sender/recipient diary equality rule, and the complete local Fast Demo flow
(Ada sends, Sam stays sealed, then unseals after 90–150 seconds).

### Fresh Supabase project (only for a fork)

Real delivery uses a free Supabase project. This repository is already
connected, so this step is only for a fork or a new deployment. Follow
[docs/SUPABASE_SETUP.md](docs/SUPABASE_SETUP.md); the short version is:

1. Create a project on the **Free** plan (no card, no billing).
2. Turn off **Authentication → Providers → Email → Confirm email**.
3. Run [`supabase/migrations/0001_init.sql`](supabase/migrations/0001_init.sql)
   in the SQL editor.
4. Run [`supabase/migrations/0002_journey_events.sql`](supabase/migrations/0002_journey_events.sql)
   in the SQL editor. It adds the read-only journey diary table and the
   membership-checked sync function; it does not touch existing letters.
5. Copy the **Project URL** and **publishable or anon key** into
   `shared/src/commonMain/kotlin/com/mailventure/app/data/remote/SupabaseConfig.kt`.

With both values blank, the production app falls back to the read-only offline
sample. With both values filled, accounts and letters are real and shared across
devices.

The Fast Demo does not use this production path. Its demo build has its own
on-device Ada/Sam store, so it works even with no network or backend. Only if
`DemoBackend` in
`shared/src/commonMain/kotlin/com/mailventure/app/demo/DemoMode.kt` is filled in
does the demo switch to a separate hosted Supabase project. Its shortened
`create_letter()` lives outside `supabase/migrations`, so a normal database push
can never apply it to production.

The live project has been checked with two real accounts: sign-up, password
sign-in, profile creation, handle search, letter creation, sealed recipient
content before arrival, and the server's refusal to let a recipient rewrite
`journey_end`.

> Never commit the `service_role` key. The app only uses the public `anon` key
> plus the signed-in user's access token.

### Fast demo from source

The demo build needs no backend setup. It runs Ada and Sam over one local
letter store on the device, so the only requirement is the normal JDK/Android
toolchain.

```bash
# Android: separate package id and app name, installs next to production
./gradlew :androidApp:installDemo

# Desktop: separate window titled "Mailventure Demo"
./gradlew :desktopApp:runDemo
```

Open the traveller picker, choose Ada or Sam, and switch with the banner button.
Letters are stored locally and can be reset from the welcome screen.

#### Optional hosted demo backend

If you want two separate devices to exchange a demo letter through Supabase,
create a second **free** project and fill `DemoBackend.URL` and
`DemoBackend.ANON_KEY` in
`shared/src/commonMain/kotlin/com/mailventure/app/demo/DemoMode.kt`. Apply the
normal migrations plus [`supabase/demo/0001_demo.sql`](supabase/demo/0001_demo.sql)
and create the two demo users. The full steps are in
[docs/DEMO_SETUP.md](docs/DEMO_SETUP.md).

That hosted path is optional and uses a separate project only. The default
public demo needs none of it, and normal production builds never select the
demo backend or show the demo account shortcuts.

---

## Roadmap

| Milestone | Status |
|---|---|
| **1. Visual identity and journey** | Done: design system, navigation, composition flow, world map and local journey simulation |
| **2. Real accounts and delivery** | Implemented against the live Supabase project: email/password accounts, unique handles, stored letters and recipient content locked until arrival |
| **3. Sync and inbox/outbox** | Implemented: two devices converge through periodic refresh, and inbox/outbox are separated. Offline queueing remains future work |
| **4. Journey experience and map** | Implemented: Natural Earth atlas, realistic routes, deterministic diary and in-app updates. Smaller-country labels at higher zoom and remote push remain future work |
| **5. Hardening and release** | Next: security review, release build and final documentation |

The backend uses only permanently free tiers (no payment method, no billing).
The iOS target is kept, but remote iOS push and App Store distribution require
Apple's paid developer programme and are therefore out of scope for the
zero-cost build.

---

## Contest

Mailventure is an entry for the **Kotlin Multiplatform Contest 2027** and is
prepared for the **KotlinConf 2027** jury. The contest asks for a Kotlin
Multiplatform project that runs on at least two platforms, a public GitHub
repository with an MIT, Apache 2.0 or BSD 3-clause licence, a comprehensive
README and a 300-word essay.

- **Two verified platforms:** Android and Desktop. iOS is a third configured
  target, pending an Xcode build.
- **Licence:** MIT, see [LICENSE](LICENSE).
- **Essay:** see [ESSAY.md](ESSAY.md).

---

## Zero-cost commitment

Mailventure is developed without paid services, subscriptions, hosting, APIs or
developer accounts. The backend uses the Supabase Free plan: 500 MB Postgres,
50,000 monthly active users and 5 GB egress, with no card on file and no billing
enabled. If a free limit is reached, the affected feature degrades gracefully
rather than generating a charge. A paused free project can be restored from the
Supabase dashboard at no cost.

---

## License

MIT — see [LICENSE](LICENSE).

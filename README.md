# Mailventure

Mailventure is a Kotlin Multiplatform app about letters that travel the world.
You write a letter, choose a route, a transport and a messenger, and then follow
the journey on a hand-drawn world map. A letter is not a chat message: it has a
fixed route and arrives when its journey is complete.

The project is built for the **Kotlin Multiplatform Contest 2026** and is
designed to run on **Android**, **iOS** and **Desktop** from one shared Compose
Multiplatform codebase.

## Demo

A 90-second walkthrough of the complete journey: compose a letter, send it
across the living atlas, follow the messenger, and open the letter after it
arrives.

https://github.com/user-attachments/assets/e2c42f51-e0f5-44f4-a163-0cb14e533555

*The same recording is kept in this repository as [`demo.mp4`](demo.mp4)
(1080p, 7.4 MB).*

---

## Status

| Platform | Status | Notes |
|---|---|---|
| **Android** |  Built and run | `:androidApp:assembleDebug` succeeds; verified on an emulator |
| **Desktop (JVM)** |  Built and run | `:desktopApp:run` launches the app window |
| **iOS** |  Target present, not yet run | The shared iOS framework compiles (`:shared:compileKotlinIosSimulatorArm64`), but this machine has no Xcode, so the iOS app has not been built or launched here |
| **Backend** |  Live, verified with two accounts | Free Supabase project connected; auth, profiles, handle search, letter creation, sealed content and RLS were exercised from this machine. A two-device UI run is still pending |

Honesty matters more than a badge: iOS is a real, configured target in the
project, but it is **not claimed as verified** until it has actually been built
and run in Xcode on a Mac. Likewise, the delivery layer is implemented and
compiles on every target, and it has been exercised against a live free Supabase
project using the same REST and RPC calls the app makes. A full two-device UI
run is still pending.

### Current milestone

Milestone 1 (visual identity, navigation, composition flow, world map and the
full journey experience) is complete.

Milestone 2 is implemented and connected to a live free Supabase project: email
and password accounts, public handles, letters stored in Postgres,
server-computed journey timestamps, and letter contents that the recipient can
only read after arrival. The connection uses only the public project URL and
publishable key; row-level security enforces every access rule. If those values
are blank, the app falls back to a clearly labelled offline demo mode. See
[docs/SUPABASE_SETUP.md](docs/SUPABASE_SETUP.md) for a fresh setup.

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
- **Natural Earth atlas map** — 177 real country shapes (Natural Earth 1:110m,
  public domain) with borders, coastlines, country labels at zoom, 1,212 route
  places, route-focused opening, visible `+` / `−` / Reset controls, constrained
  panning, wheel and drag zoom on Desktop, pinch-to-zoom on Android.
- **Isolated fast demo** — an optional demo build against a second free Supabase
  project shortens server-calculated journeys to 90-150 seconds for the contest
  presentation. Production users, letters, RLS and journey durations are
  untouched. See [docs/DEMO_SETUP.md](docs/DEMO_SETUP.md).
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
├── gradle/libs.versions.toml
├── LICENSE              MIT
└── README.md
```

---

## Build and run

### Requirements

- JDK 17 or newer (the Gradle daemon is configured for a compatible JDK)
- Android SDK for the Android app (set `ANDROID_HOME` or `local.properties`)
- Xcode on macOS only if you want to build the iOS app

### Android

```bash
./gradlew :androidApp:assembleDebug
```

The APK is written to
`androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

To install it on a running emulator or device:

```bash
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

### Desktop

```bash
./gradlew :desktopApp:run
```

To build a native package for the current operating system:

```bash
./gradlew :desktopApp:packageDistributionForCurrentOS
```

### Fast demo (optional, for the contest presentation)

The demo is a separate installable app and a separate Desktop entry point. It
uses a second **free** Supabase project, real accounts, real persistence and the
same recipient locking, but journeys arrive in 90-150 seconds. Setup is a
five-minute, no-billing dashboard step; full instructions are in
[docs/DEMO_SETUP.md](docs/DEMO_SETUP.md).

```bash
# Android: separate package id and app name, installs next to production
./gradlew :androidApp:installDemoDebug

# Desktop: separate window titled “Mailventure Demo”
./gradlew :desktopApp:runDemo
```

The demo sign-in screen offers one-tap buttons for the two real demo accounts
(Ada, the sender, and Sam, the recipient) and keeps the normal email/password
form available. Normal builds never show these shortcuts and never select the
demo backend.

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

### Backend (free Supabase)

Real delivery uses a free Supabase project. This repository is already
connected: `SupabaseConfig.kt` contains the public project URL and publishable
key, both safe to ship because row-level security protects every table. To set
up a fresh project or fork, follow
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

With both values blank, the app runs in the offline demo mode shown by the
banner at the top of the screen. With both values filled, accounts and letters
are real and shared across devices.

The optional fast demo is deliberately ignored by this production path. Its
separate Free-plan project and public key live in
`shared/src/commonMain/kotlin/com/mailventure/app/demo/DemoMode.kt`, and only
the `demo` Android build type or the `:desktopApp:runDemo` task selects them.
Its shortened `create_letter()` lives outside `supabase/migrations`, so a normal
database push can never apply it to production.

The live project has been checked with two real accounts: sign-up, password
sign-in, profile creation, handle search, letter creation, sealed recipient
content before arrival, and the server's refusal to let a recipient rewrite
`journey_end`.

> Never commit the `service_role` key. The app only uses the public `anon` key
> plus the signed-in user's access token.

---

## Tests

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
intermediate places, antimeridian handling, deterministic journey events, and the
sender/recipient diary equality rule.

---

## Roadmap

The app is being built in small, verifiable milestones:

1. **Milestone 1 — Visual identity and journey (done).** Design system,
   navigation, composition flow, world map, local journey simulation.
2. **Milestone 2 — Real accounts and delivery (implemented and connected).**
   Email and password accounts, profiles with unique handles, letters stored on
   a free backend, and the recipient's content locked until the journey ends.
3. **Milestone 3 — Sync and inbox/outbox (implemented).** Two devices see the
   same journey through periodic refresh; inbox and outbox are separated.
   Offline queueing is still future work.
4. **Milestone 4 — Journey experience upgrade (implemented).** Natural Earth
   country geometry, realistic transport routes through real places, a
   server-stored deterministic diary, in-app journey updates for both
   participants, and graceful fallback when the events migration has not been
   applied yet. Remote push notifications remain future work where the platform
   is free; iOS remote push needs the paid Apple developer programme.
5. **Milestone 5 — Hardening and release.** Security review, documentation and
   a release build.
6. **Map geography (done).** Real country shapes, borders, coastlines and
   zoom-aware country labels, while keeping the zoom, pan and reset controls.
   Smaller countries and more place labels can still be added at higher zoom.

The backend uses only permanently free tiers (no payment method, no billing). The iOS target is kept, but remote iOS push and App Store
distribution require Apple's paid developer programme and are therefore out of
scope for the zero-cost build.

---

## Contest

Mailventure is an entry for the **Kotlin Multiplatform Contest 2026**
(September 16 – December 7, 2026). The contest asks for a Kotlin Multiplatform
project that runs on at least two platforms, a public GitHub repository with an
MIT, Apache 2.0 or BSD 3-clause licence, a comprehensive README and a
300-word essay.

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

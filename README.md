# Mailventure

Mailventure is a Kotlin Multiplatform app about letters that travel the world.
You write a letter, choose a route, a transport and a messenger, and then follow
the journey on a hand-drawn world map. A letter is not a chat message: it has a
fixed route and arrives when its journey is complete.

The project is built for the **Kotlin Multiplatform Contest 2026** and is
designed to run on **Android**, **iOS** and **Desktop** from one shared Compose
Multiplatform codebase.

---

## Status

| Platform | Status | Notes |
|---|---|---|
| **Android** | ✅ Built and run | `:androidApp:assembleDebug` succeeds; verified on an emulator |
| **Desktop (JVM)** | ✅ Built and run | `:desktopApp:run` launches the app window |
| **iOS** | ⚠️ Target present, not yet run | The shared iOS framework compiles (`:shared:compileKotlinIosSimulatorArm64`), but this machine has no Xcode, so the iOS app has not been built or launched here |

Honesty matters more than a badge: iOS is a real, configured target in the
project, but it is **not claimed as verified** until it has actually been built
and run in Xcode on a Mac.

### Current milestone

Milestone 1 is complete: visual identity, navigation, the letter-composition
flow, the world map and the full journey experience. Data is currently held in
memory and seeded with sample journeys, so the experience can be explored
offline.

The next milestone adds real accounts and real delivery between two users on
separate devices, with the letter content locked on the server until arrival.
See [Roadmap](#roadmap).

---

## Features

- **Compose letter flow** — recipient, message, origin and destination cities,
  transport (walking, bicycle, train, boat, airplane), messenger personality and
  adventure level.
- **Real-time journey** — progress, remaining time and messenger position are
  derived from wall-clock timestamps, so a journey keeps moving while the app is
  closed.
- **Hand-drawn world map** — 38 cities, stylised coastlines, a moving route and
  gesture zoom on the journey screen.
- **Inbox-style letter list** — travelling and delivered letters, with progress
  and arrival estimates.
- **Profile** — travel statistics, preferences and an about dialog.
- **Shared UI** — the same Compose Multiplatform screens run on Android, iOS and
  Desktop.

---

## Tech stack

- Kotlin 2.4.21
- Compose Multiplatform 1.13.0 (Material 3)
- Gradle 9.9.3, Android Gradle Plugin 9.3.1
- Android: compileSdk 37.1, minSdk 26, targetSdk 37
- JVM target 11 for the shared Android code, 17 for the Desktop app
- `kotlinx-coroutines`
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
│       ├── commonMain/  UI, models, journey maths, formatting
│       ├── androidMain/ Android actuals (time, platform, back handling)
│       ├── iosMain/     iOS actuals
│       ├── desktopMain/ Desktop actuals
│       ├── commonTest/  Shared unit tests
│       ├── androidHostTest/
│       └── iosTest/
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

---

## Tests

```bash
# Shared tests on the JVM/Desktop target
./gradlew :shared:desktopTest

# Shared tests on the Android host target
./gradlew :shared:testAndroidHostTest
```

The tests cover the journey maths (distance, duration, transport and
personality effects), journey progress, and formatting helpers.

---

## Roadmap

The app is being built in small, verifiable milestones:

1. **Milestone 1 — Visual identity and journey (done).** Design system,
   navigation, composition flow, world map, local journey simulation.
2. **Milestone 2 — Real accounts and delivery.** Email and password accounts,
   profiles with unique handles, letters stored on a free backend, and the
   recipient's content locked until the journey ends.
3. **Milestone 3 — Sync and inbox/outbox.** Two devices see the same journey;
   offline queueing; inbox and outbox separation.
4. **Milestone 4 — Notifications.** Journey events and arrivals, where the
   platform allows them for free.
5. **Milestone 5 — Hardening and release.** Map polish, security review,
   documentation and a release build.

The backend plan uses only permanently free tiers (no payment method, no
billing). The iOS target is kept, but remote iOS push and App Store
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
developer accounts. If a free service reaches a limit, the affected feature must
degrade gracefully rather than generate a charge. No billing is enabled.

---

## License

MIT — see [LICENSE](LICENSE).

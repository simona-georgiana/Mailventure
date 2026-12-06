# Mailventure — Development Plan

> Living roadmap. Last reviewed: **2026-12-06**.
> For the current session state, blockers and the exact next task, read
> [`PROGRESS.md`](PROGRESS.md). This file describes the product, the intended
> behaviour of each feature, and the priority-ordered remaining work.

---

## 1. What Mailventure is

Mailventure is a **Kotlin Multiplatform** app about letters that physically
travel the world. You write a letter, choose a recipient, an origin, a
destination, a transport and a messenger personality, and then you follow the
journey on a vintage atlas map. A letter is deliberately **not** a chat message:
it has a fixed route, takes real time to arrive, and its words stay sealed until
the journey ends.

The project targets **Android**, **iOS** and **Desktop** from one shared Compose
Multiplatform codebase. Android and Desktop are the verified targets; iOS is a
configured but unverified target because Xcode is unavailable in the development
environment.

The app is an entry for the **Kotlin Multiplatform Contest 2026**. It must remain
**permanently €0**: free Supabase plan only, no billing, no trials, no cards, no
paid APIs or developer accounts.

### Core loop

1. Sign in (or use the offline sample mode).
2. Choose a recipient by public handle.
3. Write a letter, pick origin/destination, transport, messenger personality and
   adventure level.
4. The server computes the journey start and end.
5. Both sides watch the messenger move along a realistic route on the atlas.
6. Journey moments (stops, cafés, weather, borders, delays, approach, arrival)
   appear in a shared diary and in an in-app updates feed.
7. The recipient can read the words only after the server-side arrival time.

---

## 2. Product principles

- **The journey is the product.** Time, distance and place matter more than
  instant delivery.
- **One shared truth.** Sender and recipient must see the same journey, map,
  diary and timestamps.
- **Server owns the clock and the seal.** Clients never write `journey_start`,
  `journey_end`, or the recipient's early access to content.
- **Works offline where it can.** Sample mode and a deterministic local diary
  keep the app usable without a backend.
- **Free forever.** Every dependency and service must have a permanently free
  tier.
- **Honest status.** Do not claim iOS or a feature as verified when it has not
  been run.

---

## 3. Main features and intended behaviour

### 3.1 Accounts and sessions
Email + password sign-up/sign-in against Supabase Auth. The session is restored
on the next launch. Email confirmation is disabled so no confirmation email is
needed. The client keeps only the user's access token and the public anon/
publishable key.

**Status:** Done and exercised against the live project.

### 3.2 Travelling identity (profiles and handles)
Every user chooses a unique public `handle` and a display name. Email addresses
are never exposed to other travellers. Profiles are created on first sign-in
after sign-up.

**Status:** Done.

### 3.3 Recipient discovery
While composing, the sender searches registered travellers by handle. A letter
can only be created for an existing profile; the server rejects an unknown
handle and self-sends.

**Status:** Done.

### 3.4 Compose flow
Recipient, message (max 300 characters), origin city, destination city,
transport (walking, bicycle, car, train, boat, airplane), messenger personality
(Regular, Rusher, Daydreamer, Chatterbox) and adventure level (Calm, Curious,
Wild). The draft deliberately contains no journey timestamps.

**Status:** Done.

### 3.5 Server-authoritative journeys
`create_letter()` validates the input, resolves city coordinates, computes a
Haversine distance, applies transport speed + handling time + personality and
adventure factors, clamps the duration to 30 minutes – 30 days, and stores
`journey_start` / `journey_end`. The client cannot supply or modify these.

**Status:** Done and protected by RLS / `security definer`.

### 3.6 Sealed until arrival
Letter words live in a separate `letter_contents` table. The sender can always
read them; the recipient can read them only when `now() >= journey_end`. This is
enforced by Postgres RLS, not by the UI.

**Status:** Done and exercised.

### 3.7 Live journey and map controls
Progress, remaining time and messenger position are derived from wall-clock
timestamps, so a journey keeps moving while the app is closed. The map keeps its
visible `+`, `−` and `Reset` controls, constrained panning, wheel/drag zoom on
Desktop and pinch-to-zoom on Android.

**Status:** Done. Route-fit opening and the controls were visually verified on
Android; Desktop shares the same composable.

### 3.8 Natural Earth atlas geography
177 real country outlines from public-domain Natural Earth 1:110m data, with
fills, borders, coastlines, seam handling for the antimeridian, and country
labels that appear as the user zooms in. The data is bundled as
`shared/src/commonMain/composeResources/files/world_atlas.json` (≈88 KiB) and
generated by `tools/build_world_atlas.py`.

**Status:** Done and tested (`WorldAtlasTest`).

### 3.9 Realistic routes
Each journey is a great-circle polyline through real intermediate places chosen
for the transport: towns/cities for trains, cars, bicycles and walking; coastal
places for boats; a near-direct path for planes. 1,251 real places are bundled
(`JourneyPlaces.kt`, generated by `tools/build_journey_places.py`). Longitudes
are unwrapped at the antimeridian. The messenger follows the polyline, not a
straight screen line, and waypoint names appear at close zoom.

**Status:** Done and tested (`JourneyRouteTest`); verified visually for
Madrid → Bilbao → Nantes → Caen → London.

### 3.10 Journey events and diary
A deterministic generator turns the route + letter settings into moments:
departure, city stops, cafés, meetings, weather, border crossings, delays,
approach and arrival. Narratives are written in the messenger's voice and depend
on personality, adventure level, transport and location. The diary is
chronological with place, date and time.

**Current behaviour:** the sender's client generates the list and persists it
through `sync_journey_events()`; both participants read the same rows. If the
events table/function is not deployed, both sides fall back to the same
deterministic local list, so letters and diaries still render.

**Status:** Implemented and unit-tested. **Production persistence is not active
yet** because migration `0002_journey_events.sql` has not been applied
(confirmed: PostgREST returns `PGRST205` for `journey_events`).

### 3.11 Notifications
An in-app **Journey updates** feed lists every happened moment across the user's
letters, newest first, with event type, place, route and timestamp. Home shows a
bell with an unread badge based on a persisted last-seen timestamp. There is no
FCM/push infrastructure.

**Status:** Done and visually verified on Android. Push notifications remain
future work.

### 3.12 Inbox and outbox
Received and sent letters are separated, each showing travelling/delivered
state. A periodic refresh keeps two devices in sync.

**Status:** Done. Offline write queueing is not implemented.

### 3.13 Profile
Travel statistics, preferences, account details and sign-out.

**Status:** Done.

### 3.14 Offline sample mode
With blank backend credentials the app runs a clearly labelled offline sample
mode with seeded letters. This exists for development and forks.

**Status:** Done.

### 3.15 Isolated fast contest demo
A separate Android `demo` build type (own app id/name) and a Desktop
`runDemo` entry point select a **separate free Supabase project** with a
demo-only `create_letter()` that compresses journeys to 90–150 seconds. Demo
accounts get one-tap sign-in. Production users, letters, RLS and durations are
untouched.

**Status:** Scaffolding and SQL are implemented and compile, but the demo
backend URL/key are **blank** and no second project exists yet. Deliberately
paused until production is finished.

---

## 4. Implementation status at a glance

| Area | Status |
|---|---|
| Android app | ✅ Built and run, visually verified |
| Desktop app | ✅ Compiles; current journey UI not visually re-verified |
| iOS app | ⚠️ Shared code compiles; never built/run (no Xcode) |
| Auth, profiles, handles | ✅ Live-verified |
| Compose + server timings | ✅ Live-verified |
| Sealed recipient content | ✅ Live-verified |
| Atlas geography | ✅ Done + tested |
| Realistic routes | ✅ Done + tested + Android-verified |
| Diary / events (client) | ✅ Done + tested |
| Diary / events (server) | ⚠️ Migration written, **not applied** |
| In-app updates + badge | ✅ Done + Android-verified |
| Remote push notifications | ❌ Not implemented |
| Offline write queue | ❌ Not implemented |
| Fast demo project | ⏸️ Scaffolded, paused |
| Production two-device E2E | ⏳ Pending |

---

## 5. Priority-ordered remaining work

### P0 — Required to call production finished (contest deadline 2026-12-07)

- [ ] Apply `supabase/migrations/0002_journey_events.sql` in the production SQL
      editor (the table is confirmed missing).
- [ ] Verify `journey_events` rows are written once and that sender and recipient
      see identical diaries.
- [ ] Verify `sync_journey_events` rejects non-members and ignores client
      timestamps.
- [ ] Visually verify the Desktop map, route, diary and notifications feed against
      the same production letter.
- [ ] Confirm a Desktop recipient sees the letter as sealed before arrival.
- [ ] Re-run `:shared:desktopTest`, `:androidApp:assembleDebug`,
      `:shared:compileKotlinIosSimulatorArm64`.
- [ ] Commit and push the complete journey upgrade (currently uncommitted).
- [ ] Update README status/roadmap to match verified reality.

### P1 — Hardening and release quality

- [ ] Add tests for the notification unread/last-seen rule and the
      repository's event merge/fallback path.
- [ ] Harden edge cases: empty routes, missing events table, payload length
      limits, malformed server rows, duplicate/out-of-order events.
- [ ] Verify `journey_events` grants/RLS on a fresh project.
- [ ] Add a production Android release build configuration and document signing
      (without committing keys).
- [ ] Reduce compiler deprecation warnings (time formatting, text field visuals,
      bottom sheet state).
- [ ] Add empty/error states and accessibility content descriptions where
      missing.
- [ ] Document the events schema and sync contract in
      `docs/SUPABASE_SETUP.md`.

### P2 — Future improvements

- [ ] Create the separate free demo Supabase project, fill `DemoBackend`, and run
      the demo end to end on Android and Desktop.
- [ ] Optional free Android push notifications (FCM) for arrivals/delays.
- [ ] Build and run the iOS app in Xcode; verify shared UI and session storage.
- [ ] Offline queueing for composed letters.
- [ ] More place labels and small-country geometry at higher zoom.
- [ ] Localization and additional atlas polish.
- [ ] Export a letter/diary as a keepsake image or PDF (client-side, free).

---

## 6. Technical requirements and architectural decisions

### Stack
- Kotlin 2.4.21, Compose Multiplatform 1.13.0 (Material 3), Gradle 9.9.3,
  Android Gradle Plugin 9.3.1.
- Android: compileSdk 37.1, minSdk 26, targetSdk 37, JVM 11.
- Desktop: JVM 17. iOS: configured SwiftUI host + shared framework.
- `kotlinx-coroutines`, `kotlinx-datetime`, `kotlinx-serialization-json`.
- Ktor 3.6.2 (OkHttp / Darwin / CIO).
- `kotlin-test` for shared tests.

### Modules
```
androidApp/   Android entry point
desktopApp/   Desktop entry point (+ demo source set / runDemo)
iosApp/       SwiftUI host (unverified)
shared/       All shared UI, models, domain, data, platform actuals
supabase/     migrations/ (production) and demo/ (never production)
docs/         Setup and demo guides
tools/        Reproducible atlas and places generators
```

### Backend and security
- Supabase **Free** plan, Postgres + Auth + Row Level Security.
- The client ships only the public project URL and publishable/anon key.
- `service_role` must never appear in the repo or app.
- `create_letter()` and `sync_journey_events()` are `security definer` with
  `search_path = public`, validate `auth.uid()`, and are granted only to
  `authenticated`.
- No direct INSERT/UPDATE/DELETE policies on `journey_events`; the function is
  the only writer.
- Event times are recomputed on the server from `journey_start`/`journey_end`
  and the client-supplied progress; client timestamps are ignored.
- Unique `(letter_id, event_key)` and `(letter_id, sequence)` prevent duplicates.

### Determinism and sync
- Events are derived deterministically from the letter id + route + settings.
- Both participants can generate the same list; only the sender persists it, and
  the recipient reads the server copy (falling back locally until it exists).
- Event sync retries pause for 2 minutes after a failure to avoid request storms.

### Map data
- Natural Earth 1:110m countries and 1:50m populated places are **public
  domain**.
- Generated files are checked in so the shared domain has no resource-loading
  dependency at runtime beyond `composeResources`.
- Regenerate places after changing `RoutePlace`:
  `python3 tools/build_journey_places.py <ne_places_50m.geojson> <ne_countries.geojson>`.

### Constraints
- Production journey durations must not change for the contest video.
- Do not modify or delete existing production letters, test accounts or data.
- Do not weaken RLS or the sealed-content rule.
- Keep Android and Desktop working; keep shared iOS code compiling.
- All UI, code, docs, tests and commit messages in English.
- MIT licence.

---

## 7. Verification and quality gates

Run before every commit that touches shared or app code:

```bash
./gradlew :shared:desktopTest
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosSimulatorArm64
./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin
```

Optional:
```bash
./gradlew :shared:testAndroidHostTest
```

Current desktop test suite: **46 tests across 9 classes, all passing** (see
`PROGRESS.md`).

Rules:
- Never commit on a red build.
- Never commit secrets, service-role keys, passwords or tokens.
- Inspect `git fetch`/remote state before pushing; never overwrite teammate work.
- Commit and push after each completed, verified feature, together with updated
  `PLAN.md` and `PROGRESS.md`.

---

## 8. Documentation maintenance

After every completed task:
1. Update the relevant status in this file.
2. Update `PROGRESS.md` with what changed, issues and the next task.
3. Review the diff.
4. Commit with a descriptive message.
5. Push to `origin/main`.

Keep this plan honest: mark a feature "Done" only when it is implemented,
tested where practical, and (for UI) visually verified.

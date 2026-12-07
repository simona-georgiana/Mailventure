# Mailventure — Progress Log

> **Snapshot:** 2026-12-07 (self-contained Fast Demo shipped; judge path complete)
> **Branch:** `main`
> **Last code/docs commit:** `175fcf5` (Fast Demo implementation at `18c07e2`, rebuilt demo APK at `175fcf5`; 2027 contest naming at `627c626`; Phase 1 checkpoints follow `eef1d5c`, `d6c287e`, `fa98ed9`, `94e6b19`).
> **Remote:** `origin/main` synced after the Fast Demo release.
> **Contest deadline:** 2027 edition — official deadline to be confirmed
> **Demo priority:** the demo is self-contained and verified on Android; do
> **not** run the pending `0002` migration yet.

Read this file first when resuming. It records exactly what is done, what is
dirty in the working tree, what is blocked, and the precise next action.

---

## 0. Working agreement (strict)

- `PROGRESS.md` is updated after **every meaningful development step**, not only
  after a whole feature.
- `PLAN.md` is updated whenever priorities or implementation status change.
- Every checkpoint records: current branch, commit hash, uncommitted files,
  tests run, what remains and the next action.
- Implementation is committed and pushed **together with** the updated docs.
- If work stops mid-feature, this file must still describe the partial state
  accurately. Never leave stale documentation.
- Never discard unfinished work or overwrite another person's changes.

---

## 1. TL;DR

- **The judge path is complete and needs no setup.** The demo APK now contains a
  self-contained Fast Demo: Ada and Sam are roles over one local letter store,
  the recipient sees the route, map and diary immediately but the words stay
  sealed, and the letter arrives in **90–150 seconds**. No Supabase project,
  API key, account or network connection is required.
- **The full Ada → Sam flow was verified on an Android emulator:** send as Ada,
  switch to Sam with the banner button, confirm the sealed letter while
  travelling, watch it unseal on arrival, switch back to Ada, and confirm the
  letter survives an app restart.
- **Production is untouched.** The live Supabase project, authentication,
  repository code, RLS policies, sealed content and the 30-minute–30-day
  production clamp are unchanged. Normal builds never select the demo
  repository.
- **The map and journey experience are complete:** Natural Earth 1:50m atlas,
  readable labels, smooth frame-sampled motion, route legend, rest breaks,
  letter-centric notifications, day-grouped diary and auto-unseal on arrival.
- The production `journey_events` table is still **absent** (`PGRST205`), so the
  diary uses the deterministic local fallback. That is intentional until
  Phase 3.
- The optional **hosted** demo path remains available for developers who want
  two devices on a disposable Supabase project. It is documented but not needed
  for judging.

---

## 2. Current build and test status

Verified on 2026-12-07:

| Command | Result |
|---|---|
| `./gradlew :shared:desktopTest` | ✅ 62 tests, 0 failures |
| `./gradlew :shared:testAndroidHostTest` | ✅ 63 tests, 0 failures |
| `./gradlew :androidApp:assembleDebug` | ✅ |
| `./gradlew :androidApp:assembleDemo` | ✅ (Fast Demo verified end to end on `Medium_Phone_API_37.0`) |
| `./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin` | ✅ |
| `./gradlew :shared:compileKotlinIosSimulatorArm64` | ✅ (shared iOS code; iOS app still not launched) |

Test classes include `JourneyEventTest` (11), `JourneyMathTest` (6),
`JourneyRouteTest` (8), `LetterJourneyTest` (7), `MapCameraTest` (11),
`ProfileAndDeliveryTest` (5), `SharedCommonTest` (1), `SupabaseClientTest` (3),
`WorldAtlasTest` (2), `LabelLayoutTest` (4) and the new `FastDemoFlowTest` (4).

`FastDemoFlowTest` covers the complete local journey: Ada sends, the recipient
view stays sealed while travelling, the duration is inside 90–150 seconds, the
letter unseals after the computed arrival time, the sender and recipient see the
same letter, and reset clears local demo data.

`WorldAtlasTest` covers country parsing, measured label area and the separate
coastline layer (including its antimeridian copy). `LabelLayoutTest` covers
collision rejection, safe-area reservations, viewport clamping and
deterministic side preference.

APKs: `androidApp/build/outputs/apk/debug/androidApp-debug.apk` and
`androidApp/build/outputs/apk/demo/androidApp-demo.apk`. The published demo APK
is `apks/Mailventure-demo.apk` (SHA-256 `6b34edfb…e61fd8`).

---

## 3. Phase 1 status (the current focus)

Legend: 🟢 done · 🟡 works but needs polish · 🔴 not implemented · ⏳ pending

### P1-M — World map (complete)
- 🟢 **P1-M1 Smooth messenger movement** — a `withFrameNanos` loop samples
  `currentTimeMillis()` each frame and writes a `MutableFloatState` read inside
  the Canvas draw scope. The marker follows `route.positionAt(progress)` along
  the real polyline through waypoints; the server-authored journey window is
  unchanged. The loop sleeps until departure and stops at arrival.
- 🟢 **P1-M2 Route clarity** — travelled = 3.4 dp terracotta, remaining = 2.4 dp
  dashed gold, both over parchment halos and endpoint markers, plus a compact
  vintage parchment legend (`Travelled` / `To come`) at bottom-left whose box is
  reserved in `LabelPlacer`.
- 🟢 **P1-M3 Country detail** — 202 Natural Earth 1:50m countries (27,269
  points) plus a separate 1:50m coastline layer (1,429 lines / 17,556 points),
  bundled as a 655 KiB atlas. Five parchment land tints, dark outlines and
  darker, thicker coastlines make neighbouring countries distinct.
- 🟢 **P1-M4 Labels** — deterministic `LabelPlacer` with collision detection,
  viewport clamping and reserved marker/route/control/legend areas. Country
  names use rank + area + per-zoom caps; waypoints use rank tiers;
  origin/destination labels are placed first and drawn above the route on
  plates; an in-transit current-position label sits on a warm terracotta plate
  near the messenger.
- 🟢 **P1-M5 Navigation** — `+`/`−`/`Route` focus/`Reset`, zoom indicator pill,
  double-tap zoom (with route-fit toggle at max zoom), pinch, wheel, drag, pan
  clamp, zoom 1–6, and smooth 220 ms camera transitions for button and
  double-tap controls.
- 🟢 **P1-M6 Vintage aesthetic** — palette, graticule, compass, paper cards.
- 🟢 **P1-M7 Rendering performance** — country and coastline paths are projected
  once per viewport and cached. The camera is a draw-time transform with
  zoom-compensated strokes, so animation frames reuse the geometry. The pulse
  only animates while a letter is moving; a delivered/idle map rendered 0
  frames over 5 s on the emulator.
- 🟢 **P1-M8 Home featured map** — `WorldMap` now frames the route
  automatically on Home too (with gentle geographic context padding and max
  initial zoom 3.8×).

Relevant files: `ui/map/WorldMap.kt`, `ui/map/MapCamera.kt`,
`ui/map/WorldAtlas.kt`, `ui/map/LabelLayout.kt`,
`composeResources/files/world_atlas.json`, `ui/map/JourneyScreen.kt`,
`domain/JourneyRoute.kt`, `ui/home/HomeScreen.kt`.

### P1-E — Journey events (complete)
- 🟢 **P1-E1/P1-E7 Rest breaks and coverage** — added `JourneyEventType.REST`
  with Sea accent colour and "Rest break" label. Medium/long journeys (≥150 km)
  always include a rest break; long journeys (≥2500 km) include two.
- 🟢 **P1-E2/P1-E3/P1-E4/P1-E6** — departure, city stops, border crossings,
  approach and arrival are implemented.
- 🟢 **P1-E5 Weather/delays** — transport/personality/adventure-aware with
  guaranteed weather on long non-calm journeys (≥1200 km).
- 🟢 **P1-E8 Narratives** — place-aware weather narratives (referencing the
  nearest stop/region as well as the country) and transport/personality-voiced
  rest breaks.
- 🟢 **P1-E9 Timing invariants** — unique keys, timestamps inside `[start, end]`,
  chronological order; verified in `JourneyEventTest`.
- 🟢 **P1-E10 Server contract** — `0002_journey_events.sql` updated to accept
  `'REST'` in both the table constraint and `sync_journey_events()` (file only;
  not applied to production).

Relevant files: `model/JourneyEvent.kt`, `domain/JourneyEventGenerator.kt` (497),
`design/JourneyEventStyle.kt`, `data/remote/Dto.kt`,
`supabase/migrations/0002_journey_events.sql`, `JourneyEventTest.kt`.

### P1-N — Notifications (complete)
- 🟢 **P1-N1 Wording** — `formatUpdateHeadline()` produces letter-centric
  headlines (“Your letter stopped in Paris”, “Ada's letter arrived in London”)
  for all 10 event types, adapted for outbox and inbox.
- 🟢 **P1-N2 Consistency** — feed and diary share the same events.
- 🟢 **P1-N3 Badge** — `countUnreadUpdates()` uses a 24h window on fresh
  install (`lastSeen == 0`) so historical events don't flood the badge, clears
  on open, and is covered by unit tests in `JourneyEventTest`.
- 🟢 **P1-N4 Feed polish** — day grouping (`Today` / `Yesterday` / date),
  relative + wall-clock timestamps, and a vintage “You're all caught up on the
  road.” footer.

Relevant files: `ui/notifications/NotificationsScreen.kt`,
`domain/JourneyUpdates.kt`, `model/JourneyUpdate.kt`,
`data/NotificationStore.kt` + platform actuals, `ui/MailventureApp.kt`,
`ui/home/HomeScreen.kt`.

### P1-D — Diary (complete)
- 🟢 **P1-D1 Visual appeal** — redesigned as a vintage travel journal with
  circular event-specific `MvIcon` badges (`journeyEventIcon`), tinted borders,
  vertical timeline stems, and right-aligned timestamps.
- 🟢 **P1-D2 Event/location connection** — title, place, country, date, time,
  narrative.
- 🟢 **P1-D3 Ordering** — `sortedDiaryEvents()` sorts by `eventAtEpochMillis`
  then `sequence`, verified by unit test in `JourneyEventTest`.
- 🟢 **P1-D4 States** — styled blank-page card, entry-count pill, `Up next`
  teaser card, and `Final page of this journey.` completion footer.
- 🟢 **P1-D5 Day grouping** — grouped by local calendar day with
  `Day N · Today/Yesterday/Date` pill headers and hairline dividers.

Relevant files: `ui/map/JourneyScreen.kt`, `design/JourneyEventStyle.kt`,
`domain/JourneyUpdates.kt`.

### P1-U — Whole UX (complete)
- 🟢 **P1-U1 Compose** — live Route preview card in Step 2 (distance, planned
  intermediate stops, estimated duration) and Distance row in Step 3 Review.
- 🟢 **P1-U2 Recipient** — inbox, sealed state, automatic `onRefresh()`
  unsealing when a letter arrives while the screen is open, plus manual button.
- 🟢 **P1-U3 Follow** — route-focused Home & Journey maps, legend, controls,
  progress, ETA, diary, messenger card.
- 🟢 **P1-U4 Updates** — bell, first-run-safe unread badge, day-grouped
  letter-centric feed with relative times, open journey.
- 🟢 **P1-U5 Arrival** — automatic unseal trigger and celebrated
  `Arrived · Seal broken` gold-bordered letter card.
- 🟢 **P1-U6 Edge cases** — intentional empty, offline demo, error, and
  missing-letter states.

Relevant files: `ui/compose/ComposeLetterScreen.kt`,
`ui/map/JourneyScreen.kt`, `ui/letters/MyLettersScreen.kt`,
`ui/MailventureApp.kt`, `ui/MailventureRoot.kt`.

### P1-V — Verification
- 🟢 **P1-V1 Android** — visually verified on `Medium_Phone_API_37.0`
  (production debug Sign-in, offline demo Home featured map, Journey map with
  `Travelled` / `To come` legend + `6.0×` zoom indicator + `+`/`−`/`Route`/`Reset`
  controls, redesigned day-grouped Diary, and letter-centric Notifications).
- 🟡 **P1-V2 Desktop** — `:desktopApp:compileKotlin` and
  `:desktopApp:compileDemoKotlin` pass; optional quick visual spot-check of the
  new UI changes before recording the demo.
- ✅ **P1-V3 iOS shared compile** — last verified on macOS; skipped on Windows
  host (no iOS-specific files modified).

---

## 4. Checkpoints and working tree

### Map readability upgrade (`fe8eb8e`)

The map was rebuilt around a detailed public-domain atlas and deterministic
labels:

- `tools/build_world_atlas.py` now downloads Natural Earth **1:50m** Admin 0
  countries and **1:50m** coastlines, simplifies them, unwraps the
  antimeridian and writes countries plus a separate `coastlines` array. Local
  country/coastline GeoJSON paths can also be supplied.
- `composeResources/files/world_atlas.json` — 202 countries / 27,269 points and
  1,429 coastlines / 17,556 points, 655 KiB.
- `ui/map/WorldAtlas.kt` — `AtlasLine`, `WorldAtlasData(countries, coastlines)`,
  coastline parsing, measured country area and a cached `load()`.
- `design/Theme.kt` — five parchment `AtlasLands` tints plus `AtlasBorder` and
  `AtlasCoast`.
- `ui/map/LabelLayout.kt` — `LabelPlacer`, a deterministic collision-aware
  engine with reserved boxes, gap-aware side preference and bounded clamping.
- `ui/map/WorldMap.kt` — grouped country fills, one outline path per
  antimeridian copy, a separate coastline layer with its own halo, stronger
  zoom-compensated strokes, parchment route halos, zoom-dependent country and
  waypoint label tiers, city labels placed before country labels, clean space
  reserved for markers, the route and the map controls, and an idle pulse gate.
- Tests: `WorldAtlasTest` expanded for coastlines/area; new `LabelLayoutTest`;
  **51 shared tests / 10 classes** pass.
- Android verification (Medium_Phone, 1080x2400): differentiated country
  fills, dark borders and coastlines, `Madrid`/`London` plates, waypoint labels
  at medium zoom, country density at route and full-world zoom, no labels under
  the controls and no clipped edge labels. Idle/delivered map rendered 0 frames
  over 5 s. Desktop visual check of the new atlas is still pending; all Desktop
  and iOS compile gates pass.

### Public README demo video (`f0bbe72`)

- `demo.mp4` stays in the repository unchanged (1920×1080, 90.8 s, 7.4 MB,
  SHA-256 `898ea60f…efe757`).
- GitHub does not render a repository MP4 inline: `<video>` tags are stripped
  from Markdown and `![](demo.mp4)` becomes a broken image. The same file was
  uploaded through GitHub CLI's native media attachment flow, so GitHub hosts
  it and renders a native `<video controls>` player.
- The new `Demo` section sits directly under the introduction, with a one-line
  description, the GitHub-hosted player, and a link to the repository copy.
- Verified publicly: the unauthenticated README contains exactly one `<video>`;
  an anonymous range request to the player source returns `206 video/mp4`; and
  browser playback advanced past 30 s with no console errors. The uploaded
  asset's SHA-256 matches `demo.mp4`.

### Judge-ready README (`62b673b`)

- `README.md` now opens with the existing GitHub-hosted demo player and a
  **How to Try Mailventure** section before the status table.
- Documented the three entry paths: the 90-second video, the offline showcase
  APK, and the full production APK/Desktop app. The live Supabase URL and
  publishable key are already committed, so judges do not create a project or
  configure keys.
- Added a complete Ada → Sam walkthrough against production: create two
  accounts, search by handle, compose, follow the map and diary, then receive
  the letter sealed and unsealed after arrival. Production is honestly stated as
  **30 minutes – 30 days**.
- Documented the optional built-in Ada/Sam fast-demo accounts and the
  90–150-second walkthrough. `DemoBackend` is blank in the public snapshot, so
  those one-tap buttons require the separate demo project; the README says so
  instead of implying the shortcuts already work.
- Split optional developer setup (source builds, tests, fresh Supabase, fast
  demo) from the judge path. Tightened the roadmap and corrected stale atlas
  counts (202 countries / 1,429 coastlines / 1,251 route places).
- Fixed `docs/DEMO_SETUP.md` to use the real `:androidApp:installDemo` task and
  the correct step reference.
- Verification: `:androidApp:assembleDebug` and `:desktopApp:compileKotlin`
  succeed; both prebuilt APKs install on the `Medium_Phone` emulator and the
  production APK opens the live sign-in/create-account screen; the demo APK
  opens the offline showcase. All local README links resolve and GitHub's
  Markdown API renders the new sections. No app code, Supabase configuration or
  database contents changed.

### Competition year corrected to 2027 (`627c626`)

- `README.md` now names the **Kotlin Multiplatform Contest 2027** and the
  **KotlinConf 2027** jury in both the introduction and the Contest section.
- `ESSAY.md` now names the **Kotlin Multiplatform Contest 2027 Essay**.
- Removed the old 2026 contest date range rather than invent 2027 dates. The
  competition deadline line above now points to the 2027 edition without a
  guessed date.
- Historical log dates, commit dates, project milestones, the licence
  copyright year and the `leo2026` test handle were left unchanged.
- Verified publicly: the GitHub README contains both 2027 names and no old-year
  contest or KotlinConf references; the embedded demo player is still present.
  No app code, Supabase configuration or database contents changed.

### Self-contained Fast Demo (`18c07e2`, APK `175fcf5`)

The demo build no longer depends on a second Supabase project, a public key or
any network connection.

**Demo runtime**
- `AppConfig.demo()` selects `LocalDemoLetterRepository` whenever
  `DemoBackend.URL` / `ANON_KEY` are blank; production `AppConfig` is unchanged.
- `DemoSession` holds the active Ada (`demo-ada` / `ada_demo`) or Sam
  (`demo-sam` / `sam_demo`) role. Switching roles is a local state change.
- `DemoStore` persists one shared letter list per platform (`SharedPreferences`,
  `java.util.prefs`, `NSUserDefaults`) under a `-demo` namespace.
- `LocalDemoLetterRepository` mirrors the production repository contract:
  recipient content is `null` until `journey_end`, while route, map, timestamps
  and diary remain visible.
- `DemoJourney` maps route distance into a **90–150 second** window. Production
  `JourneyMath` still clamps to 30 minutes – 30 days.
- `MailventureRoot` refreshes the local journey once per second, so the sealed
  letter unseals automatically without user action.
- `DemoWelcomeScreen` offers **Continue as Ada · sender** / **Continue as Sam ·
  recipient** and **Reset demo letters**. The banner provides a one-tap switch
  between the two travellers.

**Optional hosted path preserved**
- If `DemoBackend` is explicitly configured, the demo uses the separate hosted
  Supabase project exactly as before. `supabase/demo/0001_demo.sql` remains
  outside `migrations/`, so it can never reach production.

**Documentation and APK**
- `README.md` now presents the Fast Demo as the judge path, with the production
  walkthrough kept separate and honestly timed.
- `docs/DEMO_SETUP.md` leads with the zero-setup local demo and keeps the hosted
  project as an optional appendix.
- `apks/Mailventure-demo.apk` was rebuilt from `18c07e2`; the production APK is
  unchanged.

**Verification**
- Desktop and demo Kotlin compile gates pass; `:shared:desktopTest` reports 62
  tests and `:shared:testAndroidHostTest` 63 tests, all green.
- Android emulator run (`Medium_Phone_API_37.0`): Ada sent London → Paris, the
  banner switched to Sam, Sam saw the traveller, map and diary with the words
  sealed, the letter unsealed automatically after roughly 90 seconds, Ada's
  outbox showed the delivered letter, and the letter survived a force-stop and
  relaunch.
- No Supabase configuration, migration or production data was changed.

### P1-M1 checkpoint

P1-M1 is complete. The whole journey-upgrade changeset (map, routes, events,
diary, notifications, demo scaffolding, migrations-as-files and tools) was
committed together with this documentation as the **P1-M1 checkpoint**
(`df6296b`) and pushed to `origin/main`, because the new `WorldMap` depends on
those files and the repository must build at every commit.

The checkpoint contains:

**Map and motion**
- `ui/map/WorldMap.kt` — frame-driven messenger progress, cached atlas paths,
  camera transformed at draw time.
- `ui/map/MapCamera.kt`, `ui/map/WorldAtlas.kt`,
  `composeResources/files/world_atlas.json` — camera math and Natural Earth
  atlas.
- `domain/JourneyRoute.kt`, `data/JourneyPlaces.kt`,
  `tools/build_journey_places.py`, `tools/build_world_atlas.py` — planned
  polylines and generated geography.

**Journey story**
- `domain/JourneyEventGenerator.kt`, `domain/JourneyUpdates.kt`,
  `model/JourneyEvent.kt`, `model/JourneyUpdate.kt`,
  `design/JourneyEventStyle.kt` — deterministic events and update ordering.
- `model/Letter.kt`, `domain/JourneyMath.kt`, `util/Formatting.kt`,
  `data/LetterRepository.kt`, `data/remote/Dto.kt`,
  `data/remote/RemoteLetterRepository.kt` — events in the letter model and
  remote merge/fallback.

**UI and notifications**
- `ui/map/JourneyScreen.kt`, `ui/home/HomeScreen.kt`,
  `ui/notifications/`, `ui/MailventureApp.kt`, `ui/MailventureRoot.kt`,
  `ui/auth/AuthScreens.kt`, `App.kt`, `AppContainer.kt` — diary, feed, badge and
  navigation.
- `data/NotificationStore.kt` plus Android/Desktop/iOS actuals.

**Demo and backend files (never applied to production)**
- `shared/src/commonMain/.../demo/`, `desktopApp/src/demo/`, `AppConfig.kt`,
  `docs/DEMO_SETUP.md`, `supabase/demo/`,
  `supabase/migrations/0002_journey_events.sql`.
- Android manifest/build and session stores updated for the demo build type.

**Tests and docs**
- `JourneyEventTest`, `JourneyRouteTest`, `WorldAtlasTest`,
  `commonTest/.../ui/`, `PLAN.md`, `PROGRESS.md`, `README.md`,
  `docs/SUPABASE_SETUP.md`.

`0002_journey_events.sql` is committed **as a file only** and has **not** been
applied to production.

---

## 5. Known bugs and limitations

1. **No route legend** — travelled and remaining are now clear, but the map does
   not yet explain them (`P1-M2`).
2. **No rest-break event type** (`P1-E1`).
3. **No coverage guarantee** for events on short/repeated-country routes
   (`P1-E7`).
4. **Notifications are not letter-centric** (`P1-N1`).
5. **Badge first-run** can count all historical events (`P1-N3`).
6. **Diary sorts by sequence**, not `eventAt` (`P1-D3`).
7. **No day grouping** in the diary (`P1-D5`).
8. **No auto-unseal** when a letter arrives while open (`P1-U2`).
9. **No pre-send distance/duration preview** (`P1-U1`).
10. **Production `journey_events` missing** — intentional until Phase 3.
11. **`0002` does not allow REST** — must be updated before Phase 3.
12. **Remote push** not implemented (out of scope for now).
13. **iOS unverified** (no Xcode).
14. Compiler deprecation warnings remain (non-blocking).
15. **Smooth-motion screenshots** — the production account used for verification
    has no in-flight letter, and journey durations must not be shortened. Motion
    is covered by the frame-sampling unit test and was visually exercised in the
    Fast Demo; a dedicated high-frame-rate capture is optional.
16. **Hosted demo backend blank** — intentional. The local Fast Demo is the
    default judge path; the hosted path is optional for two-device demos.

Resolved / not bugs:
- The Fast Demo now provides a real 90–150-second sealed-to-unsealed journey on
  one device without a backend or key.
- The judge path no longer depends on the optional hosted demo project.
- Countries, borders, coastlines and labels are now readable at route, medium
  and world zoom; labels are collision-aware and never clipped by the viewport.
- An idle or delivered map no longer redraws every frame (the pulse is gated on
  an actually travelling letter).
- Desktop is **not** untested. Madrid → London map, route, progress and sealed
  letter were verified earlier. Only the newest changes need checking.
- The recipient cannot write events; that is deliberate anti-tampering.
- The messenger no longer jumps between clock ticks (`P1-M1`).

---

## 6. Exact next action

1. **Keep the judge path green.** Re-run the quality gates before any release
   and reinstall `apks/Mailventure-demo.apk` on a clean emulator.
2. **Optional demonstration polish:** record a dry-run of the Fast Demo and
   replace the README video if a new cut is produced. The existing 90-second
   video is still accurate for the production journey.
3. **Optional two-device hosted demo:** only if needed, create the disposable
   Supabase project, fill `DemoBackend.URL` / `ANON_KEY`, apply
   `0001_init.sql` + `0002_journey_events.sql` + `supabase/demo/0001_demo.sql`
   to that project, and rehearse Android + Desktop.
4. **Phase 3:** update `0002_journey_events.sql` for `REST` if needed, apply it
   to **production**, verify the table, RPC and RLS, then finish release
   hardening. Do this only after the demo is frozen.

---

## 7. How to resume

```bash
cd /Users/simonageorgiana/AndroidStudioProjects/Mailventure
git fetch origin
git status --short
git log --oneline -3
```

Quality gates:

```bash
./gradlew :shared:desktopTest \
  :shared:testAndroidHostTest \
  :shared:compileKotlinIosSimulatorArm64 \
  :androidApp:assembleDebug \
  :androidApp:assembleDemo \
  :desktopApp:compileKotlin \
  :desktopApp:compileDemoKotlin
```

Android install/run (emulator; `adb` may live outside `PATH`):

```bash
export ADB="$HOME/Library/Android/sdk/platform-tools/adb"
"$ADB" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
"$ADB" shell am force-stop com.mailventure.app
"$ADB" shell monkey -p com.mailventure.app -c android.intent.category.LAUNCHER 1
```

### Key files
| Concern | File |
|---|---|
| App wiring / navigation | `ui/MailventureApp.kt` |
| Root gate / polling | `ui/MailventureRoot.kt` |
| Map rendering | `ui/map/WorldMap.kt` |
| Camera math | `ui/map/MapCamera.kt` |
| Atlas parsing | `ui/map/WorldAtlas.kt` |
| Route planning | `domain/JourneyRoute.kt` |
| Event generation | `domain/JourneyEventGenerator.kt` |
| Diary UI | `ui/map/JourneyScreen.kt` |
| Notifications UI | `ui/notifications/NotificationsScreen.kt` |
| Notification state | `data/NotificationStore.kt` + platform actuals |
| Updates ordering | `domain/JourneyUpdates.kt` |
| Compose flow | `ui/compose/ComposeLetterScreen.kt` |
| Home | `ui/home/HomeScreen.kt` |
| Event wire types | `model/JourneyEvent.kt`, `data/remote/Dto.kt` |
| Production schema | `supabase/migrations/0001_init.sql` |
| Events schema (pending) | `supabase/migrations/0002_journey_events.sql` |
| Fast Demo repository | `demo/LocalDemoLetterRepository.kt` |
| Demo identity / mode | `demo/DemoMode.kt`, `demo/DemoSession.kt` |
| Demo persistence | `demo/DemoStore.kt` + platform actuals |
| Demo welcome screen | `ui/demo/DemoWelcomeScreen.kt` |
| Demo tests | `commonTest/.../FastDemoFlowTest.kt` |
| Optional hosted demo SQL | `supabase/demo/0001_demo.sql` |

### Regeneration
```bash
python3 tools/build_world_atlas.py
python3 tools/build_journey_places.py <places.geojson> <countries.geojson>
```

---

## 8. Session history

| Date | Work |
|---|---|
| 2026-12-04 | Live Supabase connection, two-user delivery, sealed content verified |
| 2026-12-05 | Demo scaffolding; Natural Earth atlas; realistic routes; events/diary/notifications groundwork; Android visual verification; tests |
| 2026-12-06 (1) | Full inspection; confirmed `journey_events` missing in production; added initial `PLAN.md` and `PROGRESS.md` (commit `123c952`) |
| 2026-12-06 (2) | Re-prioritised around the teacher video: Phase 1 app polish → Phase 2 demo → Phase 3 Supabase; documented concrete map/event/notification/diary/UX gaps |
| 2026-12-06 (3) | **P1-M1 done** (`df6296b`): frame-clock messenger motion along the real polyline; atlas paths cached per viewport with a draw-time camera transform; new route-continuity test (47 tests); all quality gates pass; Android route/zoom/Reset visually verified; journey-upgrade checkpoint committed and pushed |
| 2026-12-06 (4) | **Map readability pass** (`fe8eb8e`): upgraded to Natural Earth 1:50m countries + separate 1:50m coastlines; five parchment land tints, dark borders/coasts; new collision-aware `LabelPlacer` with zoom-dependent country/waypoint tiers, route/marker/control safe areas and city plates; route halos and thicker strokes; idle pulse gated so delivered maps render 0 frames; 51 tests pass; Android verified at route/zoom/world; PLAN/PROGRESS updated |
| 2026-12-06 (5) | **P1-M complete** (`d6c287e`, local): added compact vintage `Travelled` / `To come` route legend with `LabelPlacer` reservation (`P1-M2`), in-transit current-position label on terracotta plate (`P1-M4`), double-tap zoom + `Route` focus button + zoom indicator + smooth 220 ms button/double-tap camera transitions (`P1-M5`), and Home featured map route auto-focus (`P1-M8`); 53 tests pass, Android & Desktop builds green |
| 2026-12-06 (6) | **P1-E complete** (`fa98ed9`, local): added `JourneyEventType.REST`, rest-break and long-haul weather coverage guarantees, place-aware weather narratives, updated `0002_journey_events.sql` (unapplied), and added unit tests; 55 tests pass |
| 2026-12-06 (7) | **P1-N complete** (`94e6b19`, local): letter-centric notification headlines (`formatUpdateHeadline`), first-run 24h unread badge window (`countUnreadUpdates`) + unit tests, day grouping, relative timestamps, and "all caught up" footer; 57 tests pass |
| 2026-12-06 (8) | **P1-D, P1-U, P1-V1 complete** (local): redesigned Journey Diary with `MvIcon` event badges, `Day N` grouping headers, `sortedDiaryEvents()` (`eventAt` then `sequence`) + test, `Up next` teaser and completion footer; added Compose Step 2 route preview (distance, stops, duration) + Step 3 Distance row; added automatic unseal on arrival + celebrated `Arrived · Seal broken` card; 58 tests pass, Android visually verified on `Medium_Phone_API_37.0`, Desktop compiles green |
| 2026-12-07 | **README demo video** (`f0bbe72`): embedded the 90-second 1080p demo with GitHub's native user-attachments player directly under the introduction; kept `demo.mp4` and linked it; verified the public unauthenticated README, anonymous media range requests and real browser playback |
| 2026-12-07 | **Self-contained Fast Demo** (`18c07e2`, APK `175fcf5`): Ada/Sam roles over a local namespaced store, sealed recipient content, 90–150-second distance-based journeys, one-tap banner switching, welcome screen with reset, optional hosted path preserved; README and DEMO_SETUP rewritten; 62 desktop / 63 Android-host tests pass; full flow verified on the emulator including sealed travel, auto-unseal and restart persistence |

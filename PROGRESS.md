# Mailventure — Progress Log

> **Snapshot:** 2026-12-06 (after P1-M1)
> **Branch:** `main`
> **Last code/docs commit before this update:** `b282b86` — *Re-prioritise the
> roadmap around the demo video*. The P1-M1 checkpoint commit is `df6296b`.
> **Remote:** `origin/main` was at `df6296b` after the checkpoint push.
> **Contest deadline:** 2026-12-07, 23:59 CET
> **Demo priority:** finish and polish the app first; do **not** run the pending
> `0002` migration yet.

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

- The app is functionally complete but **not yet polished enough for the video**.
- The biggest visible gaps are:
  1. the route is thin and has no legend;
  2. **rest-break events do not exist**;
  3. notifications use raw event titles instead of “Your letter stopped in …”;
  4. the diary timeline is functional but visually plain;
  5. arrival does not auto-unseal a letter that is already open;
  6. no distance/duration preview before sending.
- **P1-M1 is done and verified.** The messenger now samples wall-clock time on
  every frame and glides along the planned polyline between coarse refreshes.
  Country outlines are cached per viewport and transformed by the camera, so the
  animation no longer re-tessellates the atlas each frame.
- **Android** was visually verified for the latest map/route/diary/notifications
  build, including route zoom, zoom-out and full-world Reset after the cache
  change. **Desktop** was previously verified for the Madrid → London map, route,
  progress and sealed letter; only the **new** changes need re-verification.
- The production `journey_events` table is still **absent** (`PGRST205`), so the
  diary uses the deterministic local fallback. That is intentional for now.
- The journey-upgrade changeset is being committed as a working checkpoint in
  this step (see §4), together with this documentation.

---

## 2. Current build and test status

Verified on 2026-12-06:

| Command | Result |
|---|---|
| `./gradlew :shared:desktopTest` | ✅ 47 tests / 9 classes, 0 failures |
| `./gradlew :androidApp:assembleDebug` | ✅ |
| `./gradlew :shared:compileKotlinIosSimulatorArm64` | ✅ |
| `./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin` | ✅ |

Test classes: `JourneyEventTest` (6), `JourneyMathTest` (6),
`JourneyRouteTest` (8), `LetterJourneyTest` (7), `MapCameraTest` (9),
`ProfileAndDeliveryTest` (5), `SharedCommonTest` (1), `SupabaseClientTest` (3),
`WorldAtlasTest` (2).

The new `JourneyRouteTest.frameSampledProgressMovesTheMessengerSmoothlyAlongTheRoute`
samples the wall clock across a full journey in 600 steps and asserts monotonic
progress and short, continuous steps along the real polyline.

APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

---

## 3. Phase 1 status (the current focus)

Legend: 🟢 done · 🟡 works but needs polish · 🔴 not implemented · ⏳ pending

### P1-M — World map
- 🟢 **P1-M1 Smooth messenger movement** — a `withFrameNanos` loop samples
  `currentTimeMillis()` each frame and writes a `MutableFloatState` read inside
  the Canvas draw scope. The marker follows `route.positionAt(progress)` along
  the real polyline through waypoints; the server-authored journey window is
  unchanged. The loop sleeps until departure and stops at arrival.
- 🟡 **P1-M2 Route clarity** — real polyline exists; travelled = 3 dp terracotta,
  remaining = 2 dp dashed gold. Thin over busy land; no legend.
- 🟡 **P1-M3 Country detail** — 177 Natural Earth 1:110m countries, fills,
  borders, coastlines. Coarse for small countries at high zoom.
- 🟡 **P1-M4 Labels** — origin/destination always labelled; waypoints only at
  zoom ≥ 2.2; collision avoidance implemented. No current-position label.
- 🟡 **P1-M5 Navigation** — `+`/`−`/Reset, pinch, wheel, drag, pan clamp,
  zoom 1–6. No double-tap, no “focus route”, no zoom indicator; camera changes
  instantly.
- 🟢 **P1-M6 Vintage aesthetic** — palette, graticule, compass, paper cards.
- 🟢 **P1-M7 Rendering performance** — country rings are projected once per
  viewport and cached as `AtlasPath` objects. The camera is applied with a
  draw-time transform plus zoom-compensated border strokes, so animation frames
  no longer rebuild 177 country paths. Route splitting per frame only touches
  the short polyline.
- 🟡 **P1-M8 Home featured map** — shows full world, not route-focused.

Relevant files: `ui/map/WorldMap.kt` (840 lines), `ui/map/MapCamera.kt` (136),
`ui/map/WorldAtlas.kt`, `ui/map/JourneyScreen.kt`,
`domain/JourneyRoute.kt`, `ui/home/HomeScreen.kt`.

### P1-E — Journey events
- 🔴 **P1-E1/P1-E7 Rest breaks and coverage** — no REST event type exists.
  Current types: DEPARTURE, CITY_STOP, CAFE, MEETING, WEATHER, BORDER, DELAY,
  APPROACH, ARRIVAL. Short routes can produce very few moments.
- 🟢 **P1-E2/P1-E3/P1-E4/P1-E6** — departure, city stops, border crossings,
  approach and arrival are implemented.
- 🟡 **P1-E5 Weather/delays** — probabilistic; coverage not guaranteed.
- 🟡 **P1-E8 Narratives** — good but some lines generic; weather references the
  country rather than the place.
- 🟢 **P1-E9 Timing invariants** — times interpolated from progress, inside the
  journey.
- 🔴 **P1-E10 Server contract** — `0002_journey_events.sql` does not allow REST.
  It is unapplied, so it can be updated safely before Phase 3.

Relevant files: `model/JourneyEvent.kt`, `domain/JourneyEventGenerator.kt` (497),
`design/JourneyEventStyle.kt`, `data/remote/Dto.kt`,
`supabase/migrations/0002_journey_events.sql`, `JourneyEventTest.kt`.

### P1-N — Notifications
- 🟡 **P1-N1 Wording** — feed shows the raw event title (e.g. “A stop in Paris”)
  and a route meta line. It does not read as a letter update.
- 🟢 **P1-N2 Consistency** — feed and diary share the same events.
- 🟡 **P1-N3 Badge** — persisted last-seen works and clears on open, but a fresh
  install can count all historical events. No unit tests.
- 🟡 **P1-N4 Feed polish** — newest-first, per-letter key, tap opens journey. No
  grouping, relative time or “all caught up” state.

Relevant files: `ui/notifications/NotificationsScreen.kt`,
`domain/JourneyUpdates.kt`, `model/JourneyUpdate.kt`,
`data/NotificationStore.kt` + platform actuals, `ui/MailventureApp.kt`,
`ui/home/HomeScreen.kt`.

### P1-D — Diary
- 🟡 **P1-D1 Visual appeal** — functional timeline with dots/connectors; plain
  next to the rest of the design system.
- 🟢 **P1-D2 Event/location connection** — title, place, country, date, time,
  narrative.
- 🟡 **P1-D3 Ordering** — filters happened events and sorts by `sequence`
  (`sortedBy { it.sequence }`). The generator sequence is chronological, but the
  sort should be `eventAt` then `sequence` to stay correct with server rows.
- 🟡 **P1-D4 States** — blank-page copy, entry count and “Next” teaser exist.
- 🔴 **P1-D5 Day grouping** — not implemented.

Relevant file: `ui/map/JourneyScreen.kt` (`JourneyDiary`, `DiaryEntry`).

### P1-U — Whole UX
- 🟡 **P1-U1 Compose** — 3-step flow works. Missing pre-send distance/duration
  preview and some loading/empty-state polish.
- 🟡 **P1-U2 Recipient** — inbox, sealed state, refresh, content after arrival.
  No auto-unseal if the screen is already open at the arrival moment.
- 🟡 **P1-U3 Follow** — map, progress, ETA, diary, messenger card.
- 🟡 **P1-U4 Updates** — bell, badge, feed, open journey.
- 🟡 **P1-U5 Arrival** — needs to feel automatic and celebratory.
- 🟡 **P1-U6 Edge cases** — offline/no letters/errors partly handled; needs a
  pass.

Relevant files: `ui/compose/ComposeLetterScreen.kt`,
`ui/map/JourneyScreen.kt`, `ui/letters/MyLettersScreen.kt`,
`ui/MailventureApp.kt`, `ui/MailventureRoot.kt`.

### P1-V — Verification
- ⏳ **P1-V1 Android** — re-run after each change and visually check every
  screen.
- ⏳ **P1-V2 Desktop** — **only re-verify the new changes**. Madrid → London map,
  route, progress and sealed letter were already verified earlier.
- ✅ **P1-V3 iOS shared compile** — currently passes.

---

## 4. Working tree and P1-M1 checkpoint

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

1. **Route is thin** and hard to follow over land (`P1-M2`).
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
14. **Demo backend blank** (Phase 2).
15. Compiler deprecation warnings remain (non-blocking).
16. **Smooth-motion screenshots** — the production account used for verification
    has no in-flight letter, and journey durations must not be shortened. Motion
    is therefore covered by the frame-sampling unit test plus code review; the
    cached atlas was visually checked at route zoom, after zoom-out and at full
    world. A fast demo journey will provide the visual motion proof in Phase 2.

Resolved / not bugs:
- Desktop is **not** untested. Madrid → London map, route, progress and sealed
  letter were verified earlier. Only the newest changes need checking.
- The recipient cannot write events; that is deliberate anti-tampering.
- The messenger no longer jumps between clock ticks (`P1-M1`).

---

## 6. Exact next action

**P1-M2 — make the route clearer.**

The marker is now smooth; the next visible gap is that the 3 dp travelled line and
2 dp dashed remaining line can disappear over busy land. Planned work:
- Stronger but still vintage travelled/remaining strokes, a subtle paper-coloured
  underlay or halo for contrast, and clearer endpoint emphasis.
- A small, unobtrusive route legend (travelled / still to come).
- Keep the existing polyline geometry, seam copies, camera fit and controls.
- Add a short note/test only where useful; visual verification on Android.
- Then run the quality gates, update `PLAN.md` / `PROGRESS.md`, commit and push.

Then continue with `P1-M3` labels/detail, `P1-M4` navigation, `P1-M8` home map,
`P1-E1` REST events, `P1-N1` notification wording, `P1-D1/D5` diary redesign,
`P1-U*` UX, and finally `P1-V*` verification.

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
./gradlew :shared:desktopTest
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosSimulatorArm64
./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin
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
| Demo fast journey | `supabase/demo/0001_demo.sql` |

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

# Mailventure — Progress Log

> **Snapshot:** 2026-12-06
> **Branch:** `main`
> **Last code/docs commit before this update:** `123c952` — *Document the
> Mailventure roadmap and current progress*
> **Remote:** `origin/main` was at `123c952` when this snapshot was taken.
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
  1. the messenger **jumps** between clock ticks instead of moving smoothly;
  2. the route is thin and has no legend;
  3. **rest-break events do not exist**;
  4. notifications use raw event titles instead of “Your letter stopped in …”;
  5. the diary timeline is functional but visually plain;
  6. arrival does not auto-unseal a letter that is already open;
  7. no distance/duration preview before sending.
- **Android** was visually verified for the latest map/route/diary/notifications
  build. **Desktop** was previously verified for the Madrid → London map, route,
  progress and sealed letter; only the **new** changes need re-verification.
- The production `journey_events` table is still **absent** (`PGRST205`), so the
  diary uses the deterministic local fallback. That is intentional for now.
- The whole journey-upgrade changeset is **uncommitted** (see §4).
- Only `PLAN.md` and `PROGRESS.md` are being updated and committed in this step.

---

## 2. Current build and test status

Verified on 2026-12-06:

| Command | Result |
|---|---|
| `./gradlew :shared:desktopTest` | ✅ 46 tests / 9 classes, 0 failures |
| `./gradlew :androidApp:assembleDebug` | ✅ |
| `./gradlew :shared:compileKotlinIosSimulatorArm64` | ✅ |
| `./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin` | ✅ |

Test classes: `JourneyEventTest` (6), `JourneyMathTest` (6),
`JourneyRouteTest` (7), `LetterJourneyTest` (7), `MapCameraTest` (9),
`ProfileAndDeliveryTest` (5), `SharedCommonTest` (1), `SupabaseClientTest` (3),
`WorldAtlasTest` (2).

APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

---

## 3. Phase 1 status (the current focus)

Legend: 🟢 done · 🟡 works but needs polish · 🔴 not implemented · ⏳ pending

### P1-M — World map
- 🟡 **P1-M1 Smooth messenger movement** — position is recomputed only when
  `nowEpochMillis` changes (10 s production, 1 s demo), so the marker jumps.
  No frame interpolation or animation. **This is the next task.**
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
- 🔴 **P1-M7 Rendering performance** — country paths are rebuilt every
  recomposition. Smooth animation needs cached paths.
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

## 4. Uncommitted changes (important for hand-off)

The journey-upgrade changeset is in the working tree and **not committed**
(except `PLAN.md` / `PROGRESS.md`, which are being updated now). If the session
ends, this is the state to preserve.

**Modified (tracked):**
- `README.md`, `docs/SUPABASE_SETUP.md`
- `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml`,
  `androidApp/src/main/kotlin/com/mailventure/app/MainActivity.kt`
- `desktopApp/build.gradle.kts`
- `shared/src/androidMain/.../data/auth/SessionStore.android.kt`
- `shared/src/commonMain/.../App.kt`, `AppContainer.kt`,
  `data/LetterRepository.kt`, `data/auth/SessionStore.kt`,
  `data/remote/Dto.kt`, `data/remote/RemoteLetterRepository.kt`,
  `domain/JourneyMath.kt`, `model/Letter.kt`,
  `ui/MailventureApp.kt`, `ui/MailventureRoot.kt`, `ui/auth/AuthScreens.kt`,
  `ui/home/HomeScreen.kt`, `ui/map/JourneyScreen.kt`, `ui/map/WorldMap.kt`,
  `util/Formatting.kt`
- `shared/src/desktopMain/.../data/auth/SessionStore.desktop.kt`
- `shared/src/iosMain/.../data/auth/SessionStore.ios.kt`

**New (untracked):**
- `desktopApp/src/demo/`
- `docs/DEMO_SETUP.md`
- `shared/src/androidMain/.../data/NotificationStore.android.kt`
- `shared/src/commonMain/composeResources/files/world_atlas.json`
- `shared/src/commonMain/.../AppConfig.kt`
- `shared/src/commonMain/.../data/JourneyPlaces.kt`
- `shared/src/commonMain/.../data/NotificationStore.kt`
- `shared/src/commonMain/.../demo/`
- `shared/src/commonMain/.../design/JourneyEventStyle.kt`
- `shared/src/commonMain/.../domain/JourneyEventGenerator.kt`
- `shared/src/commonMain/.../domain/JourneyRoute.kt`
- `shared/src/commonMain/.../domain/JourneyUpdates.kt`
- `shared/src/commonMain/.../model/JourneyEvent.kt`
- `shared/src/commonMain/.../model/JourneyUpdate.kt`
- `shared/src/commonMain/.../ui/map/MapCamera.kt`
- `shared/src/commonMain/.../ui/map/WorldAtlas.kt`
- `shared/src/commonMain/.../ui/notifications/`
- `shared/src/commonTest/.../JourneyEventTest.kt`
- `shared/src/commonTest/.../JourneyRouteTest.kt`
- `shared/src/commonTest/.../WorldAtlasTest.kt`
- `shared/src/commonTest/.../ui/`
- `shared/src/desktopMain/.../data/NotificationStore.desktop.kt`
- `shared/src/iosMain/.../data/NotificationStore.ios.kt`
- `supabase/demo/`
- `supabase/migrations/0002_journey_events.sql`
- `tools/build_journey_places.py`
- `tools/build_world_atlas.py`

> `desktopApp/bin/` exists locally but is ignored by `.gitignore`.

---

## 5. Known bugs and limitations

1. **Messenger jumps** between clock ticks (`P1-M1`).
2. **Route is thin** and hard to follow over land (`P1-M2`).
3. **No rest-break event type** (`P1-E1`).
4. **No coverage guarantee** for events on short/repeated-country routes
   (`P1-E7`).
5. **Notifications are not letter-centric** (`P1-N1`).
6. **Badge first-run** can count all historical events (`P1-N3`).
7. **Diary sorts by sequence**, not `eventAt` (`P1-D3`).
8. **No day grouping** in the diary (`P1-D5`).
9. **No auto-unseal** when a letter arrives while open (`P1-U2`).
10. **No pre-send distance/duration preview** (`P1-U1`).
11. **Production `journey_events` missing** — intentional until Phase 3.
12. **`0002` does not allow REST** — must be updated before Phase 3.
13. **Remote push** not implemented (out of scope for now).
14. **iOS unverified** (no Xcode).
15. **Demo backend blank** (Phase 2).
16. Compiler deprecation warnings remain (non-blocking).

Resolved / not bugs:
- Desktop is **not** untested. Madrid → London map, route, progress and sealed
  letter were verified earlier. Only the newest changes need checking.
- The recipient cannot write events; that is deliberate anti-tampering.

---

## 6. Exact next action

**P1-M1 — make the messenger move smoothly along the route.**

Implementation notes for the next session:
- Root cause: `WorldMap` receives a coarse `nowEpochMillis` tick from
  `rememberNow` (10 s production, 1 s demo) and draws at
  `letter.progressAt(nowEpochMillis)`.
- Add a frame-driven/interpolated progress so the marker glides between ticks,
  while still converging on the true wall-clock position.
- **Cache the projected country and route paths** so a 60 fps animation does not
  re-tessellate 177 countries × 6,237 points every frame. Rebuild the cache only
  when the viewport or camera changes.
- Keep the messenger on the polyline (use `route.positionAt`), keep the bearing
  correct, and keep seam copies working.
- Add a small unit test for any new pure interpolation helper.
- Files: `ui/map/WorldMap.kt`, `ui/map/MapCamera.kt` (if a helper belongs there),
  `ui/map/JourneyScreen.kt` / `ui/home/HomeScreen.kt` call sites,
  `shared/src/commonTest/.../ui/map/`.
- After this task: run the quality gates, visually check Android, commit code +
  docs, push.

Then continue with `P1-M2` route clarity, `P1-M3` labels/detail, `P1-M4`
navigation, `P1-E1` REST events, `P1-N1` notification wording, `P1-D1/D5` diary
redesign, `P1-U*` UX, and finally `P1-V*` verification.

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

Android install/run (emulator):

```bash
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb shell am force-stop com.mailventure.app
adb shell monkey -p com.mailventure.app -c android.intent.category.LAUNCHER 1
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
| 2026-12-06 (2) | Re-prioritised around the teacher video: Phase 1 app polish → Phase 2 demo → Phase 3 Supabase; documented concrete map/event/notification/diary/UX gaps; this checkpoint |

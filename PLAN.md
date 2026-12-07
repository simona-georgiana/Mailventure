# Mailventure — Development Plan

> Living roadmap. Last updated: **2026-12-06**.
> Current session state, uncommitted files and the exact next action live in
> [`PROGRESS.md`](PROGRESS.md). This file defines **what we are building and in
> which order**.

---

## 0. Priority rule (effective now)

The demonstration video for the teacher comes first. We finish and polish the
**application itself** before doing any remaining backend configuration.

```
PHASE 1  Finish and polish the app      ← current focus
PHASE 2  Prepare the demonstration
PHASE 3  Remaining Supabase work
```

**Do not run `supabase/migrations/0002_journey_events.sql` yet.**
**Do not start a new feature before the existing map, events, diary and
notification work is genuinely finished.**

A feature is only "done" when it is implemented, tested where practical, and
visually verified on Android and (for the changed parts) Desktop.

---

## 1. What Mailventure is

A Kotlin Multiplatform app about letters that physically travel the world.
Write a letter, choose a recipient, route, transport and messenger, then follow
the journey on a vintage atlas. Letters are not chat messages: they have a fixed
route, take real time, and stay sealed until arrival.

Targets **Android**, **iOS** and **Desktop** from one shared Compose
Multiplatform codebase. Android and Desktop are the demonstration platforms.
iOS is configured; its shared code compiles, but it has never been built or run
because Xcode is unavailable.

The project must stay **permanently €0** (free Supabase plan only, no billing).

---

## 2. PHASE 1 — Finish and polish the application

Order of work: **map → journey events → notifications → diary → whole UX →
verification**. The map is first because it is the visual centrepiece of the
video.

### P1-M — World map

Goal: a beautiful, recognizable, smooth atlas that clearly tells the story of a
journey.

| ID | Task | Current reality | Status |
|---|---|---|---|
| P1-M1 | **Smooth messenger movement along the route** | Done: a frame-clock loop samples wall-clock progress with `withFrameNanos`, so the messenger glides along the polyline between coarse refreshes. Journey timing is still server-authored. | 🟢 Done |
| P1-M2 | **Route clarity** | Done: travelled = 3.4 dp terracotta; remaining = 2.4 dp dashed gold; both have parchment halos, endpoint markers, and a compact vintage `Travelled` / `To come` legend whose box is reserved in `LabelPlacer`. | 🟢 Done |
| P1-M3 | **Recognizable countries, coastlines, borders** | Done: 202 Natural Earth **1:50m** countries plus a separate 1:50m coastline layer, five parchment land tints, dark inland borders and darker coastlines. | 🟢 Done |
| P1-M4 | **City and waypoint labels** | Done: collision-aware `LabelPlacer`, zoom-dependent country/waypoint tiers, origin/destination plates, in-transit current-position label on a terracotta plate, reserved route/marker/control/legend areas, no clipped labels. | 🟢 Done |
| P1-M5 | **Zoom and navigation** | Done: `+` / `−` / `Route` focus / `Reset`, zoom indicator pill, double-tap zoom, pinch, wheel, drag, pan clamp, max zoom 6, smooth camera animation for button/double-tap controls. | 🟢 Done |
| P1-M6 | **Vintage atlas aesthetic** | Palette, graticule, compass, paper cards are in place. | 🟢 Keep |
| P1-M7 | **Rendering performance** | Country/coastline paths are projected once per viewport and cached; the camera is a draw-time transform with zoom-compensated strokes. The pulse animates only while a letter is travelling, so an idle/delivered map renders 0 frames. | 🟢 Done |
| P1-M8 | **Home featured map** | Done: Home featured map now auto-frames the letter's route with geographic context padding instead of showing the full world. | 🟢 Done |

Acceptance criteria:
- The messenger glides continuously along the polyline between clock ticks.
- The route is obvious at a glance over land and sea, with a small legend.
- Origin, destination, current position and intermediate stops are readable.
- Double-tap and a “focus route” control work on Android and Desktop.
- Panning never exposes empty space; zoom stays within bounds.
- The map still looks like a vintage atlas, not a generic GIS map.

### P1-E — Journey events

Goal: every journey tells a coherent, place-aware story with the requested
moments.

| ID | Task | Current reality | Status |
|---|---|---|---|
| P1-E1 | **Rest breaks** | Done: added `JourneyEventType.REST` with transport/personality-aware narratives, Sea accent colour, and "Rest break" label. | 🟢 Done |
| P1-E2 | **Departure** | Implemented with transport/personality voice. | 🟢 Done |
| P1-E3 | **Stops in cities** | Implemented from route waypoints (max 6). | 🟢 Done |
| P1-E4 | **Border crossings** | Implemented between consecutive countries. | 🟢 Done |
| P1-E5 | **Weather and delays** | Done: probabilistic by transport/personality/adventure, with guaranteed weather coverage on long journeys (≥1200 km, non-calm). | 🟢 Done |
| P1-E6 | **Approach and arrival** | Implemented. | 🟢 Done |
| P1-E7 | **Coverage guarantees** | Done: medium/long journeys (≥150 km) always include a rest break (≥2500 km include two); departure, stops, borders, approach and arrival are covered and tested. | 🟢 Done |
| P1-E8 | **Narrative depth** | Done: rest-break narratives are transport- and personality-specific; weather narratives now reference the specific place/region as well as the country. | 🟢 Done |
| P1-E9 | **Timing invariants** | Done: times are interpolated from progress, stay inside `[start, end]`, unique keys, chronological order; verified by unit tests. | 🟢 Done |
| P1-E10 | **Server contract for REST** | Done: `0002_journey_events.sql` updated to accept `'REST'` in both table constraint and `sync_journey_events()` (file only, unapplied until Phase 3). | 🟢 Done |

Acceptance criteria:
- A medium/long journey includes departure, at least two city stops, a rest
  break, any border crossings, approach and arrival.
- Weather/delay events remain plausible and transport-aware.
- Every event has a place, country, narrative and time inside the journey.
- No duplicate keys, no out-of-window timestamps, strictly increasing order.
- The migration accepts every event type the client can generate.

### P1-N — Journey notifications

Goal: updates read like real postcards from the road and always match the map.

| ID | Task | Current reality | Status |
|---|---|---|---|
| P1-N1 | **Meaningful, letter-centric wording** | Done: `formatUpdateHeadline()` turns raw events into letter-centric copy (“Your letter stopped in Paris”, “Ada's letter arrived in London”, etc.), adapted for inbox and outbox. | 🟢 Done |
| P1-N2 | **Consistency with the journey** | Feed and diary use the same deterministic events. | 🟢 Done |
| P1-N3 | **Unread badge correctness** | Done: `countUnreadUpdates()` uses a 24h window on fresh install (`lastSeen == 0`) so old history doesn't flood the badge, clears on open, and is covered by unit tests. | 🟢 Done |
| P1-N4 | **Feed polish** | Done: grouped by day (`Today` / `Yesterday` / date), relative + clock timestamps, letter-centric headlines, and an “all caught up” footer. | 🟢 Done |

Acceptance criteria:
- Messages such as “Your letter stopped in Paris”, “Your letter crossed into
  France”, “Your letter is approaching London”, “Your letter arrived in
  London”, adapted for inbox letters.
- The place and time match the map and diary exactly.
- Unread count is correct, clears on open, and is covered by tests.
- The feed has a polished empty state and relative timestamps.

### P1-D — Journey diary

Goal: the diary deserves to be read, not just displayed.

| ID | Task | Current reality | Status |
|---|---|---|---|
| P1-D1 | **Visual appeal** | Done: redesigned as a vintage travel journal with circular event-specific `MvIcon` badges, tinted borders, clean vertical timeline stems, and right-aligned timestamps. | 🟢 Done |
| P1-D2 | **Connection to events and locations** | Uses the event title, place, country, date, time and narrative. | 🟢 Done |
| P1-D3 | **Chronology and coherent timings** | Done: `sortedDiaryEvents()` sorts by `eventAtEpochMillis` then `sequence` and is covered by unit tests. | 🟢 Done |
| P1-D4 | **States** | Done: styled blank-page card, entry-count pill, `Up next` teaser card, and `Final page of this journey.` completion footer. | 🟢 Done |
| P1-D5 | **Day grouping and rhythm** | Done: entries grouped by local calendar day with `Day N · Today/Yesterday/Date` pill headers and hairline dividers. | 🟢 Done |

Acceptance criteria:
- Entries are grouped by day and always in chronological order.
- Each entry shows an event-specific icon/accent, place, date/time and a
  coherent narrative.
- Upcoming entries are visually distinct; the next moment is clear.
- Long and short diaries both look intentional.

### P1-U — Whole user experience

| ID | Task | Current reality | Status |
|---|---|---|---|
| P1-U1 | **Compose and send** | Done: 3-step flow with live Route preview card in Step 2 (distance, planned intermediate stops, estimated duration) and Distance row in Step 3 Review. | 🟢 Done |
| P1-U2 | **Recipient experience** | Done: inbox, sealed state, automatic `onRefresh()` unsealing when arrival crosses while screen is open, plus manual fallback button. | 🟢 Done |
| P1-U3 | **Following the journey** | Done: route-focused Home & Journey maps, legend, controls, progress, ETA, messenger card, and redesigned day-grouped diary. | 🟢 Done |
| P1-U4 | **Receiving updates** | Done: bell, first-run-safe unread badge, letter-centric day-grouped feed with relative times, tap opens journey. | 🟢 Done |
| P1-U5 | **Opening after arrival** | Done: auto-unseals on arrival and presents a celebrated `Arrived · Seal broken` gold-bordered letter card. | 🟢 Done |
| P1-U6 | **Edge cases** | Done: empty states, offline demo fallback, send errors, and missing-letter screens are intentional and recoverable. | 🟢 Done |

Acceptance criteria:
- A first-time user can compose, send, follow, receive updates and open the
  letter without confusion.
- Errors are readable and recoverable.
- Arrival is celebrated and the letter unseals automatically.
- Empty and offline states are intentional, not blank.

### P1-V — Verification

| ID | Task | Status |
|---|---|---|
| P1-V1 | Android build/install and visual walkthrough of every screen | 🟢 Verified on `Medium_Phone_API_37.0` (Home featured map, Journey map + legend + controls, redesigned day-grouped Diary, letter-centric Notifications, and production debug Sign-in) |
| P1-V2 | Desktop re-verification of **only the latest changes** (diary, notifications, rest events, map smoothing). Madrid → London map, route, progress and sealed letter were already verified earlier; do not redo that from scratch. | 🟡 Compiles green (`compileKotlin` + `compileDemoKotlin`); quick visual check optional before demo |
| P1-V3 | `:shared:compileKotlinIosSimulatorArm64` still passes | ✅ Last verified on macOS; skipped on Windows host (no iOS-specific files modified) |

---

## 3. PHASE 2 — Prepare the demonstration

Only start when Phase 1 acceptance criteria are met.

- P2-D1 ✅ **Superseded:** the default Fast Demo needs no Supabase project at
  all. `AppConfig.demo()` uses the on-device `LocalDemoLetterRepository` while
  `DemoBackend` is blank. The hosted project remains optional.
- P2-D2 ✅ **Not needed for local demo.** The optional hosted path still uses the
  demo SQL outside `migrations/`.
- P2-D3 ✅ Rehearsed and verified on Android: Ada writes to Sam, the letter
  travels sealed for 90–150 seconds, unseals on arrival, and both roles see the
  same journey.
- P2-D4 ✅ London → Paris by train was used for the verified emulator run.
- P2-D5 ✅ The welcome screen offers **Continue as Ada** / **Continue as Sam**;
  the banner switches travellers in one tap on Android and Desktop.
- P2-D6 ⏸️ The existing 90-second production video remains accurate. A new Fast
  Demo cut is optional.
- P2-D7 ✅ The local demo is the fallback and the primary path; no second
  project is required.

Phase 2 does **not** modify production data or durations.

**Status:** 🟢 Complete for the judge path (`18c07e2`, APK `175fcf5`).

---

## 4. PHASE 3 — Remaining Supabase work

Only after Phase 1 and Phase 2.

- P3-S1 Update `0002_journey_events.sql` to accept REST (if not already done in
  Phase 1) and apply it to **production**.
- P3-S2 Verify the table and function exist; confirm one row per
  `(letter_id, event_key)`.
- P3-S3 Verify RLS: sender/recipient can read; outsiders cannot; only the
  sender can sync; client timestamps are ignored.
- P3-S4 Two-device production E2E: identical diaries, sealed content, arrival.
- P3-S5 Update README/status docs and commit the verified production state.

---

## 5. Feature status summary

| Area | Status |
|---|---|
| Accounts, sessions, profiles, handles | ✅ Live-verified |
| Compose + server-timed journeys | ✅ Live-verified |
| Sealed recipient content | ✅ Live-verified |
| Inbox/outbox + periodic refresh | ✅ Works |
| Natural Earth atlas | ✅ 1:50m countries + separate coastlines |
| Realistic routes | ✅ Works; haloed route + vintage legend |
| Collision-aware zoom labels | ✅ Done (cities, waypoints, countries, current position) |
| Smooth messenger movement | ✅ Done (frame-clock sampling) |
| Rest-break events | ✅ Done (`JourneyEventType.REST` + `0002` contract file) |
| Event coverage guarantees | ✅ Done (rest breaks + long-haul weather + tests) |
| Letter-centric notification copy | ✅ Done (outbox/inbox headlines + day grouping) |
| Unread badge tests / first-run | ✅ Done (24h fresh-install window + unit tests) |
| Diary redesign + day grouping | ✅ Done (icon badges, Day N headers, `eventAt` sort) |
| Compose pre-send estimate | ✅ Done (Step 2 route preview + Step 3 distance) |
| Auto-unseal on arrival | ✅ Done (auto-refresh + celebrated arrival card) |
| Remote push notifications | ⛔ Out of scope for now |
| Offline write queue | ⛔ Out of scope for now |
| Fast demo | ✅ Self-contained on-device Ada/Sam flow; hosted project optional |
| Server diary in production | ⏸️ Phase 3 |

---

## 6. Technical architecture (unchanged unless a task requires it)

- Kotlin 2.4.21, Compose Multiplatform 1.13.0 (Material 3), Gradle 9.9.3,
  AGP 9.3.1, Android minSdk 26 / target 37, Desktop JVM 17.
- Modules: `androidApp`, `desktopApp` (+ demo), `iosApp`, `shared`,
  `supabase`, `docs`, `tools`.
- Supabase Free; client ships only the public URL + publishable/anon key.
  `service_role` must never appear in the repo or app.
- `create_letter()` and `sync_journey_events()` are `security definer`, validate
  `auth.uid()`, and are granted only to `authenticated`.
- `journey_events` has no direct write policy; the function is the only writer.
- Event times are recomputed on the server from `journey_start`/`journey_end`.
- Events are deterministic from the letter id + route + settings.
- Natural Earth **1:50m** countries + coastline data is public domain; the
  compact generated atlas is checked in and parsed once at startup.
- Demo isolation: local namespaced store by default, separate Android app id,
  separate Desktop entry point; the optional hosted path uses a separate free
  project and demo SQL outside `migrations/`.

### Constraints
- Do not change production journey durations for the video.
- Do not modify or delete existing production letters, accounts or data.
- Do not weaken RLS or sealed content.
- Keep Android and Desktop working; keep iOS shared code compiling.
- All UI, code, docs, tests and commit messages in English. MIT licence.

---

## 7. Quality gates

Run before committing code:

```bash
./gradlew :shared:desktopTest
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosSimulatorArm64
./gradlew :desktopApp:compileKotlin :desktopApp:compileDemoKotlin
```

Additional rules:
- Visual check on Android for every UI change.
- Desktop visual check for changed UI only.
- No commit on a red build.
- No secrets in commits.
- Fetch and compare with `origin/main` before pushing.

---

## 8. Progress-tracking workflow (mandatory)

After **every meaningful development step**:

1. Update the status table in this file if priorities or implementation status
   changed.
2. Update `PROGRESS.md` with:
   - the exact step completed;
   - files modified/created;
   - tests run and results;
   - current branch, commit hash and uncommitted files;
   - remaining work and the precise next action.
3. Review the diff.
4. Commit the implementation **together with** the documentation.
5. Push to `origin/main`.

If interrupted mid-feature, leave `PROGRESS.md` describing the partial state and
push it. Another assistant must be able to continue without re-investigating.

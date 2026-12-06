# Ready-to-install Android APKs

Built from commit `eef1d5c` (Phase 1 complete: route legend, current-position label, navigation polish, home route framing, REST break events, letter-centric notifications, redesigned day-grouped diary, compose route preview, and auto-unseal on arrival).

| File | App ID | Purpose |
|---|---|---|
| `Mailventure-demo.apk` | `com.mailventure.app.demo` | **Demo / video preview** — opens directly with sample in-transit and delivered letters (no sign-in needed; never touches production data). |
| `Mailventure-production-debug.apk` | `com.mailventure.app` | **Live production app** — connects to the live free Supabase backend for real two-user accounts and letters. |

Both APKs can be installed side by side on the same emulator or Android phone.

## Quick install on an Android Emulator
- **Drag and drop** the `.apk` file directly onto the open Android Emulator window, **or**
- Run in terminal:
  ```bash
  adb install -r apks/Mailventure-demo.apk
  adb install -r apks/Mailventure-production-debug.apk
  ```

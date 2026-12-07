# Ready-to-install Android APKs

| File | App ID | Built from | Purpose |
|---|---|---|---|
| `Mailventure-demo.apk` | `com.mailventure.app.demo` | `18c07e2` | **Self-contained Fast Demo** — Ada and Sam share one local letter store; 90–150 second journeys, sealed recipient content and one-tap account switching. No account, backend, API key or internet connection needed. Never touches production data. |
| `Mailventure-production-debug.apk` | `com.mailventure.app` | `eef1d5c` | **Live production app** — connects to the live Supabase backend for real two-user accounts and letters. |

Both APKs can be installed side by side on the same emulator or Android phone.

## Try the Fast Demo in about two minutes

1. Install and open **Mailventure Demo**.
2. Choose **Continue as Ada · sender**.
3. Write a letter to `sam_demo`, choose any route and transport, and send it.
4. Tap **Switch to Sam** in the banner. Sam sees the letter travelling, with the
   words sealed.
5. Wait 90–150 seconds. The letter unseals on arrival.
6. Switch back to Ada to see the delivered outbox and the same journey diary.

Use **Reset demo letters** on the welcome screen for a clean start.

## Quick install on an Android Emulator

- **Drag and drop** the `.apk` file directly onto the open Android Emulator
  window, **or** run:

  ```bash
  adb install -r apks/Mailventure-demo.apk
  adb install -r apks/Mailventure-production-debug.apk
  ```

The demo APK is debug-signed like the production debug APK. The signatures are
different, so if an older demo build is already installed, uninstall
`com.mailventure.app.demo` first.

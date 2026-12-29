# QuietLine

A lightweight, on-device Android app that silently declines unknown, private, and hidden callers before your phone rings—with no subscription, no virtual numbers, and no third-party servers.

## How it works

1. **Screens before it rings** via Android's `CallScreeningService` (`ROLE_CALL_SCREENING`).
2. **Allows** anyone in your Contacts, on your Allowlist, or calling back a second time within 5 minutes (**Repeated Caller Bypass**).
3. **Silently declines** unknown, private/hidden, or blocklisted callers without ever answering the call—so it never interrupts active calls or VoIP meetings (Teams, Zoom, etc.) and never signals to robocallers that the line is live.
4. **Logs every declined call** in the **Log** tab with a one-tap **Always Allow** action.

> **Note on voicemail:** Standard Android call decline sends a busy/reject signal to your carrier, which may route the caller to voicemail. QuietLine intentionally uses clean decline-only screening (rather than answering and hanging up) for reliability and to avoid interrupting active meetings/calls.

## Features

- **Status tab**: master protection toggle, **Expecting a Call?** temporary-allow timer (`15m`, `30m`, `1h`, or resume early — Blocklist stays blocked), declined / repeat-allowed counters, and one-tap setup checklist:
  - Call Screening Role (`ROLE_CALL_SCREENING`)
  - Read Contacts (`READ_CONTACTS`)
  - Phone State (`READ_PHONE_STATE`)
  - Call Log (`READ_CALL_LOG`)
  - Unrestricted Battery (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — prevents Samsung One UI from sleeping QuietLine)
- **Rules tab**: non-contact & private/hidden toggles, repeated caller bypass, hide declined calls from Call Log toggle, and Allowlist / Blocklist management.
- **Log tab**: searchable call screening history with STIR/SHAKEN caller-ID verification badges (`Verified`, `Spoofed / Failed`, `Unverified`), a **Repeat Offenders** view grouped by number, and one-tap **Allow**, **Block**, and **Look Up** (web search) actions.
- **Adaptive + monochrome launcher icon** (Android 13+ / Samsung One UI themed icon ready) and dedicated notification silhouette icon.

## Requirements

- Android 10+ (`minSdk = 29`, `targetSdk = 36`, `compileSdk = 36`)
- JDK 17+
- Gradle 9.3+ (wrapper included) / Android Gradle Plugin `9.0.1`

## Build & Test

```powershell
# Run unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Install on a connected phone (USB debugging enabled)
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

On macOS/Linux, use `./gradlew` instead of `.\gradlew.bat`.

## Samsung Galaxy / Verizon Notes

- **Battery optimization**: Tap **Allow Unrestricted Battery** in the **Status** tab (or **Settings → Apps → QuietLine → Battery → Unrestricted**) so One UI doesn't put the app to sleep.
- **One screening app at a time**: Enabling QuietLine takes over Android's Call Screening role from apps like Verizon Call Filter.

## Project Structure

- `app/src/main/java/com/quietline/app/domain/` — Pure Kotlin `CallClassifier` and `PhoneNumberUtils`
- `app/src/main/java/com/quietline/app/data/` — `Models` and `SharedPreferences`-backed `QuietLineStore`
- `app/src/main/java/com/quietline/app/service/` — `QuietLineScreeningService`, `ContactLookup`, `NotificationHelper`
- `app/src/main/java/com/quietline/app/ui/` — Jetpack Compose Material 3 screens (`Status`, `Rules`, `Log`) and theme
- `app/src/test/java/com/quietline/app/domain/` — JVM unit tests (`CallClassifierTest`)

## License

MIT — see repository or use as you like.

# QuietLine

An on-device Android app that blocks unknown, private, and hidden callers **and stops them from going to voicemail**—with no subscription, no virtual numbers, and no third-party servers.

## How it works

Normally, when you decline or block a call on Android, the phone sends a "busy" signal to your carrier, which forwards the caller straight to voicemail.

QuietLine defaults to **Answer & Hang Up** mode:

1. **Screens before it rings** via Android's `CallScreeningService` (`ROLE_CALL_SCREENING`).
2. **Allows** anyone in your Contacts, on your Allowlist, or calling back a second time within 5 minutes (**Repeated Caller Bypass**).
3. **Silences** the call and hides the incoming-call notification for unknown/private/blocklisted callers.
4. **Mutes the mic and call audio**, briefly answers (`450 ms` default, tuned for Verizon VoLTE/5G; configurable `150–800 ms`), hangs up immediately, and restores audio state.
5. **Logs the exact result** (`Stopped Voicemail`, `Rejected`, `Allowed (Repeat)`, or `Fallback Rejected`) so you can verify behavior on your phone and carrier.

You can switch to **Reject Only** mode anytime in the **Rules** tab if you prefer never answering a call (note: most carriers route rejected calls to voicemail).

## Features

- **Status tab**: master protection toggle, blocked / voicemail-stopped counters, and one-tap setup checklist:
  - Call Screening Role (`ROLE_CALL_SCREENING`)
  - Read Contacts (`READ_CONTACTS`)
  - Answer & End Calls (`ANSWER_PHONE_CALLS`)
  - Phone State (`READ_PHONE_STATE`)
  - Call Log (`READ_CALL_LOG`)
  - Notifications (`POST_NOTIFICATIONS`)
  - Unrestricted Battery (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — prevents Samsung One UI from sleeping QuietLine)
- **Rules tab**: Answer & Hang Up vs. Reject Only mode, hang-up delay slider (`150–800 ms`), non-contact & private/hidden toggles, repeated caller bypass, notification toggle, and Allowlist / Blocklist management.
- **Log tab**: chronological call screening history with outcome badges and a one-tap **Always Allow** action.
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
- **Hang-up delay**: Defaults to `450 ms` for Verizon VoLTE/5G. If a test call still lands in voicemail, try `550–650 ms` in **Rules**.
- **One screening app at a time**: Enabling QuietLine takes over Android's Call Screening role from apps like Verizon Call Filter.
- **Real-world caveats**:
  - Some OEM skins restrict background `TelecomManager.acceptRingingCall()` when an app is not the default Phone app (`ROLE_DIALER`). If that happens, QuietLine falls back to `endCall()` and logs **Fallback Rejected** with the exact error detail.
  - Briefly answering a call can signal to automated dialers that a line is active.

## Project Structure

- `app/src/main/java/com/quietline/app/domain/` — Pure Kotlin `CallClassifier` and `PhoneNumberUtils`
- `app/src/main/java/com/quietline/app/data/` — `Models` and `SharedPreferences`-backed `QuietLineStore`
- `app/src/main/java/com/quietline/app/service/` — `QuietLineScreeningService`, `AnswerHangupController`, `ContactLookup`, `NotificationHelper`
- `app/src/main/java/com/quietline/app/ui/` — Jetpack Compose Material 3 screens (`Status`, `Rules`, `Log`) and theme
- `app/src/test/java/com/quietline/app/domain/` — JVM unit tests (`CallClassifierTest`)

## License

MIT — see repository or use as you like.

# CallShield

A privacy-respecting **call blocker for GrapheneOS** that works in **secondary
user profiles**. Built on Android's `CallScreeningService` — no default-dialer
takeover, no call-log access, fully offline-capable.

## Status
Early build. Core screening skeleton + blocklist decision engine in place;
feature work tracked in beads (`br list`). See `AGENTS.md` for architecture.

## How it works
CallShield holds the `ROLE_CALL_SCREENING` role and intercepts incoming calls
via `CallShieldScreeningService`, deciding allow/block in `BlockDecider`
(pure-Kotlin, unit-tested). Blocking uses `CallResponse` (`disallowCall` /
`rejectCall` / `silenceCall`).

## GrapheneOS / secondary-profile note
Call screening only runs in the profile that is **currently foreground**. To
cover both your owner and secondary profiles, **install CallShield and grant the
screening role in each profile you answer calls from**. A backgrounded profile
will not screen calls — this is an Android limitation, not a CallShield bug.

## Build
```bash
export ANDROID_HOME=~/Android/Sdk
./gradlew assembleDebug          # build debug APK
./gradlew testDebugUnitTest      # run unit tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Roadmap
1. **Phase 1 — Core blocker** (current): role onboarding, persistent
   blocklist/allowlist, manual block-by-number, block UI, block log.
2. **Phase 2 — Spam blocking**: STIR/SHAKEN verstat auto-block, offline spam
   heuristics, opt-in offline community blocklists.

Final on-device verification (real incoming calls across the profile matrix)
happens on a physical GrapheneOS Pixel.

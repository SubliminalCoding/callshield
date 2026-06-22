# CallShield

_License: GPL-3.0-only_

A privacy-respecting **Android call blocker** — works on **any Android phone**
(Android 10+), and especially well on **GrapheneOS**. Built on standard Android
`CallScreeningService` + `ROLE_CALL_SCREENING` (no GrapheneOS-specific APIs) — no
default-dialer takeover, no call-log access, fully offline-capable. If your phone
uses more than one profile, turn it on in each; on a typical single-profile phone
there's nothing extra to do.

## Status
Early build. Core screening skeleton and the pure-Kotlin blocklist decision
engine are in place; the persistent store, role onboarding, and management UI are
landing now. Feature work is tracked in beads (`br list`). See `AGENTS.md` for the
architecture and constraints.

## How it works
CallShield holds the `ROLE_CALL_SCREENING` role and intercepts incoming calls via
`CallShieldScreeningService`, deciding allow/block in `BlockDecider` (pure-Kotlin,
unit-tested). Blocking uses `CallResponse` (`disallowCall` / `rejectCall` /
`silenceCall`). It is not the default dialer and never requests `READ_CALL_LOG`.

Everything happens on-device. CallShield is offline-first: deny it the `INTERNET`
permission and every core feature still works. The only feature that can ever use
the network is an opt-in, user-triggered community-blocklist refresh, which is
then matched locally.

## Install & setup
Call screening only runs in the profile that is **currently foreground**. To
cover both your owner and a secondary profile, install CallShield and grant the
screening role in **each profile you answer calls from**. A backgrounded profile
will not screen calls — this is an Android limitation, not a CallShield bug.

See **[docs/SETUP.md](docs/SETUP.md)** for the full step-by-step guide
(install → grant role → add numbers → verify), including the
install-in-both-profiles flow and troubleshooting.

## Privacy
CallShield collects no data, makes no per-call cloud lookups, and reads no call
log. Full policy: **[docs/PRIVACY.md](docs/PRIVACY.md)**. Distribution and
listing copy: [docs/STORE_LISTING.md](docs/STORE_LISTING.md).

## Build
```bash
export ANDROID_HOME=~/Android/Sdk
./gradlew assembleDebug          # build debug APK
./gradlew testDebugUnitTest      # run unit tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Or run the canonical green gate: `./check.sh` (assembleDebug + unit tests).

Real incoming-call behavior is verified on a physical GrapheneOS Pixel using
**[docs/VERIFICATION_MATRIX.md](docs/VERIFICATION_MATRIX.md)** — a turnkey
on-device checklist (profile/foreground matrix, every decision rule, offline and
permission-denied cases).

## Roadmap
1. **Phase 1 — Core blocker** (current): role onboarding, persistent
   blocklist/allowlist, manual block-by-number, block UI, block log.
2. **Phase 2 — Spam blocking**: STIR/SHAKEN verstat auto-block, offline spam
   heuristics (withheld / neighbor-spoof), opt-in offline community blocklists.

Final on-device verification (real incoming calls across the profile matrix —
owner foreground, secondary foreground, secondary backgrounded) happens on a
physical GrapheneOS Pixel; it cannot be automated here.

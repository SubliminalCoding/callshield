# CallShield — Agent Operating Manual

You are building **CallShield**, an Android call-blocking app for **GrapheneOS**,
designed to work in **secondary user profiles**. Read this file fully before
touching code. It encodes hard-won architecture facts (researched + cited). Do
NOT re-derive or contradict them.

## Package / build facts
- applicationId / namespace: `com.redwooddigital.callshield`
- Language: **Kotlin**. Sources under `app/src/main/kotlin/...`.
- minSdk **29** (Android 10 — required for the screening role flow), targetSdk/compileSdk **36**.
- Toolchain (all cached locally, keep these): Gradle **9.0.0**, AGP **8.13.2**, Kotlin **2.1.20**, JDK **17** bytecode.
- SDK at `~/Android/Sdk` (`local.properties` set). No emulator/device on this box.

## The ONE constraint that shapes everything
Telephony follows the **foreground user**. A `CallScreeningService` fires in a
secondary profile **only while that profile is foreground**. A *backgrounded*
profile does NOT screen calls. This is AOSP behavior, confirmed on GrapheneOS
(os-issue-tracker #3174). Product decision: **install + grant the role in BOTH
the owner and secondary profiles** ("install in both" model). Onboarding/docs
must explain this; never promise background-profile blocking.

## Architecture (do not deviate without a bead + note)
- **`CallShieldScreeningService`** (`screening/`) is the thin Android shell. It
  must respond within 5s via `respondToCall(details, CallResponse)`. Keep it dumb.
- **`BlockDecider`** (`screening/`) is **pure Kotlin, zero Android imports** —
  this is where ALL block/allow logic lives so it stays JVM-unit-testable. Grow
  this, not the service.
- We use `CallScreeningService` + `RoleManager.ROLE_CALL_SCREENING`. We are NOT
  the default dialer and must NOT request `READ_CALL_LOG`. Blocking primitives:
  `CallResponse.Builder().setDisallowCall/​setRejectCall/​setSilenceCall/​setSkipCallLog/​setSkipNotification`.
- **Offline-first.** GrapheneOS users may deny INTERNET. The app must be fully
  functional with no network. Any community-blocklist refresh is opt-in and
  user-triggered only; lookups are always local.
- **Contact Scopes**: contacts may appear empty unless the user grants specific
  ones. Handle the no-contacts case gracefully; never crash or hard-require it.

## Phase 2 spam (don't start until Phase 1 is green)
- STIR/SHAKEN: read `Call.Details.getCallerNumberVerificationStatus()` (local,
  no network) and optionally auto-block `VERIFICATION_STATUS_FAILED`.
- Offline heuristics: withheld/unknown numbers, neighbor-spoof (same area code +
  prefix as the user's own number), international prefix rules.
- Opt-in offline community blocklists (bundled/downloadable, matched locally).

## Definition of done (autonomous loop target)
The loop drives to: **`./gradlew assembleDebug testDebugUnitTest` green**, plus
instrumented tests where feasible, plus `adb install` of the debug APK.
**Real incoming-call verification on a physical GrapheneOS Pixel is a MANUAL
gate Matt performs** — it cannot be automated here (no device/SIM). When a bead's
behavior can only be confirmed on hardware, mark it `needs-hardware-verify` and
leave a checklist in the bead, do not fake it.

## Working rules
- Green ratchet: never break `./gradlew assembleDebug testDebugUnitTest`. Run it
  before claiming a bead done. Every behavioral change ships with a unit test on
  `BlockDecider` (or a new pure-logic class).
- Track work in beads (`br`). Claim a bead before working it; close with a note.
- Coordinate via Agent Mail / reservations to avoid stepping on each other.
- Commit in small, conventional, green increments.
- No mocks/stubs left in shipping paths — `BlockDecider`'s in-memory list is a
  seam to REPLACE with persistence, not to leave.

## Primary sources (consult before telephony/role work)
- CallScreeningService / CallResponse / role: https://developer.android.com/develop/connectivity/telecom/dialer-app/screen-calls
- Caller-ID spoofing / verstat: https://developer.android.com/develop/connectivity/telecom/dialer-app/prevent-spoofing
- AOSP multi-user telephony: https://source.android.com/docs/devices/admin/multi-user
- GrapheneOS secondary-profile call evidence: https://github.com/GrapheneOS/os-issue-tracker/issues/3174
- GrapheneOS features (Contact Scopes, network toggle): https://grapheneos.org/features

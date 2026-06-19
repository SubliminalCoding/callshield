# CallShield — Decision Inbox (needs Matt's judgment)

The autopilot loop queues judgment calls here instead of guessing. Recommended
option listed first.

## OPEN

### 1. Real-call hardware verification (bead callshield-3e0) — BLOCKS "fully functional"
The swarm can reach build+test green, but real incoming-call blocking across the
profile matrix can only be confirmed on a physical GrapheneOS Pixel with a SIM +
a second phone. This box has no device/emulator.
- **Recommended:** When the swarm reports Phase 1 green, sideload
  `app/build/outputs/apk/debug/app-debug.apk`, grant the screening role in owner +
  secondary profiles, and run the matrix in the bead checklist.
- Alt: set up an Android emulator on the Spark for simulated-call tests (partial;
  you chose to skip this).

### 2. Release signing keystore (bead callshield-2bx)
A release APK needs a signing key. Don't paste secrets in chat.
- **Recommended:** generate/provide a keystore at `~/secrets/callshield-release.jks`
  and put credentials in `~/.gradle/gradle.properties` (or a `keystore.properties`
  the build reads, gitignored). Loop will wire signing config to read them.
- Alt: ship debug-signed for personal sideload only (no release signing yet).

### 3. Distribution channel (beads callshield-1rv / -2rg)
Affects privacy-policy wording, applicationId finality, and release config.
- **Recommended:** sideload + F-Droid-friendly (matches GrapheneOS audience;
  reproducible, no Play account needed).
- Alt: Google Play (needs Play console + data-safety form), or private only.

## RESOLVED
- App name/package → **CallShield** / `com.redwooddigital.callshield` (2026-06-19)
- Profile model → **install in both** owner + secondary profiles (2026-06-19)
- Autonomous DoD → build + unit/instrumented green; real-call = manual (2026-06-19)

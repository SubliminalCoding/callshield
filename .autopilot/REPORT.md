# Autopilot run — CallShield — 2026-06-19

**Status:** done (autonomous scope) — both phases built + green; 2 Matt-gated items remain.

**Intent:** A privacy-respecting Android call blocker for GrapheneOS that works in
secondary user profiles (foreground), via CallScreeningService — Phase 1 manual
blocking, Phase 2 spam blocking. Offline-first, no default-dialer, no call-log access.

**Shipped (20 beads closed, 34 commits, build green, 67 unit tests + instrumented):**
- Green arm64 toolchain (local JDK17 + native aapt2; dropped Foojay)
- Room-backed blocklist/allowlist store + repositories + settings
- Role onboarding (ROLE_CALL_SCREENING, per-profile, install-in-both guidance)
- Blocklist management UI, manual block-by-number, allowlist/contacts handling
- Screened-call log + response policy (reject/silence/skip toggles)
- Phase 2 spam: STIR/SHAKEN verstat, withheld/unknown, neighbor-spoof, prefix
  rules, opt-in offline community blocklist import + user-triggered refresh,
  spam-decision aggregation in pure-Kotlin BlockDecider (30 tests)
- Instrumented CallShieldScreeningService test; docs (README, SETUP, PRIVACY,
  STORE_LISTING)

**Decision inbox (need Matt — see DECISIONS.md):**
1. Real-call hardware verification — sideload to GrapheneOS Pixel, grant role in
   owner + secondary profiles, run the call matrix. Only gate on "fully functional."
2. Release signing keystore (bead callshield-2bx, BLOCKED) — provide keystore +
   creds (via file, not chat) to wire release signing; debug APK is installable now.
3. Distribution channel — sideload/F-Droid (recommended) vs Play.

**Declined polish:** none material — Phase 1 + 2 intent fully built.

**New-skill candidate:** "android-build-on-arm64-linux" (native aapt2 override +
local-JDK toolchain; the BOX64/x86-aapt2 gotcha ate the most time and generalizes
to any Android build on the Spark/arm64). Skillify candidate.

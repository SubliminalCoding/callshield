# CallShield — Intent Statement

**Who it serves:** Matt (and privacy-focused GrapheneOS users) who run a
**secondary user profile** and need to block unwanted callers there.

**The job it does:** A working Android **call blocker** for GrapheneOS that
intercepts incoming calls via `CallScreeningService` + `ROLE_CALL_SCREENING`
(not the default dialer, no call-log access, offline-first). Phase 1 = reliable
manual call blocking. Phase 2 = spam-caller blocking (STIR/SHAKEN verstat +
offline heuristics + opt-in community lists).

**What winning looks like:** App builds green (`./check.sh`), unit + instrumented
tests pass, debug APK installs, and a user can add a number / enable a rule and
have matching calls blocked. The blocker is installed + role-granted in BOTH the
owner and a secondary profile, screening in whichever is foreground. Final
real-call confirmation is verified on Matt's physical GrapheneOS Pixel.

**Hard constraint:** Screening only fires in the FOREGROUND profile — never
promise background-profile blocking (AOSP limit, GrapheneOS-confirmed).

**Commercial vs fun:** Personal/utility for now; clean enough to share with the
GrapheneOS community (fills a real gap — no native blocker exists).

# CallShield — On-Device Verification Matrix

**This is a MANUAL hardware gate.** Real incoming-call behavior cannot be
verified in CI (no device/SIM). Run this checklist on a physical GrapheneOS
Pixel with a real SIM and a second phone to place calls. Record each result in
the tables below.

The one architectural fact this matrix exists to prove: **call screening only
runs in the profile that is currently in the foreground.** A backgrounded
profile does not screen — that is expected AOSP behavior, not a bug.

---

## 0. Prerequisites

- [ ] A GrapheneOS Pixel with an active SIM (the **device under test**, DUT).
- [ ] A **second phone** to place calls from (the **caller**).
- [ ] A third number / spoofing-capable source if you want to exercise verstat
      and neighbor-spoof cases (optional but recommended).
- [ ] Debug or release APK built: `./gradlew assembleDebug` (or `assembleRelease`).
- [ ] `adb` access to the DUT for sideloading and reading logs:
      `adb logcat | grep -i callshield`.

Record the build under test:

| Field | Value |
|-------|-------|
| APK build type (debug/release) | |
| Commit SHA | |
| GrapheneOS version | |
| Pixel model | |
| Date tested | |

---

## 1. Install & role grant (per profile)

Do this in **each** profile you will test (owner and at least one secondary).

| Step | Owner profile | Secondary profile |
|------|:-------------:|:-----------------:|
| Install APK | ☐ | ☐ |
| Open app, complete role onboarding | ☐ | ☐ |
| CallShield holds `ROLE_CALL_SCREENING` (shows "active") | ☐ | ☐ |
| App does NOT appear as default dialer | ☐ | ☐ |
| App did not request call-log access | ☐ | ☐ |

> Create a secondary user: Settings → System → Users → Add user. Switch via the
> quick-settings user switcher / lock screen.

---

## 2. Profile / foreground matrix (CORE constraint)

Add the **caller's** number to the blocklist in whichever profile is being
tested, then place a call from the caller. "Screened" = CallShield acted
(blocked/rejected/silenced) per settings.

| # | Foreground profile | Role granted there? | Expected | Result | Pass? |
|---|--------------------|:------------------:|----------|--------|:-----:|
| 2.1 | Owner | Yes | Blocked number is screened | | ☐ |
| 2.2 | Secondary | Yes | Blocked number is screened | | ☐ |
| 2.3 | Secondary **backgrounded** (owner foreground) | Yes in secondary | **NOT screened** by secondary's list — owner's list applies | | ☐ |
| 2.4 | Owner **backgrounded** (secondary foreground) | Yes in owner | **NOT screened** by owner's list — secondary's list applies | | ☐ |
| 2.5 | Profile with role NOT granted | No | NOT screened (rings normally) | | ☐ |

> 2.3 / 2.4 are the critical cases: they confirm screening follows the
> foreground user. Document any deviation precisely (GrapheneOS version + repro).

---

## 3. Decision rules (foreground profile, role granted)

Configure each rule, call from the relevant number, record the outcome.

| # | Rule under test | Setup | Caller | Expected | Result | Pass? |
|---|-----------------|-------|--------|----------|--------|:-----:|
| 3.1 | Blocklist match | Add caller to blocklist | Blocked number | Blocked | | ☐ |
| 3.2 | Blocklist formatting-insensitive | Add `+1 (555) 123-4567`; call from `+15551234567` | Same number, different format | Blocked | | ☐ |
| 3.3 | Allowlist wins | Number on BOTH allow + block lists | That number | Allowed (rings) | | ☐ |
| 3.4 | Unknown number, default mode | Empty blocklist | Random number | Allowed (rings) | | ☐ |
| 3.5 | Contacts-only mode — contact | Enable contacts-only; caller saved as contact | A contact | Allowed | | ☐ |
| 3.6 | Contacts-only mode — non-contact | Enable contacts-only | Non-contact number | Blocked | | ☐ |
| 3.7 | Contacts-only mode — withheld | Enable contacts-only | Withheld/No Caller ID | Blocked | | ☐ |
| 3.8 | Withheld blocking toggle | Enable withheld blocking | Withheld/No Caller ID | Blocked | | ☐ |
| 3.9 | Neighbor-spoof | Set own number; enable rule | Same area code + prefix as own number | Blocked | | ☐ |
| 3.10 | STIR/SHAKEN verstat | Enable auto-block-failed | Call that fails verification | Blocked | | ☐ |
| 3.11 | verstat PASSED not over-blocked | Enable auto-block-failed | A normal verified call | Allowed | | ☐ |
| 3.12 | Prefix / international rule | Add a prefix rule | Number matching the prefix | Blocked | | ☐ |
| 3.13 | Community blocklist match | Import a list containing the caller | Number in imported list | Blocked | | ☐ |

> Verstat (3.10/3.11) requires `getCallerNumberVerificationStatus()` (API 30+);
> on API 29 it reports UNKNOWN — note the DUT API level.

---

## 4. Response behavior (settings)

| # | Setting | Expected on a blocked call | Result | Pass? |
|---|---------|----------------------------|--------|:-----:|
| 4.1 | Action = Reject | Caller hears the call end / busy; no ring on DUT | | ☐ |
| 4.2 | Action = Silence | DUT does not ring; call may surface silently | | ☐ |
| 4.3 | Skip notification ON | No missed-call notification for blocked call | | ☐ |
| 4.4 | Skip call log ON | Blocked call not added to call log | | ☐ |
| 4.5 | Block log records it | Blocked call appears in CallShield's in-app block log | | ☐ |

---

## 5. Offline / permission-denied (GrapheneOS toggles)

| # | Condition | Expected | Result | Pass? |
|---|-----------|----------|--------|:-----:|
| 5.1 | INTERNET denied | All blocking still works; app never needs network | | ☐ |
| 5.2 | Community refresh with INTERNET denied | Refresh fails gracefully (no crash); local list still matches | | ☐ |
| 5.3 | Contacts permission denied + contacts-only mode | No crash; treated as "no contacts" (everything non-allowlisted blocked) | | ☐ |
| 5.4 | Contact Scopes sharing zero contacts | No crash; behaves as empty contacts | | ☐ |
| 5.5 | Cold start (reboot), no app launch | Screening still works once a call arrives in a role-granted foreground profile | | ☐ |

---

## 6. 5-second budget

| # | Check | Expected | Result | Pass? |
|---|-------|----------|--------|:-----:|
| 6.1 | Decision latency | CallShield responds well within Android's 5s screening window; no "service did not respond" | | ☐ |

> Watch `adb logcat` for ANRs or the framework dropping the screening response.

---

## Sign-off

- [ ] All CORE matrix rows (section 2) pass, including the backgrounded-profile
      no-screen cases (2.3, 2.4).
- [ ] All decision rules behave as specified.
- [ ] Offline / permission-denied cases degrade gracefully with no crash.

| Field | Value |
|-------|-------|
| Tester | |
| Overall result (pass/fail) | |
| Notes / deviations | |

If anything fails, file a bead with the row number, the exact repro, the DUT
GrapheneOS version, and the relevant `adb logcat` excerpt.

# CallShield — Setup Guide

This guide walks through installing CallShield on GrapheneOS and granting it the
call-screening role. The key idea: **Android only screens calls in the profile
that is currently in the foreground**, so if you answer calls in more than one
user profile, you install and enable CallShield in each of them.

## Before you start

- A device running GrapheneOS (or stock Android 10 / API 29 or newer).
- The CallShield APK, or CallShield from F-Droid / Accrescent.
- Two minutes per profile.

CallShield works fully offline. You can deny it internet access and it will keep
blocking calls — nothing here requires a network connection.

## Why "install in both profiles"

Telephony follows the **foreground** user. A call-screening app running in a
**backgrounded** profile does not see incoming calls — this is how Android
multi-user works, and it is confirmed on GrapheneOS. CallShield cannot screen
calls for a profile that is not in the foreground.

So:

- If you only ever answer calls in your **owner** profile, set up CallShield
  there.
- If you also answer calls in a **secondary** profile, set up CallShield in that
  profile too.
- Whichever profile is in the foreground when a call arrives is the one that
  screens it.

Your blocklist is per-profile. Set up the numbers you care about in each profile
where you want them blocked.

## Step 1 — Install

Install CallShield in the profile you want to protect:

- **Sideload:** open the downloaded APK and confirm the install, or
  `adb install -r app-debug.apk` from a computer.
- **F-Droid / Accrescent:** search for CallShield and install.

Repeat in each profile you answer calls from. (Switch profiles from the lock
screen or the quick-settings user switcher.)

## Step 2 — Grant the call-screening role

1. Open CallShield.
2. Follow the onboarding prompt to **set CallShield as your call-screening app**.
   This grants the `ROLE_CALL_SCREENING` role.
3. If you miss the prompt, you can grant it later from
   **Settings → Apps → Default apps → Caller ID & spam app** (the exact path
   varies by Android version), or re-open CallShield and use the role prompt
   again.

CallShield does **not** become your dialer and never asks for call-log access.

Do this in **each** profile where you installed CallShield.

## Step 3 — Add numbers to block

1. In CallShield, open the blocklist.
2. Add the numbers you want blocked. Formatting (spaces, dashes, country code)
   does not matter — CallShield normalizes numbers before matching.
3. Optionally add numbers to your allowlist so they always ring through.

## Step 4 — Verify

Place a test call from a blocked number (a second phone, or ask someone). With
the protected profile in the foreground, the call should be rejected or silenced
according to your settings.

Remember: if that profile is in the **background** when the call comes in, it
will not be screened. That is expected.

## Troubleshooting

- **Calls aren't blocked.** Confirm CallShield holds the call-screening role in
  the *foreground* profile, and that the number is on the blocklist (try
  re-adding it). Check whether the protected profile was actually in the
  foreground when the call arrived.
- **No contacts show up.** GrapheneOS Contact Scopes may be sharing zero
  contacts. CallShield works without contacts; grant specific ones only if you
  want a contacts-based allowlist.
- **I want blocking in two profiles.** Repeat Steps 1–3 in each profile. There is
  no way around the foreground-profile limit.

## Privacy

CallShield collects no data, makes no per-call cloud lookups, and reads no call
log. See [PRIVACY.md](PRIVACY.md) for the full policy.

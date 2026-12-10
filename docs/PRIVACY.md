# CallShield Privacy Policy

_Last updated: 2026-12-09_

CallShield is an offline call blocker for Android, built for GrapheneOS and
designed to run in secondary user profiles. This policy describes exactly what
the app does and does not do with your data. It is written to match how the app
actually works — not as boilerplate.

## The short version

CallShield does not collect, transmit, or sell any personal data. It has no
analytics, no accounts, no ads, and no servers. Everything it needs to decide
whether to block a call happens on your device. The app works with no network
access at all, and you can deny it the `INTERNET` permission without losing any
core functionality.

## What CallShield can see, and why

To screen an incoming call, Android hands CallShield the caller's phone number
(and, where the carrier provides it, the STIR/SHAKEN verification status). The
app compares that number against the lists and rules you have configured, then
tells Android to allow, reject, or silence the call. That comparison runs
entirely in local code on your device.

CallShield uses Android's `CallScreeningService` together with the
`ROLE_CALL_SCREENING` role. It is **not** your default dialer and does **not**
request the `READ_CALL_LOG` permission, so it cannot read your call history.

## What CallShield stores

- **Your blocklist and allowlist** — the numbers and rules you add, kept in a
  local database on your device.
- **App settings** — your preferences (for example, reject vs. silence).
- **Optionally, a local block log** — a record of which screened calls were
  blocked, if you enable it. This never leaves your device.
- **Recent rule-blocked numbers, for 3 minutes** — if "Let repeat callers
  through" is on, a number blocked by a rule (not by your own lists) is
  remembered on the device for 3 minutes so a second call can ring. Entries
  expire automatically.
- **Your home country calling code** — only if you turn on "Only ring calls
  from my country". It is read from your SIM/network country or typed by you,
  and stays on the device.

You can delete any of this from within the app, or by uninstalling it.

## What CallShield does NOT do

- It does **not** read your call log or contacts beyond the specific contacts
  you choose to grant it (GrapheneOS Contact Scopes are fully respected — if you
  share no contacts, the app simply works without them).
- It does **not** perform per-call cloud lookups. A caller's number is never
  sent to any server to "identify" it.
- It does **not** upload your blocklist, allowlist, settings, or block log
  anywhere.
- It does **not** contain analytics, crash reporting, advertising, or tracking
  SDKs.
- It does **not** require, and does not create, any account.

## Network use

CallShield is offline-first and ships fully functional with no network access.
The only feature that can ever use the network is an **opt-in, user-triggered**
refresh of an offline community blocklist. It runs only when you explicitly start
it, downloads a list file, and from then on matches calls against that list
**locally**. If you never trigger it — or deny the `INTERNET` permission — the
app never makes a network connection. CallShield never opens the network on its
own.

## Permissions CallShield requests

- **Call Screening role (`ROLE_CALL_SCREENING`)** — required to receive and act
  on incoming calls. You grant this per profile; you can revoke it at any time in
  system settings.
- **Contacts (optional)** — only if you enable an allowlist/contacts-only mode,
  and only the contacts you choose to share via Contact Scopes.
- **Internet (optional)** — only used if you manually trigger a community
  blocklist refresh. Safe to deny.

CallShield does **not** request `READ_CALL_LOG`, SMS, microphone, location, or
default-dialer permissions.

## A note on secondary profiles

Android call screening only runs in the user profile that is currently in the
foreground. To cover both your owner and secondary profiles, you install
CallShield and grant the screening role in each profile you answer calls from. A
backgrounded profile will not screen calls. This is an Android/AOSP limitation,
confirmed on GrapheneOS — not something CallShield can change, and not a data
practice.

## Children's privacy

CallShield collects no personal data from anyone, including children.

## Changes to this policy

If the app's behavior ever changes in a way that affects this policy, the policy
will be updated in the same release and this date revised. Because CallShield has
no servers, there is no remote copy to silently change.

## Contact

Questions about this policy or the app can be sent to the maintainer listed on
the project's distribution page.

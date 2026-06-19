# CallShield — Store / Listing Copy

Source copy for distribution pages (sideload README, F-Droid, Accrescent, or
Play). Keep claims aligned with `AGENTS.md` and `docs/PRIVACY.md` — never promise
background-profile blocking or any cloud lookup. Lengths are noted so the copy
drops cleanly into each channel's fields.

---

## App name
CallShield

## Tagline (≤ 30 chars)
Offline call blocker

## Short description (≤ 80 chars, Play "short description")
Block unwanted callers offline. No call-log access, no cloud, built for GrapheneOS.

## Full description

CallShield is a privacy-respecting call blocker for Android, built for
GrapheneOS and designed to work in secondary user profiles.

It uses Android's built-in call screening — it is not your default dialer and
never reads your call log. Every decision about whether to allow, reject, or
silence a call is made on your device, with no network connection required. You
can deny CallShield internet access entirely and it keeps working.

**What it does**

- Block calls from numbers you add to your blocklist.
- Keep an allowlist so the people you want always get through.
- Choose how blocked calls are handled — silently dismissed or rejected.
- Optionally keep a local log of what was screened and blocked.
- Work completely offline. No accounts, no ads, no tracking, no servers.

**Built for GrapheneOS**

- No default-dialer takeover and no `READ_CALL_LOG` permission.
- Respects Contact Scopes — share specific contacts, or none at all.
- Runs in secondary user profiles. Note: Android only screens calls in the
  profile that is currently in the foreground, so install CallShield and grant
  the screening role in each profile you answer calls from. A backgrounded
  profile will not screen calls — this is an Android limitation, not a bug.

**Coming next (optional, still offline)**

- Auto-block calls that fail carrier STIR/SHAKEN verification.
- Offline heuristics for withheld and neighbor-spoofed numbers.
- Opt-in, user-triggered community blocklists, matched locally on your device.

CallShield collects no personal data. See the privacy policy for details.

## Feature bullets (short, for icon/feature-graphic captions)

- Offline-first — works with no network
- No call-log access
- No cloud lookups, ever
- Allowlist + blocklist
- Contact Scopes friendly
- Open about the foreground-profile limit

## Categories / tags
Tools · Communication · Privacy · Productivity

---

## Distribution

CallShield targets GrapheneOS users, so the primary channels are the ones those
users actually trust:

- **Direct sideload (signed APK)** — primary. A release APK plus checksum on the
  project's release page.
- **F-Droid / Accrescent** — preferred app stores for this audience; both suit a
  no-tracker, network-optional app and surface the permission profile clearly.
- **Google Play** — optional. If listed, the Data Safety form must state: no data
  collected, no data shared. The "short description" above fits Play's 80-char
  field; the full description fits the 4000-char field.

Whatever the channel, the listing must link to `docs/PRIVACY.md` and must not
claim background-profile blocking.

## Data Safety / permissions summary (for store forms)

- Data collected: **none**
- Data shared: **none**
- Account required: **no**
- Permissions: Call Screening role (required); Contacts (optional, Contact
  Scopes); Internet (optional, used only for a user-triggered blocklist refresh).

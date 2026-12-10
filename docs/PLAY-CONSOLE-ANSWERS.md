# CallShield: Play Console answers (draft for review)

Everything below is what I plan to enter in Play Console. Nothing here is submitted yet.

## Main store listing

**App name:** CallShield

**Short description (74/80):**
Private, offline call blocker — no cloud, no tracking, no data collection.

**Full description:**

CallShield blocks unwanted callers entirely on your device: no cloud lookups, no contact uploads, no tracking, no accounts. It uses Android's standard call screening, so it never takes over your dialer and never reads your call log.

Block what you don't want
• Blocklist and allowlist by number, with a contact picker
• Block whole area or country codes with prefix rules
• Spam checks done on your phone: calls that fail caller-ID verification (STIR/SHAKEN), hidden numbers, and lookalike "neighbor-spoof" numbers
• Opt-in community blocklists that you import yourself, matched offline. Your own allowlist always wins.

Decide who can ring
• Only ring for my contacts, with a Quick Settings tile to flip it on and off
• Only ring calls from my country (saved contacts abroad still ring)
• Quiet hours on a schedule
• Repeat callers get through: if a rule blocks someone and they call again within 3 minutes, the second call rings, in case it's urgent. Numbers on your own blocklist stay blocked.

Stay in control
• Optional alert when a call is blocked, with Allow and Always block buttons
• Screened-call log, plus a "test a number" check to confirm your rules work
• Encrypted export and import to move your lists between phones

Privacy by design
CallShield works with the network permission denied. The only feature that can ever use the network is a community-list download that you start yourself. Built on CallScreeningService, it is not a dialer replacement and needs no call-log permission. Works on any Android 10+ phone, including GrapheneOS.

CallShield is free and open source (GPL-3.0): https://github.com/SubliminalCoding/callshield

**Graphics:**
- App icon (512×512): `fastlane/metadata/android/en-US/images/icon.png`
- Feature graphic (1024×500): `fastlane/metadata/android/en-US/images/featureGraphic.png`
- Phone screenshots (at least 2): **you need to take these on your phone** after installing the internal test build. Good shots: Home, Spam tab, the blocklist editor, and a blocked-call notification.

**Category:** Communication
**Tags:** Call blocker, Privacy, Security

**Contact details (shown publicly on Play):**
- Email: **your call**. A support address (for example a support@ alias) keeps your personal inbox off the listing.
- Website: https://github.com/SubliminalCoding/callshield

**Privacy policy URL:** https://github.com/SubliminalCoding/callshield/blob/master/docs/PRIVACY.md

## App content declarations

| Form | Answer |
|---|---|
| Privacy policy | URL above |
| App access | All functionality available without special access (no login) |
| Ads | No, the app contains no ads |
| Content rating (IARC) | Category: Utility / Productivity / Communication. No violence, sexual content, profanity, drugs, or gambling. Users can't interact with or share content with each other. No location sharing. No digital purchases. Expected rating: Everyone / PEGI 3 |
| Target audience | 18 and over (keeps it out of the Families program; it isn't designed for children) |
| News app | No |
| Health apps | No |
| Financial features | None |
| Government app | No |
| COVID-19 contact tracing | No |
| Data safety | See below |

## Data safety

- **Does your app collect or share any of the required user data types?** No.
  - Play counts data as "collected" only when it is sent off the device. CallShield reads the incoming caller's number and, optionally, the contacts you share with it. Both are processed on the device only and never transmitted, so the honest answer is No.
- **Is all user data encrypted in transit?** Not applicable (nothing is transmitted). Play still asks; I'll answer "Yes", because the only network request, the optional community-list download, is HTTPS.
- **Can users request data deletion?** Not applicable, since no data is collected. All local data is deleted by clearing app data or uninstalling.

## Things to fix before production

1. **Play "automatic protection" is ON.** Google adds an installer check to the app's code. That's at odds with "works with the network denied, no third-party code". I recommend turning it off under *Protected with Play*. (My click to turn it off was blocked by the permission system, so that one is yours.)
2. **Privacy policy is dated 2026-06-19** and doesn't mention two 0.2.0 details: repeat-caller numbers kept on the device for 3 minutes, and the home-country setting. I'll add those lines and push them to GitHub.
3. **REQUEST_IGNORE_BATTERY_OPTIMIZATIONS** sometimes draws a Play policy question. If Google flags it, drop it from the Play build.

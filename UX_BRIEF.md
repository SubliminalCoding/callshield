# CallShield — UX Redesign Brief (bold & confident)

Goal: make CallShield **very user-friendly, intuitive, and premium**. This is a
UI-only overhaul — the logic/data layer (`BlockDecider`, Room repos, 67 tests) is
decoupled and MUST stay green. Beautify a working app; never break it.

## Direction (Matt-approved): BOLD & CONFIDENT
- High-contrast, punchy, modern. Strong accent color, large confident typography,
  a **dramatic status hero**. Feels powerful and trustworthy.
- Accent: a strong, secure color (deep violet or vivid green — pick one and commit
  in the theme; high contrast on both light + dark). Full **dark mode**.
- Hero: big "PROTECTED" / "PAUSED" status card with a **live blocked-count** and a
  clear active/inactive indicator.

## Tech foundation (NON-NEGOTIABLE, lands first)
- **Jetpack Compose + Material 3.** Add Compose BOM, activity-compose, material3,
  the Kotlin Compose compiler plugin (Kotlin 2.1.20). One central `Theme.kt`
  (color scheme, typography, shapes) + a small reusable component kit (StatusHero,
  SectionCard, NumberRow, ToggleCard, PrimaryButton, EmptyState).
- Build stays green via `./check.sh`. Arm64 build quirks already solved (see
  gradle.properties) — do not change the toolchain.

## Intuitive UX requirements (the "user-friendly" wave)
1. **Navigation:** replace the single cramped scroll with clear sections —
   tabbed/segmented or bottom-nav: Home (status), Blocklist, Spam, Call log, Setup.
2. **Friendly number entry:** NEVER make users hand-type E.164. Auto-format as they
   type, paste-from-clipboard, and a **contact picker** (honor GrapheneOS Contact
   Scopes — handle empty contacts gracefully), plus "block from recent calls."
3. **First-run onboarding:** bold welcome that explains what it does + the
   foreground/both-profiles concept, then walks through granting the screening role.
4. **Status + empty states:** "You're protected" hero w/ blocked count; warm,
   helpful empty states for blocklist + call log (not blank screens).
5. **One-tap actions:** from the call log, tap to block/allow; swipe-to-remove on
   lists; undo snackbars.
6. **Plain copy:** no jargon. "E.164" -> "Phone number" with an example. Warm,
   confident, concise.
7. **Accessibility:** content descriptions, 48dp touch targets, dynamic type,
   contrast AA, dark mode.

## Premium cascade (after the intuitive wave lands)
Repeated passes until saturation: ux-audit -> fix; premium polish (spacing,
elevation, motion, micro-interactions, transitions); palette/type refinement;
bold adaptive app icon (shield mark).

## Coherence rule
The Compose foundation bead (theme + component kit + nav scaffold) lands FIRST and
BLOCKS the rest. All feature screens consume that shared kit — do not invent
parallel design languages. Match the existing components' spacing/elevation/color.

## Verify by looking
No emulator/device on this box. After each meaningful batch, build the APK; Matt
installs on his GrapheneOS Pixel and signs off on taste. Keep the debug APK at
`app/build/outputs/apk/debug/app-debug.apk` current.

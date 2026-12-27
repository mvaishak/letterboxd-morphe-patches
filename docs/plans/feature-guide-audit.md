# Feature Guide audit

## Scope
Audit `settings/FeatureGuide.java` against all public Letterboxd patches and current
`ModSettingsView.java` controls. Add missing features and refresh outdated routes
using their owning code. Keep each guide entry concise and include optional-patch
prerequisites. Make guide maintenance mandatory in AGENTS.md and release guidance.

## Coverage inventory
| Feature | Previous guide | Required update |
| --- | --- | --- |
| Letterboxd Mods, list copying, app icons, smooth credits | Covered | Keep |
| Appearance, Material You, denser grid | Covered | Keep |
| Custom artwork and title logos | Covered | Add profile backdrop rotation |
| Profile badge | Missing | Appearance route and device-only scope |
| Adult posters | Missing | Patch prerequisite and Show adult posters |
| Navigation and Home controls | Covered | Mention adding Watchlist |
| Hide ads and sponsored Spotlight | Covered | Keep |
| IMDb tabs and soundtrack | Covered | Keep |
| Film page sections | Partial | Show/hide/reorder sections and tabs |
| Where to Watch | Missing | Film entry, Settings, Region/services |
| External ratings | Missing | Where to Watch prerequisite, MDBList setup and sources |
| Film release alerts | Missing | More → Alert and Mods management |
| Streaming alerts | Missing | Set alert / Remove alert in Where to Watch |
| Notification history | Missing | Profile Notifications bell and prerequisites |
| Detailed reviews | Missing | Both entry points, criteria, Save/Back |
| Rating slider haptics | Only mentioned | Explain toggle |
| Automatic translation | Missing | Patch, language, manual/automatic controls |
| Backup/reset | Partial | Include services/alerts and device-bound API keys |
| What's New history | Missing | Latest five versions and full archive link |

## Verification
- Build: `./gradlew buildAndroid` and `git diff --check`.
- Compare all 14 public patches and current settings with the updated inventory.
- Package/sign/install one updated Test APK using the existing patch selection and
  signer. Open Feature Guide and verify new sections scroll and remain readable.
- Keep the simplified two-bullet What's New draft and push-approval gate unchanged.

## Completed
- Compared the guide with all 14 public patches and the current Mods controls.
  The guide now has 33 entries and covers all public patch names and bundled features.
- Added 12 missing or incomplete topics; refreshed film ordering, Watchlist,
  backup/reset, and current entry-point instructions from their owning code.
- Added a permanent AGENTS.md requirement, release-skill check, and requested
  preference note for future guide maintenance.
- BuildAndroid, diff check, all 13 selected patch applications, signer/package/
  19-DEX verification and wireless update install passed.
- Opened Feature Guide through Help & About and verified all 12 audited topics
  across the scrollable page. Left the guide open near Detailed reviews.
- This installed candidate also contains the simplified two-bullet latest notes.
- Evidence: `OG APKs/Letterboxd/2026-12-26_231900-feature-guide-audit/`.
- The existing What's New approval gate remains pending. No push was performed.

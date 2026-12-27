# Versioned What's New

## User's release-note policy
Show the current update plus four previous Stable/Dev versions, newest first, in
one scrollable in-app history. Each entry contains only changes since the preceding
published version. Keep the full archive linked on GitHub. This supersedes the
previous cumulative-since-stable rule for Letterboxd. Text approval is still required
before pushing to dev.

## Tasks
1. Add canonical `patches/src/main/resources/morphe/whats-new.json` with a pending
   Detailed reviews entry and the four immediately preceding published versions.
   Audit historical deltas against tags, not cumulative release prose. Add asset
   copying to ModSettingsPatch.kt. Dependencies: existing core resource patch.
2. Add settings/UpdateHistory.java and update ModWelcome.java to read the local
   asset, format version headings, show at most five entries, and retain one shared
   Mods instruction/footer. Keep ModDialog's existing scroll container and button.
3. Update `.github/scripts/generate_release_notes.py` and `.releaserc`: generate
   only the current entry, stamp CI's actual version before Gradle builds, and
   commit the stamped history with the normal release metadata. Add validation
   for unique versions, entry boundaries, and the predecessor chain.
4. Update AGENTS.md, release guidance, and the user's persistent preference note
   so future updates use five-entry history and per-version deltas.
5. Verify Python release-note tests, Android UpdateHistory model tests,
   `./gradlew buildAndroid`, `git diff --check`, patch/sign/install once, and open
   What's New on the phone. Scroll to older entries and confirm Got it and the
   archive link remain reachable. Present the exact pending entry for approval.

## Historical evidence
GitHub release metadata is cached in `build/release-review/github-releases.json`.
Tag-to-tag audit: `build/release-review/history-audit.json`.
- 3.2.0 vs 3.2.0-dev.6: stable promotion; no new runtime feature changes.
- 3.2.0-dev.6 vs dev.5: consolidate small patches into Mods, new settings switches,
  shorter descriptions and the IMDb film details name.
- 3.2.0-dev.5 vs dev.4: Letterboxd 3.6.15 support.
- 3.2.0-dev.4 vs dev.3: ordering film sections/detail tabs and independent ratings.

## Verification completed
- Six Python regressions passed, including current-entry-only publishing, malformed
  history rejection, version stamping/idempotency, stable promotion predecessor,
  and executing the configured prepare command with a checked Gradle fixture.
- Android model checks passed using the real org.json implementation: five-version
  headings, runtime cap, preview flag, shared instructions, and invalid input.
- BuildAndroid, diff checks, all 13 patches, clone/signature/19-DEX checks, and
  wireless update install of Letterboxd Test 3.6.15 (529) passed.
- The patched and signed APKs contain the exact five-entry history asset.
- On the phone, inspected top and bottom screenshots, scrolled older headings and
  the archive link into view, checked the fixed Got it button, dismissed/restarted
  to verify the once-per-version marker, and reopened the history through Help &
  About. The history was left open for user approval.
- Evidence: `OG APKs/Letterboxd/2026-12-26_230346-versioned-whats-new-preview/`.
- Approval of the exact current entry remains pending; nothing has been pushed.

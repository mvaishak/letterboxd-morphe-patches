# Detailed reviews dev release

## Baseline and scope
- Latest eligible stable release from paginated GitHub metadata: release ID 495587622,
  tag v3.2.0, published 2026-12-24T03:48:01Z, draft=false, prerelease=false.
- Resolved stable commit: bb59c86dd83ee3f3f785de7a2ee6d22fbb79877f.
- Feature candidate before notes: 6bed995. Stable is an ancestor of the candidate.
- The only available user-facing change since stable is Detailed reviews: optional
  word/sentence/Both filtering for film and member review lists, native Filters and
  Mods entry points, immediate save/refresh, and backup/reset integration.
- Dependency-only updates and reverted packaging optimizations are excluded.
- No releases after v3.2.0 were found in the paginated metadata at draft preparation.

## In-app notes and validation
- Change `extensions/extension/src/main/java/app/template/extension/settings/ModWelcome.java`:
  replace BODY with the cumulative Detailed reviews notes and increment BUILD 24 → 25.
  Preserve permanent Mods instructions and the general releases footer/link.
- Verify with `./gradlew buildAndroid`, `git diff --check`, and
  `python3 .github/scripts/generate_release_notes.py 3.3.0-dev.1 v3.2.0`.
  The version is a preview until semantic-release computes the release.
- Metadata and note previews are recorded under `build/release-review/`.

## Push gate
- The user reviewed the installed Test build and said it looks good.
- Present the exact final What's New text, including instructions and footer.
- Do not push until the user explicitly approves that text.
- Immediately before pushing, recheck live dev, release metadata, the complete diff,
  and generated notes. If the stable baseline changes, regenerate for approval.
- Use the existing dev release workflow; generated release files belong to CI.

## Prepared for approval
- BUILD 25 compiles successfully and diff checks pass.
- The generated release-note preview matches the in-app body and required footer.
- Four bullets cover the new filter, both entry points, pagination, and settings.
- Exact What's New preview: `build/release-review/whats-new-preview.md`.
- Push remains pending explicit approval of this wording.

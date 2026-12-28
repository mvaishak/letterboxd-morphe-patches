# Detailed reviews release draft

The original single-update draft was replaced by the user's explicit versioned
history preference. See `versioned-whats-new.md` and AGENTS.md for the active policy.

- Latest published predecessor at preparation: v3.2.0, release ID 495587622,
  published 2026-12-24T03:48:01Z, commit bb59c86dd83ee3f3f785de7a2ee6d22fbb79877f.
- The current delta includes Detailed reviews and the new five-version history.
- Notes live in `patches/src/main/resources/morphe/whats-new.json`.
- Validate current notes with `python3 .github/scripts/generate_release_notes.py 3.3.0-dev.1`.
- Preview the dialog with `python3 .github/scripts/generate_release_notes.py --history-preview`.
- The installed Detailed reviews feature was reviewed by the user as looking good.
- Exact What's New approval is still pending. Do not push until it arrives, then
  recheck live dev and release metadata, verify the full diff, and use the existing
  release workflow. Generated release files remain CI-owned.

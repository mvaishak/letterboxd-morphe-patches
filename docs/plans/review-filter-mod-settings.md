# Detailed review filter in Mods

1. Add a Detailed reviews only action under the existing Ratings & Spoilers section in `settings/ModSettingsView.java`, gated by the optional
   patch. It launches `reviews/ReviewFilterSettingsActivity.java`, a native-themed
   AppCompat host for the existing ReviewFilterPage and navigation graph.
   Dependencies: existing fragment/navigation/AppCompat libraries and shared Prefs.
   `extensions/extension/build.gradle.kts` also needs the compile-only Kotlin
   serialization core API to resolve NavGraph overloads; no serializer is bundled.
   Adapt ReviewFilterPage Back to finish the host when its graph cannot pop.
2. Register the host activity in `DetailedReviewsPatch.kt` using FilterActivity's
   native manifest configuration. Keep the review-list entry unchanged. Update
   `docs/detailed-reviews.md` with the second entry point.
3. Verify `./gradlew buildAndroid` and `git diff --check`, build/sign/install the
   same 13-patch 3.6.15 Test package, and exercise the actual Mods row, Save/Back,
   shared values through review Filters, and restoration after background process
   death. Retain the initial Off/sentence-count/3 preferences observed in this run and record local evidence.

## Verified
- Final entry is in the existing Ratings & Spoilers section; no Reviews header.
- Build, all 13 patch applications, clone/signature/19-DEX checks, and update install passed.
- Mods opens the shared native page. Save returns to Mods, Back cancels drafts,
  and review-list Filters sees the same saved values.
- Fixed duplicate status-bar padding found in the first device candidate; final
  toolbar bounds match the native review Filters page.
- A Both/75 unsaved draft survived actual background process death (PID absent
  after `am kill --user current`) and resuming through Recents. Cancel restored
  the initial Off/sentence-count/3 values. Mods was left open at the new entry.
- Final evidence: `OG APKs/Letterboxd/2026-12-26_222351-review-filter-ratings-section/`.

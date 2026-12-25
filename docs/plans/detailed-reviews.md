# Detailed reviews only

1. Add `reviews/ReviewFilterRules.java` and its host test. Local word/sentence
   thresholds, defaults 50 words / 3 sentences, both means AND. Unknown or
   truncated content stays visible. Verify with the documented javac/java command.
2. Add `reviews/ReviewFilter.java` and `ReviewFilterDialog.java`, plus a settings
   entry in `settings/ModSettingsView.java` and backup keys in `ConfigTransfer.java`.
   Reuse the native Material dialog and the existing settings row. Controls also
   stay available on an empty review list. Depends on step 1.
3. Add `DetailedReviewsPatch.kt` for the full film and member review lists. Filter
   list snapshots before binding, preserve model wrappers and server order, retain
   original loader state, and lazily request more pages with a bounded budget.
   Toggle and edit criteria in place, without restart. Depends on step 2.
4. Run `./gradlew buildAndroid`, host tests, and apply the new patch together with
   Mod settings to stock 3.6.14. Record output under a timestamped local directory.
   Review the diff for dropped data, boundary errors, and unsupported assumptions.
   No phone is currently connected; report device verification as pending.

The initial integration targets full lists (including popular reviews for a
film), rather than short embedded film-page previews, activity feeds, or the
mixed home Reviews dashboard. Those use separate models/loaders. No external API
or AI classifier is added.

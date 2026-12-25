# Detailed reviews only

1. Add `reviews/ReviewFilterRules.java` and its host test. Local word/sentence
   thresholds, defaults 50 words / 3 sentences, both means AND. Unknown or
   truncated content stays visible. Verify with the documented javac/java command.
2. Add `reviews/ReviewFilter.java` and `ReviewFilterDialog.java`, plus backup keys
   in `settings/ConfigTransfer.java`. Put the control in the native review Filters
   screen using `item_text_row`, opening a native Material dialog. No Mods entry
   or permanent extra button above review content. Depends on step 1.
3. Add `DetailedReviewsPatch.kt` for the full film and member review lists. Filter
   list snapshots before binding, preserve model wrappers and server order, retain
   original loader state, and lazily request more pages with a bounded budget.
   Toggle and edit criteria in place, without restart. Depends on step 2.
4. Run `./gradlew buildAndroid`, host tests, and apply the new patch together with
   Letterboxd Mods to stock 3.6.14 and 3.6.15. Record output under a timestamped local directory.
   Review the diff for dropped data, boundary errors, and unsupported assumptions.
   Install the 3.6.15 candidate over Letterboxd Test through wireless ADB and
   verify the review Filters entry, modal, live filtering, and empty-result recovery.

The initial integration targets full lists (including popular reviews for a
film), rather than short embedded film-page previews, activity feeds, or the
mixed home Reviews dashboard. Those use separate models/loaders. No external API
or AI classifier is added.

The authoritative implementation is on `feature/detailed-reviews` in
`local-runs/letterboxd-review-filter`, based on current dev (`1ce3407`). The earlier
dirty checkout was preserved, and temporary feature edits there were removed.

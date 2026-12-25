# Detailed reviews only

Select the optional **Detailed reviews only** patch. Open a film's full Reviews
list, tap the existing **Filter** icon, then **Detailed reviews only**. Member
review lists use the same control in their native Filters screen. There is no
Mods settings entry.

The filter defaults to off. Enable it and choose:

- **Minimum word count:** 50 words by default.
- **Minimum sentence count:** 3 sentences by default.
- **Both:** the review must meet both thresholds.

Apply updates the loaded lists immediately. Turning it off restores the original
loaded rows in their original order. This is a length heuristic, not a measure
of review quality. Word counting recognises Unicode letters/numbers and keeps
apostrophes and hyphens inside words; languages without word spacing are better
suited to the sentence option. Sentence boundaries use Java/Android BreakIterator.

Only UI snapshots are filtered. Letterboxd keeps its original items, sorting,
cursor, loading/error rows, and retry handling. Truncated or unavailable review
text and unknown model rows remain visible. No extra detail request, external
service, translation, or AI classification is needed to evaluate a review.

When fewer than five matching reviews are loaded, or a later page adds no
matches, the filter requests additional pages through the native loader. It
pauses after five consecutive requests without new matches and offers **Load
more reviews**. Errors stop automatic requests. The native Filter icon remains
available on empty results so users can relax or disable the filter.

The native Filters entry inflates `item_text_row` and uses its existing labels,
chevron, touch target, and theme. Its child dialog uses
`ThemeOverlay.Letterboxd.MaterialAlertDialog` in a host Material context.

Scope: full film and member review lists on Letterboxd 3.6.14 and 3.6.15. Embedded
film previews, activity feeds, and the mixed home Reviews dashboard are unchanged.
Settings are included in Mods backup/reset.

## Checks

```sh
./gradlew buildAndroid
test_classes=$(mktemp -d /tmp/review-filter-tests.XXXXXX)
javac -d "$test_classes" \
  extensions/extension/src/main/java/app/template/extension/reviews/ReviewFilterRules.java \
  extensions/extension/src/main/java/app/template/extension/reviews/ReviewPageBudget.java \
  extensions/extension/src/testHost/java/app/template/extension/reviews/ReviewFilterRulesTest.java
java -cp "$test_classes" app.template.extension.reviews.ReviewFilterRulesTest
```

The host checks cover inclusive thresholds, AND semantics, punctuation/Unicode,
unavailable/truncated text, malformed preferences, bounded top-ups, loading-row
removal, and filtered pages after the first screen.

Device verification on Pixel 10a, Letterboxd Test 3.6.15 (529): opened The Matrix's
full Reviews list, the native Filters screen, and the new modal; applied Off and
returned to the original list without restarting. Verified the normal review
screen has no added permanent filter row. Restored the initial Off preference
and left the modal open. An earlier candidate's FilterFragment hook reused a
stock binding register and failed verification; the final hook captures the
original View at entry and defers attachment until the host finishes setup.

Both 3.6.14 and 3.6.15 patch applications completed with no failed patches.
The final 3.6.15 candidate uses the previous 13-patch selection (including this
addition), the established test package/signer, and an update install retaining
app data. Broader theme/accessibility coverage and live sentence/both-mode,
member-list, network-error and exhausted-pagination scenarios remain unverified
on the phone; their length and pagination rules have host coverage.

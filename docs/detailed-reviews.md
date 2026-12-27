# Detailed reviews only

Select the optional **Detailed reviews only** patch. Open a film's full Reviews
list, tap the existing **Filter** icon, then **Detailed reviews only**. Member
review lists use the same control in their native Filters screen. You can also
open the same controls from
**Mods → Ratings & Spoilers → Detailed reviews only**. Both entry points share the same
saved settings. Selecting the row opens a full native filter page. The
toolbar's Save checkmark applies the draft and returns to the parent screen.
Toolbar Back or system Back cancels it. Unsaved values survive page recreation.

The filter defaults to off. Enable it and choose:

- **Minimum word count:** 50 words by default.
- **Minimum sentence count:** 3 sentences by default.
- **Both:** the review must meet both thresholds.

Save updates the loaded lists immediately. Turning it off restores the original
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
chevron, touch target, and theme. The child page inflates `fragment_filter`, the
native toolbar and Save menu, `item_text_switcher_row`, `item_check_row`, headers,
and host-styled Material text fields. It inherits the filter activity's theme
and native slide animations, respecting disabled animations. Its destination is
registered before the filter graph is installed so restored navigation can find
it after process recreation.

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

The filter integration captures the original View at entry and defers attaching
the parent row until the host finishes setup. FilterFragment reuses its View
parameter register for a binding object, so injecting a View call at its return
would cause an Android verifier failure.

Both 3.6.14 and 3.6.15 patch applications completed with no failed patches.
The final 3.6.15 candidate uses the previous 13-patch selection (including this
addition), the established test package/signer, and an update install retaining
app data.

Native-page verification on Pixel 10a, Letterboxd Test 3.6.15 (529): opened the
page through The Matrix → Reviews → Filter → Detailed reviews only. Confirmed
the active OLED/accent theme, native toolbar, switch, checkmark selection rows,
and text field. Changed the switch and method, pressed system Back, and verified
both draft edits were discarded. Saved a switch change with the toolbar
checkmark, reopened the page, and verified persistence. Restored the original
Off / word-count settings and left the page open.

The first incremental-install launch stalled in Android's DEX loader before
application code. A normal streamed update of the same APK succeeded and was
used for the checks above. Other themes, large text/TalkBack, process-death draft
restoration, live filtering with sentence/both thresholds, member lists, and
network-error/exhausted-pagination scenarios remain unverified on the phone.
Length and pagination rules have host coverage.

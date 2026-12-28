# Rename Detailed reviews

1. Rename the public patch, Mods entry, native filter entry, page title, toggle
   label and accessibility label to Detailed reviews. Files: DetailedReviewsPatch.kt,
   ModSettingsView.java, ReviewFilter.java, ReviewFilterPage.java. Update matching docs.
   Keep preference keys and implementation identifiers stable to preserve settings.
2. Verify `./gradlew buildAndroid`, `git diff --check`, and no old display name in
   source/docs. Rebuild the same 13-patch test selection using the renamed patch,
   sign/install the 3.6.15 Test package, and inspect both entry points on the phone.

## Verified
- Build and diff checks passed; the former display name has no matches in source/docs.
- The renamed Detailed reviews patch applied with the other 12 selected patches.
- Package, signer and 19 DEX checks passed; wireless update install succeeded.
- Verified the native review-list entry, page title, toggle/accessibility label,
  and Mods entry under Ratings & Spoilers on the installed Test build.
- Final evidence: `OG APKs/Letterboxd/2026-12-26_224043-detailed-reviews-rename/`.

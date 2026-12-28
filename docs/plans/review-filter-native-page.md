# Native review filter page

1. Add `reviews/ReviewFilterPage.java`, replacing `ReviewFilterDialog.java`.
   Inflate host `fragment_filter`, `item_text_switcher_row`, `item_check_row`,
   headers and host text fields. Use the native toolbar and Save menu. Drafts
   survive recreation; Back cancels. Verify through the installed review filter.
2. Update `ReviewFilter.java` to navigate to the page. Add compile-only Navigation
   Fragment in `extensions/extension/build.gradle.kts`. Update
   `DetailedReviewsPatch.kt` to register the destination before the native graph
   is installed, so navigation restoration can resolve it. Depends on step 1;
   prove with `./gradlew buildAndroid` and patch stock 3.6.14/3.6.15.
3. Build one candidate with the prior patch selection, package and signer;
   install with `adb install -r`. Check the real entry point, native styling,
   Save, Back cancellation, and saved-value restoration. Record evidence in the
   timestamped APK directory. Update `docs/detailed-reviews.md`.

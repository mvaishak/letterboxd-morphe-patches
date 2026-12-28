# Review filter switch colors

1. Update `extensions/extension/src/main/java/app/template/extension/reviews/ReviewFilterPage.java`
   to retain the native switch and track while using the existing Mods accent/contrast
   helpers for the enabled thumb and the themed secondary text color for Off.
   Dependencies: existing Appearance preferences, AccentPresets, SurfaceColors.
   Verify: `./gradlew buildAndroid` and `git diff --check`.
2. Rebuild the 13-patch Letterboxd Test 3.6.15 candidate with the established signer,
   install with wireless `adb install --no-incremental -r`, and check On/Off colors,
   row taps, Save/Back, and persistence. Keep the original On/sentences/3 settings.
   Record candidate and screenshots in the timestamped local run directory.

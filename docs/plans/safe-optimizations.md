# Safe optimizations, 3.6.15

1. Review filtering: update `reviews/ReviewFilter.java` and add bounded, pure
   snapshot/count memoization helpers and host fixtures. Off must bypass parsing;
   mutable snapshots, edits, criteria changes, pagination, and unknown rows must
   remain correct. Prove with host tests and `./gradlew buildAndroid`.
2. Layout/settings caching: update `settings/FilmSections.java` and
   `settings/HideSections.java`. Cache immutable parsed settings and resolved IDs
   by Resources; keep native async layout observers and editor state working.
   Depends on 1; verify host parsing fixtures, build, and the film page on device.
3. Coalesce concurrent requests in `watch/ExternalRatings.java` and
   `watch/JustWatch.java`, using a bounded-lifetime shared in-flight helper.
   Preserve existing TTLs, result order, retries, keys, and callback threads.
   Depends on 2; concurrency/error/retry host tests and build.
4. Dependency cleanup in `extensions/extension/build.gradle.kts`: exclude only
   redundant Kotlin runtime packaging after checking actual DEX references
   against stock APKs. Compare fresh extension and APK sizes. No broad shrinking.
   Depends on 3; fresh build, class-reference validation, original APK patching.
5. Resource deduplication: investigate the installed aapt2/library capabilities.
   Include only a transformation that preserves IDs, names, configurations,
   density metadata, decoded content, and ZIP readability. Otherwise document
   the concrete reason to defer it. Depends on 4; compare resource tables and
   every surviving/aliased payload, not just an APK size total.
6. Review the diff, preserve the existing patch selection/signer and rollback
   APK, patch stock 3.6.15 with the fresh bundle, install using a normal streamed
   `adb install --no-incremental -r`, and exercise reviews/film sections/native
   navigation. Record evidence and size comparisons in the candidate directory.

Do not change image quality, translations, cache freshness, animation fidelity,
preload behavior, alert schedules, release notes, or the native filter page UI.

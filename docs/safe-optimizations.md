# Safe optimization pass

Implemented in order on `feature/detailed-reviews` for the local 3.6.15 build:

1. **Review filtering:** Off returns the original list without HTML conversion,
   reflection, counting, or a result-list allocation. On reads criteria once,
   caches zero-argument methods by actual class, and memoizes counts with weak
   review/text ownership and a 2048-entry ceiling per live screen. A synchronous
   observer can reuse its filtered snapshot if row identities/order and criteria
   match. The cache is cleared at every observer entry; native immutable review
   models and copied adapter inputs make this safe. Edits, pagination, and
   criteria changes invalidate the appropriate data. Both retains its word-count
   short circuit. Unknown/truncated content, native loader state, sorting, and
   live changes are preserved.
2. **Film layout:** cache only the latest parsed preference strings and positive
   resource IDs scoped to Resources/package. Reads immediately see imports,
   resets, and saved edits without an invalidation listener. Editor-facing lists
   remain independently mutable. Native view lookup and async layout observers
   are retained, including missing-view/ID retries. Already sorted tabs do not
   allocate TabContent snapshots or recreate tabs.
3. **Requests:** coalesce overlapping MDBList requests by credential/film and
   JustWatch requests by existing catalog/offer keys. Each subscriber retains its
   callback executor. Completed results/errors leave the in-flight map; retries
   are fresh. Existing cache TTLs, worker counts, ordering and error messages
   remain intact. MDBList subscribers get independent result lists; connections
   and response streams close on failure as well as success.
4. **Dependencies:** exclude Kotlin stdlib from extension runtime packaging, but
   retain it on the compile classpath. The Java extension reuses native Kotlin.
   The resulting compile-only type references were checked against stock 3.5.4,
   3.5.6, 3.6.7, 3.6.9, 3.6.14 and 3.6.15, with no missing types. No broad R8
   shrinking or obfuscation is applied. The extension DEX dropped from about
   2.73 MiB before cleanup to 0.56 MiB, including the new optimization helpers.
5. **Resources:** a separate post-build packaging pass shares exact image bytes.
   Resource IDs/names, type and configuration chunks, string indices, density
   metadata, unrelated strings, and unmodified compressed ZIP streams are
   preserved. Direct file references and literal string values are excluded.
   aapt2 must confirm that the entire resource dump differs only by approved file
   aliases. The 3.6.15 candidate shares 83 image payloads (1,277,891 compressed
   bytes), then receives normal 16 KiB zip alignment and the established signer.

The resource optimization is an APK packaging step, not a runtime patch. The
`.mpp` contains steps 1–4. After producing an unsigned APK (and after any apktool
clone rebuild), run:

```sh
python3 tools/deduplicate_resources.py unsigned.apk shared.apk \
  --aapt2 "$ANDROID_HOME/build-tools/36.0.0/aapt2" --report resources.json
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -P 16 -f 4 shared.apk aligned.apk
# Sign aligned.apk with the existing package's signer before installation.
```

The tool refuses unsupported compact/sorted string-pool cases rather than
introduce resource lookup or compatibility tradeoffs. Its raw ZIP copier
preserves UTF-8 flags in both local and central headers, including on Python
3.15. It checks CRCs, raw compressed streams and image bytes before returning.
Every output requires zipalign and signing; the input is never overwritten.

Checks include review-rule equivalence over 2500 live owners, text/criteria and
snapshot invalidation, bounded caching, legacy section migration/reset/editor
isolation, 20 concurrent shared requests, failure/rejection retry, subscriber
isolation and callback threads. Packaging fixtures cover UTF-8/UTF-16 Unicode,
unchanged package bytes, direct-path protection, literal resource values,
signature metadata, ZIP flags, and refusal of unsafe lookup changes.

```sh
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/tests -v
python3 tools/check_host_dependencies.py patches/build/libs/patches-3.2.0.mpp \
  "../../OG APKs/"com.letterboxd.letterboxd_*.apkm
./gradlew buildAndroid
```

Translation client lifetime, artwork quality/resolution, IMDb preload behavior,
alert schedules, native filter UI, release notes, and cache freshness are not
changed in this pass. Cached counts are not cached review strings or HTML copies.
The initial candidate and the prior working APK are retained for rollback.

The signed 3.6.15 test APK is 107,209,550 bytes, compared with 109,138,451
bytes for the prior native-filter build: 1,928,901 bytes (1.84 MiB) smaller.
All 13 selected patches applied with zero failures. The final extension is
588,476 bytes with all 51 compile-only type references present in the six stock
hosts. Four Java host suites and five packaging tests passed. The final APK
passed ZIP CRC/header, 16 KiB alignment, signature, and 19-DEX preservation
checks, and installed successfully with app data retained over wireless ADB.
Initial launch probes ran behind the lock screen and are not performance
measurements. After unlocking, the Matrix film page, populated external ratings,
native review-filter page, save/reopen, Off/On list refresh, and Cast-to-Crew
navigation passed targeted device checks on the final APK. The original enabled
three-sentence preference was restored. Live provider fetches and broader
performance testing remain for the user's testing.

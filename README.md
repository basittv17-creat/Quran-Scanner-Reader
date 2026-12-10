# Quran Scan Reader — Native Android development source

## Network access and offline behavior — audited 8 December 2026

The Android manifest already includes exactly one `android.permission.INTERNET` permission. No extra runtime permission prompt is needed for this normal Android permission. The app uses HTTPS for the following in-app network features:

- **Ayah text check:** the selected surah/ayah number is requested from Al Quran Cloud. The locally scanned image and OCR text are not sent; the remote ayah is compared in memory with the bundled Tanzil text.
- **Optional advanced OCR models (2.0):** after explicit Settings consent, a weak local match may download an official pinned Arabic or Urdu tessdata_best model. Only the model URL and normal connection metadata reach GitHub; the scan stays local. Saved models are usable offline. Exact font identity is not established by OCR script hints.
- **Recitation audio:** the selected ayah can be streamed/downloaded from the configured Al Quran Cloud CDN and saved in app-private storage for later offline playback. Quran.com is opened externally only when the user taps its link.

Camera capture, gallery processing, OCR, and the bundled 6,236-ayah Quran corpus stay on the device. A failed or unavailable network check does not disable local Quran matching or previously saved audio. Cleartext HTTP traffic is disabled in the manifest; the online clients use HTTPS with bounded timeouts and response validation. A separate `ACCESS_NETWORK_STATE` permission is not required to make these requests.

See [the full network-access audit](docs/NETWORK_ACCESS_AUDIT_2026-12-08.md). Physical-device checks with Wi-Fi/mobile data and airplane mode are still required; source validation alone cannot prove that a particular phone or network can reach the providers.

## Supplemental Arabic-script OCR

The Arabic baseline remains unchanged. Weak scans can additionally use the official
Tesseract Arabic-script and Urdu models, with Urdu tried first in the Indo-Pak profile.
Manual scans and gallery get at most two extra passes; automatic camera scanning gets
at most one. Android builds pin and verify both upstream models, then bundle them for
offline use (roughly 10.7 MB of uncompressed model assets). No scan is uploaded.
The additional models can offer review candidates or flag conflicting full-ayah matches;
they cannot trigger automatic recitation on their own. This broadens script coverage,
not a claim of every font or real-page accuracy. Printed Indo-Pak and Madani phone tests
remain separate acceptance gates.

## Default reciter update — 1 December 2026

The default online and cached reciter is Abdul Basit Abdus Samad (Murattal, 192 kbps). Settings also offers his 64 kbps edition and Mishary Rashid Alafasy (128 kbps). Each edition has a separate cache identity; existing Alafasy files retain their filenames. Full-ayah playback uses the selected reciter, while an explicit local-pack button and matching imported timing functions remain available. Source: [Al Quran Cloud CDN](https://alquran.cloud/cdn), [actual edition list](https://cdn.islamic.network/quran/info/by-ayah/info.txt), [EveryAyah](https://everyayah.com/recitations_ayat.html). Only Al Quran Cloud is connected for streaming; other providers require independent rights and endpoint review. [Terms](https://alquran.cloud/terms-and-conditions) permit personal/educational streaming and downloading; commercial rights are not certified. Device playback and listening review remain pending. Earlier Alafasy-default descriptions below are historical.

## Unified Quran word matching — 30 November 2026

[PR #5](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/5) merged into main as `c2272ff4910cbe5fd9f1e6db156c1869f64c3432`. The scanner now returns up to eight ranked review candidates for a single Arabic word or a contiguous partial phrase. It preserves word positions, highlights the matched range in the canonical ayah, and never auto-plays an ambiguous one-word match. Scan a longer phrase when a common word produces several possible ayat.

The reader retains full Mishary Alafasy ayah streaming with first-play private caching for offline replay. Matched-word segment playback is exposed only when a matching local audio pack and reviewed word timings exist; otherwise the full ayah remains available. A bounded Al Quran Cloud Uthmani text check compares the selected ayah online without uploading the scan image or OCR text, and a Quran.com deep link opens the selected reference. See [unified matching and online verification](docs/UNIFIED_AYAH_MATCHING_AND_ONLINE_VERIFICATION.md).

PR #5's final source validation [46486262228](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/46486262228) passed Android compilation/resources, **92 JVM tests**, and lint (**0 errors / 27 warnings**). This was a source-only run and intentionally produced no APK/AAB. The separate main-branch packaging workflow builds two independent ZIP artifacts.

**Accuracy boundary:** the bundled generic Arabic Tesseract model does not guarantee every font, Nastaliq/Indo-Pak print, Madani edition, harakat, or camera condition. Single-word results may be ambiguous. Real Mushaf benchmark data and physical Android-device QA are still required. Quran Foundation's authenticated Content API is not embedded in the APK; its client secret requires a backend. This build uses Al Quran Cloud's public ayah text endpoint and a Quran.com browser link.


## Current recitation update — 29 November 2026

[Pull Request #3](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/3) adds first-play Mishary Alafasy streaming with a background per-ayah download into private phone storage. Once a complete ayah is cached, later playback uses the local MP3 without internet. Only audio uses the network; camera, gallery OCR and Quran matching stay on-device. PR #3 is merged into main as [8f8d3ed](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/8f8d3ed9c5b01489f6df9e413c021230251fb886). Source-only Actions [46242730484](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/46242730484) passed: Android compile/resources, 72 JVM tests, 22 OCR metric tests, lint 0 errors / 28 warnings, and no APK/AAB artifacts. Physical-device and independent recitation review remain pending.

## Previous scan and page-recognition checkpoint — 22 November 2026

Source-only main: [`e7ab8b6`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/e7ab8b661d06f8d469b8722950f99618b895348e); [Actions 45021739029](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/45021739029) **success**. The log reports **72 JVM tests** (including five new full-page matcher tests), **22 Python OCR metric tests**, Kotlin compile/resources, 6,236 Quran verse/source digest checks, **lint 0 errors / 14 warnings** and **no APK/AAB generated in this final run**.

Gallery images/screenshots start offline full-image OCR after selection, and users can crop/retry. Live/gallery scan flows match complete canonical verses and show candidate references. A unique full-ayah match can autoplay Mishary Alafasy; ambiguous word/partial matches wait for the user to choose. First play streams and saves the ayah locally for offline replay. See [user-approved product workflow](docs/AUTOMATIC_QURAN_SCAN_REQUIREMENTS_2026-11-22.md).

**Not yet a complete or hardware-validated Quran scanner:** generic Arabic OCR still lacks independent accuracy benchmarks on Pakistani 15-line and Madani real printed pages; no licensed full-reciter pack or human-reviewed word timings are bundled; scholarly review, actual-device rendering, audio and camera QA remain outstanding. Earlier runs inherited a repository workflow that built APK artifacts; the workflow and source policy were restored to **no packaging** in `e7ab8b6`. The final run had zero artifacts. Do not treat source CI as a guarantee of correct recognition or recitation.



## Android package status

The `source-validation.yml` workflow remains source-only: it compiles Kotlin, processes Android resources, runs JVM tests and lint, and deliberately does not create APK/AAB files. The separate `android-package-artifacts.yml` workflow builds a debug APK and a release AAB, then uploads them as two independent ZIP artifacts. The APK is debug-signed for testing; the AAB is unsigned until the owner's private release key is configured. See [Android package artifacts](docs/ANDROID_PACKAGE_ARTIFACTS.md). Physical-device installation and audio tests remain separate QA gates.

The reader displays the canonical Tanzil ayah and surah/ayah reference. A unique full-ayah match can start the Alafasy recitation immediately; first playback streams and saves the audio privately, and later plays use the saved file offline. Ambiguous single-word or partial matches require the user to choose a candidate. See [external assets and device QA](docs/EXTERNAL_ASSETS_AND_QA.md).

Narrow camera or gallery crops receive an enlarged, padded OCR pass. A close short-line match can offer a full canonical ayah for review. Autoplay still requires a unique full-text match.

For mixed-language images, the scanner searches the Arabic-script portions for contiguous matches in the Quran. It shows candidate surah, ayah and word positions, highlights the matched words in the canonical text, and plays the selected range after confirmation when matching local audio and word timings are installed.


## Audio pack builder hardening — verified 19 November 2026

[PR #2](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/2) was merged as [`f197db1`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/f197db1a16ac518613958d7104004aa749d556b8). [GitHub Actions 44580417501](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44580417501) completed **success** on the merged `main` commit: 64 JVM tests (zero failures/errors/skips), 22 Python OCR metric tests, Android Kotlin/resources compilation and source policy passed; Android lint reported **0 errors / 13 warnings**; the CI confirmed **no APK/AAB generated**.

The user-supplied offline audio pack builder now enforces attribution control-character, filename, verse-range and byte-size validation even with Python `-O`, with synthetic regression checks. The original Tanzil corpus, app audio and word timestamps were not changed. Real Pakistani/Madani photo OCR benchmarks, reciter/redistribution rights, reviewed word timings, independent scholarly review and physical Android-device QA remain unresolved. Source-only PR snapshot is a separate checkpoint, not a release-certified app.


See [the current development handoff](docs/NEXT_STEPS.md) for source checkpoints, Actions evidence, and remaining device/asset gates.

**بِسْمِ اللّٰهِ الرَّحْمَٰنِ الرَّحِيمِ**

This Android Studio **source** project is not yet certified for every printed Quran font or physical-device condition. Camera/gallery OCR and primary Quran matching remain on-device; optional online ayah verification sends only a numeric verse reference to Al Quran Cloud, and first-play ayah audio streams then caches privately for offline replay. Quran.com opens as an external reference.

## Current verified continuation - 19 November 2026

Latest application source: `e53b8a2aa4547d58605d38178bd1174800d727c0`; [Actions 44506883081](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44506883081) completed/success. **20 JVM tests, zero failures/errors/skips; lint 0 errors / 46 warnings**. The existing Phase 7 audio-format validator now also runs in the combined CI gate. No tests were disabled and no APK/AAB was generated.

New source checkpoints bound camera JPEG allocation before decoding; scroll candidate reviews; recover interrupted audio/timing activation; persist recitation mode and selected verse/word without auto-play; require fresh printed-verse comparison; move local-data reads off the UI thread; retain/select up to eight audio packs and remove inactive packs. Legacy recordings are retained. Word timelines remain bound to exact audio/text hashes and must fit the prepared recording duration.

These are source and CI results, not device certification. Real-page OCR benchmarks, authentic permitted recordings, reviewed timings and scholarly/rendering review remain external gates. Live camera crop mapping, calibrated quality guidance, full localization/accessibility, other-screen state restoration, dependency-byte verification and broader storage/performance QA remain implementation work. See [current handoff](docs/DEVELOPMENT_HANDOFF_2026-11-19.md). Older sections below retain historical checkpoint evidence.

## Current scope

- Kotlin Android Native app, AndroidX splash, green/gold screens, sidebar, persisted settings and a restricted offline WebView style preview.
- Gallery and CameraX frame sampling (Phase 5/6 source), Arabic `tessdata_fast`
  offline OCR model. This model has not been trained/tested for every Pakistani/
  Madani Quran printing and cannot validate harakat precisely.
- Local offline candidate matching is fail-closed when Quran corpus is missing.
- Phase 7/9: first-play Mishary Alafasy ayah streaming, background download, private SHA-256 cache and local `MediaPlayer` playback.
- **Phase 8:** user-supplied verified-on-device word-timing ZIP import;
  verse text/audio SHA binding, strict timing validation, highlight current word
  without modifying Arabic text, previous/next word and play a selected word
  segment of the ayah recording. See `docs/PHASE8_WORD_TIMING_FORMAT.md`.
- No cloud OCR or image upload. Runtime HTTPS is used for documented text/verification, audio and optional pinned OCR model downloads. Gradle also needs developer-computer network access during build sync.

## Hard blockers before a useful / reliable Quran scanner can be released

1. The complete 6,236-verse Tanzil Uthmani v1.1 publisher snapshot is bundled,
   with untouched source, license notice, SHA-256 and exact round-trip validation.
   Independent scholarly review and physical-device rendering QA remain outstanding.
2. No MP3 files are bundled. Ayah audio is streamed and cached from Al Quran Cloud; its terms cover personal/educational use. Written permission is still needed before monetized/commercial distribution.
3. No licensed human-reviewed word timing data are included. Use the new pack
   builder with approved timestamp and matching exact audio files.
4. Android Kotlin compilation and resources passed in GitHub Actions. Comprehensive OCR
   accuracy tests on Pakistani 15-line / Madani printings, emulator and physical-phone testing remain outstanding.
5. Visual UI, diacritic quality control, accessibility, memory/latency profiling,
   privacy review and final release packaging all need additional work.

## Build / verification

Android Studio recommended; JDK 17; Android SDK 36; minSdk 24 (Android 7+);
AGP 8.7.3; Kotlin 2.0.21; CameraX 1.4.2; Tesseract4Android 4.9.0.
**No Gradle wrapper included**; GitHub Actions provisions Gradle 8.10.2. The current workflow is source-only and intentionally does not package APK/AAB.

Pure-code checks (require Python 3, `kotlinc`, Java):

```bash
python3 tools/verify_phase8.py
```

Important: checks do **not** establish correct Quran text, Quran recitation,
Arabic OCR, word timing, or a successful Android build.

## Project files

- Native UI: `app/src/main/java/com/awasigogera/quranscan/reader/*.kt`
- Offline OCR: `app/src/main/java/com/awasigogera/quranscan/reader/ocr/`
- Canonical Quran structure and matching: `.../core/`
- Offline audio and timing: `.../audio/`
- Offline design preview: `app/src/main/assets/preview.html` (WebView displays
  visual design only, not camera or audio)
- Previous milestones: `docs/PHASE5_URDU.md`, `docs/PHASE6_URDU.md`, `docs/PHASE7_URDU.md`
- New timing format: `docs/PHASE8_WORD_TIMING_FORMAT.md`, `docs/PHASE8_URDU.md`
- Tanzil text licensing: `app/src/main/assets/quran/SOURCE_AND_LICENSE.txt`

## Sources and rights

Tanzil Quran Text (Uthmani, v1.1), © Tanzil Project, CC BY 3.0: https://tanzil.net/docs/Text_License
(complete publisher snapshot bundled). Tesseract4Android + Arabic tessdata_fast (Apache-2.0),
attribution in `docs/APACHE-2.0.txt` and `assets/tessdata/DEBIAN_SOURCE_AND_LICENSE.txt`.
Any audio/word timing pack is user supplied: its metadata and checksums do NOT
independently establish authenticity, tajweed accuracy, licensing, or timings.


## Phase 9 history: source-only CI

Native green/gold home actions updated and GitHub Actions workflow added in
`.github/workflows/source-validation.yml`. The workflow only runs Python checks,
Kotlin compilation and Android resource processing; **never assemble APK, bundle
AAB, sign, or publish**. The repository is connected and main is updated using the GitHub connection. Historical milestone notes are retained for context.

## Current audit — 19 November 2026

GitHub repository is connected. The previous Actions run failed on missing View / QuranVerseCounts imports and incorrect ScrollView property names; these are corrected. The next Actions result is the authority for Android compilation. No APK/AAB commands are authorized. The complete publisher Quran snapshot is now bundled; audio/timing assets remain absent. See `PROGRESS_REPORT.md` for the current phase assessment.

## Canonical text provenance

Downloaded twice from the Tanzil HTTPS publisher endpoint on 2026-11-19; both responses were byte-identical. Original source and complete copyright block are retained in assets/quran. `python3 tools/verify_corpus_provenance.py` checks 114 surahs, 6,236 references, source/output SHA-256 and exact Arabic equality including every mark. These checks do not replace independent scholarly review. Tanzil permits verbatim redistribution with attribution; see https://tanzil.net/docs/Text_License. No publisher-signed checksum was available.

## Expanded verification and UI

CI now runs source/dependency version policy, publisher corpus provenance, Python/pure Kotlin checks, `:app:compileDebugKotlin`, `:app:processDebugResources`, `:app:testDebugUnitTest`, and `:app:lintDebug`. No packaging tasks are used. Seven JVM safety tests cover ambiguous/incomplete matches, invalid references, frame throttling, timing boundaries/digests and unsafe audio manifests. Gallery decoding runs off the main thread with EXIF orientation handling. The canonical corpus is immutable and cached once per process. These improvements require Android device QA; consult `docs/EXTERNAL_ASSETS_AND_QA.md`.

## Latest source delivery

The full quality run [44465501620](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44465501620) passed compilation, resources, seven JVM tests (zero failed/skipped), Python checks and lint (zero errors, 43 warnings). Final small security/UI refinements are checked by the following Actions run. The original 59 source files are retained. See [PROGRESS_REPORT.md](PROGRESS_REPORT.md) for each phase, commit/run links, resolved failures, exact text digests and external asset/device blockers. **This remains an incomplete development source delivery.**

Final source validation: [44466055230](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44466055230), commit `db655274d5d3a3b53c257e580d791a81a88d5986`: success, seven tests with zero failures/errors/skips, lint zero errors and 36 warnings, all source/Python checks passed, no APK/AAB. Subsequent report-only changes leave application source unchanged.

## Camera and native UI continuation

Camera focus/metering, bounded exposure controls, persisted auto-pause, foreground recovery and stale-session rejection now have compile-only CI evidence (runs 44481527823 and 44481771624). Native Help/Exit, Settings privacy/storage guidance, safe system/keyboard insets and gallery callback navigation guards are the next source checkpoint. See PROGRESS_REPORT.md for exact tested commits, backup hashes and remaining manual gates. The reticle is still a guide for full-frame OCR; real Mushaf OCR accuracy and device behavior remain unverified.

Gallery now offers drag-to-crop before offline OCR, with a full-image fallback. Crop geometry is covered by a ninth JVM safety test; run 44482560224 passed. Final constructor/model-extraction/still-resolution refinements have a separate following CI run. Detailed remaining implementation tasks and external QA gates are tracked in docs/DEVELOPMENT_HANDOFF_2026-11-19.md. No APK/AAB has been produced.

Latest observed application-source validation: commit `5e5506695b8876e4c76ae13d6eb9c26e22d0015a`, [Actions 44482901626](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44482901626), completed/success: nine JVM tests, zero failures/errors/skips, lint zero errors / 39 warnings, all Python/Kotlin/resources/source gates passed, no APK/AAB. The following report-only checkpoint changes no application source. This remains a partial development delivery with explicit implementation and external QA gates in docs/DEVELOPMENT_HANDOFF_2026-11-19.md.

## Release version 2.0

Version name 2.0 and integer code 20 are fixed for ordinary CI rebuilds. Check Play Console before a distinct upload. Weak OCR receives a bounded additional retry window and optional consent-based high-accuracy model downloads. Real Mushaf and physical-device accuracy tests remain required.

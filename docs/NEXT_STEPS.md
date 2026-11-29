# Quran Scanner Reader | Development handoff

29 November 2026, Asia/Karachi. Source-only Android work continues in the existing repository.

## Latest merged recitation feature

PR #3 merged to main as commit 8f8d3ed. [Source-only Actions 46242730484](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/46242730484) passed: Kotlin compile/resources, 72 Android JVM tests, 22 Python OCR metric tests, pure Kotlin ayah-number/URL checks, lint 0 errors / 28 warnings, and no APK/AAB artifacts. The first-play Mishary Alafasy stream and per-ayah private cache are source-validated; physical-device playback, airplane-mode replay, independent recitation listening review and commercial rights remain pending.

| Checkpoint | Source commit | GitHub Actions | Evidence |
|---|---|---|---|
| Audited baseline | `04b39b5` | [44507426141](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44507426141) | 20 JVM tests, lint 0 errors / 46 warnings |
| Selectable live crop, localized resources, OCR guidance | `840f79a` | [44512771258](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44512771258) | 26 tests, lint 0 / 47 |
| Gallery restoration and loading | `26a2fcd` | [44513012884](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513012884) | 26 tests, lint 0 / 48 |
| Stale import recovery | `80e0003` | [44513191090](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513191090) | 27 tests, lint 0 / 48 |
| Recording hash before playback | `bf31ddd` | [44513413555](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513413555) | 28 tests, lint 0 / 45 |
| Ayah and OCR comparison | `b7a89c9` | [44513603101](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513603101) | 28 tests, lint 0 / 45 |
| Home and sidebar localization | `eaf7175` | [44513752561](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513752561) | 28 tests, lint 0 / 43 |
| Pin Actions to upstream commits | `0df7b88` | [44513820327](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44513820327) | 28 tests, lint 0 / 43 |
| OCR metrics by script and configuration | `0227080` | [44514029889](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44514029889) | 28 JVM tests, 7 Python metric tests, lint 0 / 43 |
| Responsive local WebView preview | `a8b61b65675414f1604fe77b8b0a77543206c231` | [44514227926](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44514227926) | 28 JVM tests, lint 0 / 43 |

The initial crop commit `4aab8de` compiled and passed 23 JVM tests. [Run 44512392079](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44512392079) failed on 17 missing Urdu locale entries. `840f79a` added the entries, preserved the Urdu wording, supplied English defaults, and passed lint. Neither tests nor lint rules were disabled.

## Work 10 checkpoint

[Source checkpoint `b620057`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/b620057949f54cfe67533fc542e956bcc9845d33) and [source-only Actions 44537951392](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44537951392) completed validation. The job log records 64 JVM tests and 21 Python OCR metric tests with zero failures, errors or skips in each suite, lint with 0 errors and 13 warnings, and no APK/AAB. GitHub lists zero uploaded artifacts. Independently, local Python discovery passed 41 tests, and the corpus and source-policy gates passed.

## Feature acceptance

| Area | Source and evidence | Outstanding work |
|---|---|---|
| A and J. Home, sidebar, settings | **Source Implemented** for primary English/Urdu labels and background corpus load. Existing local preferences retained. | Finish screen strings and general navigation restoration. Verify TalkBack, RTL, large fonts and narrow layouts. |
| B. Live camera | **Automated Tests Passed** for four quarter-turns, offset viewport, sampled JPEG, and invalid bounds. Shared CameraX viewport fills the visible preview. Both capture paths use the crop. Crop retained on recreation. | **Runtime QA Pending** for crop alignment per device, rapid rotation, analysis-only fallback, camera permission and background recovery. |
| C. Gallery | **Source Implemented** for URI/crop restoration, off-thread decode, EXIF handling, low-memory decode failure, and scrollable results. Recreated OCR screen returns to crop review and requires a new explicit scan. | **Runtime QA Pending** for URI grants, mirrored images, interruption, large files and memory pressure. |
| D. Pakistani and Madani OCR | **Automated Tests Passed** for diagnostic math and benchmarks. Generic Arabic model and profiles remain. Guidance measures light, fine detail, and elapsed OCR time. | **Blocked — Reviewed Real-Page Dataset Required** for accuracy, threshold calibration, preprocessing or script-model comparisons, and false-positive assessment on real pages. |
| E. Quran corpus | **Automated Tests Passed**. Same 6,236 Tanzil Uthmani v1.1 ayat, raw and derived hashes, verse IDs, harakat and notices. | **Scholarly Review Pending** and Arabic/harakat rendering on supported devices. |
| F and I. Matching and Arabic reading box | **Source Implemented** for showing bounded raw OCR alongside the canonical ayah and reference in review. Corpus-integrity and matcher tests retained. Manual confirmation remains mandatory for playback. | **Runtime QA Pending** for comparison layout and selection. Real-page recognition quality uses gate D. |
| G. Recitation audio | **Source Implemented** for first-play Mishary Alafasy HTTPS streaming plus background per-ayah download, app-private SHA-256 cache and offline replay path. OCR and images remain local. | **Runtime QA Pending** for provider availability, listening review, interrupted downloads, airplane-mode replay, storage pressure, audio focus and commercial-use permission. |
| H. Word-by-word | **Source Implemented** with validated audio/text/hash binding and duration guards, visual highlighting, word controls, and approximate MP3 seeks. | **External Asset Required** for independently reviewed exact-audio timings. Validate word boundaries and consider alternate high-precision audio formats with licensed fixtures. |
| K. WebView | **Source Implemented** for a responsive menu and visual preview, exact local asset navigation, CSP and release on navigation. | **Runtime QA Pending** for API 23 fallback, font scale, and in-app fragment navigation. |
| L. Privacy, storage and dependencies | **Automated Tests Passed** for source policy and process-local import staging. Actions use upstream commit SHAs; checkout credentials are not persisted. | Gradle artifact byte verification and dependency advisory review still open. Device RAM, CPU, battery and storage profiling and disk-full QA pending. |

Android device and emulator tests requiring a package are **Deferred — APK Authorization Required**.

## Resume from current main

1. Review the stream-and-cache recitation branch and its source-validation run before merging. Confirm the CDN terms and commercial-use rights for the intended distribution model. Fetch main and confirm the newest successful source-validation run against its exact Git SHA. Confirm the absence of APK/AAB.
2. Preserve the integrated camera and gallery state handling, localized scanner and recitation resources, and audio recovery paths. Treat TalkBack, narrow layouts, RTL and recreation as device acceptance cases. Review any remaining user-visible hard-coded strings during that validation.
3. Prepare Gradle verification metadata using the existing four authorized source-only tasks and verified upstream artifact provenance. Review changes to downloaded artifacts independently. Do not weaken or bypass dependency verification to make CI pass.
4. Use the benchmark's `--require-provenance` workflow only after receiving licensed, reviewed Pakistani and Madani photo exports. Preserve both canonical Quran hashes and obtain qualified scholarly review separately.
5. When APK authorization is granted, exercise camera crop with a known quadrant pattern in portrait, landscape and reverse orientations, both automatic and still capture. Then run gallery, TalkBack, reader, audio, low-storage and performance cases from [EXTERNAL_ASSETS_AND_QA.md](EXTERNAL_ASSETS_AND_QA.md).

No package generation tasks are authorized. Keep all earlier Drive backups. Current source is integrated through [Pull Request #1](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/1).

## Dependency and private-storage review

- Gradle 8.10.2, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, CameraX 1.4.2, AndroidX Activity 1.9.3, Core Splashscreen 1.0.1, DrawerLayout 1.2.0, ExifInterface 1.3.7, JUnit 4.13.2 and Tesseract4Android 4.9.0 are pinned. The [Gradle release checksum page](https://gradle.org/release-checksums/) publishes the Gradle 8.10.2 binary ZIP digest `31c55713e40233a8303827ceb42ca48a47267a0ad4bab9177123121e71524c26`. This is a published reference. Full Gradle artifact and transitive dependency checksum/signature enforcement remains open.
- [Tesseract4Android 4.9.0](https://github.com/adaptech-cz/Tesseract4Android/releases/tag/4.9.0) documents Tesseract 5.5.1, Leptonica 1.85.0, libjpeg v9f and libpng 1.6.48. JitPack is limited to the single Tesseract4Android module. The [libpng security advisories](https://github.com/pnggroup/libpng/security/advisories) include affected version ranges covering 1.6.48. Determine reachability in the shipped JNI artifact and verify a patched upstream artifact or reproducible rebuild before release. The app hands OCR a decoded bitmap. This review did not reproduce vulnerabilities or independently verify native binaries.
- The manifest omits Internet access and disables backup and cleartext traffic. Extraction rules exclude root, data files, databases, shared preferences and external app storage from cloud backup and device transfer. Imported audio and timings use app-private storage with staging and validation. Disk-full behavior, power-loss recovery and OEM transfer behavior require device tests.

The JitPack 4.9.0 AAR downloaded during the follow-up matched the size and SHA-256 in its Gradle module metadata. AAR SHA-256: `bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a`. ZIP validation passed, and libpngx binaries for all four ABIs contain the 1.6.48 version string. The artifact host supplied both the archive and the metadata. The detached signature and standalone SHA-256 endpoints checked returned HTTP 404. Independent provenance, reachability analysis and CI enforcement of dependency digests remain open.

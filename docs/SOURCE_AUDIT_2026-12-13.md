# Source review — 13 December 2026

## Scope and evidence

Inspected the main branch file inventory, app Gradle configuration, manifest, source-validation workflow and Play release checker; reviewed window insets and the four Activity implementations (selected lifecycle, layout, gallery and playback portions, plus the full FullRecitationActivity). Reviewed gallery decoder/state, crop limits, camera session gate, Quran corpus verification, recognition contract, scan review, optional online lookup and text verification, playback gate/range, verified recording, audio cache, full-recitation sequence/download/service, offline player and pack staging/activation/store. This is a targeted static review, not a complete line-by-line audit of every file or an emulator test.

## Additional corrected issue

FullRecitationDownload.repair reset the persisted cursor and byte count without invalidating any in-flight completion. A stale completion could update the newly reset cursor with the previous request's progress. Invalidate the generation before resetting repair state; let the existing pending request complete without publishing stale progress. Cancel also invalidates the same generation. Added deterministic unit tests for cancellation and repeated repair epochs; the actual Android callback and persistence paths still require integration testing. Downloaded recordings are not deleted by this change.

## Remaining verification

- The previous Play Console correction commit is 07bb1832daf3b776b10c64984df33475a0a819b7. Source validation and existing automatic package workflow were observed running for that commit; no completed result was available when this audit was written. Pushing main triggers existing repository workflows; no manual package/signing/Play publishing command was issued.
- Confirm resolved Fragment dependencies, Kotlin compile, unit tests and lint on current commit.
- Validate actual Android window layout on supported API levels and navigation modes, camera/gallery/OCR, offline and optional online recognition, full-recitation repair with delayed callback, focus interruption and notification playback.
- Remaining source files, OCR internals and resource/data tooling still require a systematic line-by-line review. No claim that all bugs have been found or fixed.
- No change to Quran canonical text, OCR assets, app ID, release version, signing or published Play listing.

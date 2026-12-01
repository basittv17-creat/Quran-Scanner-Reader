# User experience audit — 2026-12-01

Scope: source inspection of camera/gallery OCR, matching, recitation UI, selected-reciter cache, home navigation and existing GitHub CI results. Previous commit d78225e passed source validation and APK/AAB packaging. This is not a physical-device audit.

Fixes:
- Remove stale mode label callbacks (uninitialized lateinit field caused a crash when pressing recitation controls).
- Play full ayah acts as explicit confirmation of a loaded canonical reference; uncertain candidates open for review, never autoplay simply by tapping the candidate.
- Hide unavailable local pack button; invalidate old text and playback when reference input changes.
- Avoid reopening the same automatically detected ayah repeatedly when returning to the camera; explicit capture or resume permits retry. Preserve user-selected pause.
- Evaluate full-page OCR readings independently, so unrelated variants cannot fabricate a contiguous ayah; contradictory full-page readings require review.
- Avoid blocking cached audio lookups on network transfers; coalesce callbacks and prevent a download started before clearing the cache from publishing after clear.
- Reject stale download status updates; hide development preview from normal navigation.

Outstanding: real-device camera/rotation, accessibility, playback and offline repeat tests; authentic printed Mushaf OCR benchmarks; word timings tied to independently reviewed audio; independent Quran/recitation review. Not all Arabic fonts or OCR cases are proven. No new external provider or commercial rights certified. User should install the test APK and exercise the actual page that previously failed.

## Follow-up offline-cache audit (1 December 2026)
Prior commit 0de10a64 passed source CI 46605233243 and packaging 46605233300. Follow-up fixes isolate download callbacks by cache-clear generation, prevent stale success after clearing, show persistent separate download status even after playback finishes, skip remote text check for cached audio, and require agreement among available full-ayah matches before autoplay. Streaming and saving request the same selected recording URL separately; byte-identical stream/cache content is not independently verified. Process death during download, real printed OCR and actual audio playback remain unverified. Test retry after clear, short ayahs, slow network, cached replay in airplane mode and conflicting OCR variants on physical phones.

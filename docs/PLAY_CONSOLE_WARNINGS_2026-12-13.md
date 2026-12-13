# Play Console warnings — 13 December 2026

Source: owner-provided Play Console Test and release screenshot (Quran Scanner Reader).

- Closed testing alpha, release 20 (2.0), shown as two days old; publishing overview: no unpublished changes.
- Notification dated 12 December: an SDK version is outdated. For the next release, Google reports androidx.fragment:fragment 1.1.0 and recommends 1.2.1 or newer.
- Notification dated 11 December: app update published.
- Technical quality: upgrade the Fragment runtime. It was not directly declared in app/build.gradle.kts; the exact transitive dependency chain must be confirmed by Gradle dependencyInsight. Pin known stable 1.8.9, and check actual debug and release runtime resolution in source CI.
- User experience: Android 15+ enforces edge-to-edge for target SDK 35+. Existing native insets listeners did not explicitly enable edge-to-edge consistently on earlier Android, and some requested insets before attachment. Enable edge-to-edge for all four activities and the full-screen reading dialog, preserve the original padding, handle system bars, display cutouts and keyboard, and request insets on attachment.
- Keep compile/target SDK 36, min SDK 24, existing Quran corpus, OCR models, audio, application ID and signing configuration intact. No package or Play upload authorized here; version remains 20 (2.0) until an explicitly approved next release.

## Validation still required

Source CI must pass dependency resolution, Kotlin compilation, resource processing, unit tests and lint. Test Android API 24, 34, 35 and 36 in portrait/landscape, gesture and three-button navigation, display cutouts, drawer, live camera, gallery, keyboard, recitation and full-screen reading. Inspect a future approved release in Play Console. Do not infer clearance of Play warnings from a source commit alone.

Official references:
- https://developer.android.com/jetpack/androidx/releases/fragment
- https://developer.android.com/reference/kotlin/androidx/core/view/WindowCompat
- https://developer.android.com/develop/ui/views/layout/edge-to-edge

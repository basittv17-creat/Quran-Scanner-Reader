# Network access audit — 8 December 2026

Repository: `basittv17-creat/Quran-Scanner-Reader`  
Audited branch: `main`  
Source baseline: `707bfacfc32bce1fd59a1f90ad56da74c602fdc8`

## Conclusion

Internet access is already enabled in the Android app. The main manifest contains one `android.permission.INTERNET` declaration. The app's source policy checker explicitly requires this permission for per-ayah audio streaming. No additional permission or source change is required to grant the app Internet access.

The manifest also sets `android:usesCleartextTraffic="false"`; app network clients use HTTPS.

## Network features found in source

1. **Optional ayah text verification** — `core/QuranOnlineTextVerifier.kt` requests the selected ayah from `https://api.alquran.cloud/v1/ayah/{globalAyah}/quran-uthmani`. It sends a numeric ayah reference, validates the HTTPS host, response size, status, surah/ayah identity and expected edition, and compares the returned Arabic in memory with the bundled local text. The OCR result and scanned image are not transmitted.
2. **Per-ayah recitation streaming and saving** — `audio/AyahAudioCache.kt` fetches the selected recitation from the configured Al Quran Cloud CDN over HTTPS. Downloads are bounded and written to app-private cache storage; completed audio can be played offline. The stream is one ayah at a time, not a bulk library download.
3. **External reference link** — the user can tap a Quran.com link for the selected ayah. This opens an external web page; it is not an in-app upload of the scanned page.

Camera capture, gallery image decoding, Arabic OCR, verse matching, and the bundled Quran corpus remain local. If the network is unavailable, online verification returns an unavailable status and audio streaming/saving can fail with a user-visible status; local Quran matching and audio already saved on the phone remain available.

## Permissions and safety

- `INTERNET` is a normal Android manifest permission; it does not prompt the user at runtime.
- `ACCESS_NETWORK_STATE` is not needed merely to open HTTPS connections, so it was not added.
- Cleartext HTTP is disabled.
- The online clients set timeouts and validate the expected source/response; redirects are not followed by the verifier/audio cache.
- The online text verifier does not upload OCR text or the user's image.

## CI / package evidence at the audited baseline

- Source validation run [47385142287](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/47385142287) completed successfully on `main` at the audited baseline. Its steps include source policy, project validation, Kotlin compilation, Android resources, JVM unit tests, lint, and a no-APK/AAB check.
- Package run [47385142388](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/47385142388) also completed successfully. It created separate APK and AAB ZIP artifacts. The workflow labels the APK as debug-signed and the release AAB as unsigned; that AAB is **not ready for Google Play upload** until it is signed with the owner's private upload key.
- CI results do not prove live network availability on every phone or carrier.

## Remaining device QA

On a real Android phone, test:
- Ayah text verification on Wi-Fi and mobile data, then repeat with airplane mode enabled.
- First-time audio stream/save, retry after a connection interruption, and playback of the saved ayah in airplane mode.
- Confirm the online-unavailable message is clear and local scanning/matching still works without connectivity.
- Check network behavior under battery saver and background/foreground transitions.

Commercial recitation redistribution rights and qualified listening review also remain separate release gates; Internet access alone does not grant those rights.

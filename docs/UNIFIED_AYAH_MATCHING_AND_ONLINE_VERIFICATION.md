# Unified Quran word matching and online ayah verification

Updated 30 November 2026.

## Scan and matching flow

- Camera and gallery OCR remain on-device and use the bundled Arabic Tesseract model.
- The complete local Tanzil Uthmani corpus remains the primary offline reference. OCR output is never treated as canonical Quran text.
- The partial matcher compares normalized Arabic words without changing the displayed canonical text. It now returns up to eight ranked candidates for a single recognized word as well as contiguous partial phrases, including words found at the beginning, middle or end of an ayah.
- A single word can occur in many ayat. These are review candidates only: the user must choose the correct surah/ayah or scan a longer phrase. A partial or one-word match never triggers automatic recitation.
- A unique full-ayah match retains the existing autoplay path. A user-selected partial match opens the complete canonical ayah and highlights the matched word range.

## Recitation

- Full-ayah recitation continues to use the existing Alafasy ayah audio stream.
- The first play streams the complete ayah while a complete copy is saved in the app-private per-ayah cache; subsequent plays use the local file when its SHA-256 and MP3 header validate.
- The reader now exposes the existing matched-word playback action. Exact phrase playback requires imported, independently reviewed word timings for the selected recitation and exact canonical text. Without timings, the complete ayah remains playable; the app must not guess word timestamps from OCR.
- A Quran.com reference button opens the selected surah/ayah in the browser. The app still displays one local canonical result rather than separate website results.

## Online text verification

The reader optionally checks the selected ayah against the public Al Quran Cloud endpoint:

`https://api.alquran.cloud/v1/ayah/{global_ayah_number}/quran-uthmani`

Only the numeric surah/ayah reference is requested. The captured page, OCR text, and user image are never uploaded. The response is bounded, checked for HTTPS host, HTTP status, surah/ayah identity and the expected `quran-uthmani` edition. Normalized Arabic words are compared in memory; the remote text is not stored. A match, edition difference, or unavailable network is shown in one small status line. A network failure never disables the local corpus or saved audio.

## Quran.com / Quran Foundation API boundary

The Quran Foundation Content APIs provide Quran text, search, recitations and audio metadata. Their current documentation requires authenticated Content API requests using app credentials; the client secret must remain on a backend and must not be embedded in the Android APK. A production Quran Foundation integration therefore requires a separately deployed backend, approved Developer Console credentials/scopes, and compliance with the current Developer Terms. This Android-only change does not pretend to call the authenticated Quran Foundation API.

Useful references:
- Al Quran Cloud REST API: https://alquran.cloud/api
- Al Quran Cloud audio CDN: https://alquran.cloud/cdn
- Quran Foundation API reference: https://api-docs.quran.foundation/docs/api-reference/
- Quran Foundation Content API quickstart: https://api-docs.quran.com/docs/quickstart/
- Quran Foundation audio API guidance: https://api-docs.quran.com/docs/sdk/javascript/audio/

## Accuracy and release gates

- The OCR still uses one generic Arabic model; AUTO, Indo-Pak and Madani profiles change scan/layout strategy, not the trained weights. No claim is made that every Arabic font, Nastaliq print, Mushaf edition, harakat, blur, glare or camera condition is recognized perfectly.
- The new matching and online comparison tests use synthetic fixtures and do not establish real printed-Mushaf OCR accuracy.
- Build a licensed, human-labelled benchmark from Pakistani 15-line, Indo-Pak/Nastaliq-like and Madani/Uthmani pages. Measure CER/WER and exact surah/ayah precision/recall before claiming broad font coverage.
- Test the camera, audio streaming, interrupted downloads, offline replay, selected-word timings, low-storage behavior, RTL display and external Quran.com link on physical Android devices.
- Review the audio provider's attribution, download and commercial-use terms before public or monetized release. Do not distribute API credentials or Quran Foundation content as a standalone dataset.

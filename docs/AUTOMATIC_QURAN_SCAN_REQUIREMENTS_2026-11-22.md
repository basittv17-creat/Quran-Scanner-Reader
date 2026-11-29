# Automatic Quran Scan → Canonical Arabic Reader → Stream-and-Cache Recitation

Updated 29 November 2026. Approved product requirement for the existing native Kotlin Quran-Scanner-Reader app.

## User journey
1. Home offers Live Quran Scan and Upload Quran Picture.
2. Gallery images and camera frames are decoded and OCR-processed on-device. No image or OCR text is uploaded.
3. Match OCR against the bundled 6,236-ayah Tanzil Uthmani v1.1 corpus. Show the raw OCR as unverified beside the unchanged canonical Arabic ayah and its surah/ayah reference.
4. A single, long, dominant and unambiguous complete ayah match opens the reader and starts Mishary Alafasy recitation. A short word, partial line, noisy page or ambiguous match must show candidate references; the user chooses the correct ayah before playback.
5. First playback streams the ayah from the fixed Al Quran Cloud HTTPS audio CDN while a background request saves that same MP3 into app-private storage. A complete file is atomically installed with a local SHA-256 integrity record.
6. Later playback uses the saved local MP3 and needs no internet. If a download was interrupted, only the missing/unavailable ayah needs internet again. Users can clear saved recitations to free storage.
7. Keep the existing foreground audio-focus, pause, resume, stop and lifecycle controls. No word-level clip is claimed; default playback is the full ayah.

## Network and privacy boundary
- INTERNET permission exists only for audio. The app constructs URLs for one fixed edition (ar.alafasy) and one HTTPS host (cdn.islamic.network). Player-side URL validation rejects other hosts and paths.
- Camera frames, gallery images, raw OCR and matching remain local. There is no cloud OCR, image upload, Quran text lookup request or account/API key.
- Downloaded audio and SHA-256 sidecars remain in app-private files storage. Android backup and device-transfer exclusions remain enabled.
- The first play requires a network connection. Once the complete ayah file is saved, later playback works offline. A partial or failed download is not reported as offline-ready.
- Al Quran Cloud's terms permit streaming, embedding and downloading recitations for personal and educational use; recitations remain subject to the reciter's rights, and commercial products may be asked to remove them. Obtain separate written permission before monetized/commercial distribution.

## Recognition and religious accuracy
- Exact full-ayah matches may autoplay. For a single scanned word that occurs in multiple places, the app must not guess: present candidate ayat and play after the user selects one.
- OCR output is not Quran text. Never edit or substitute the canonical Tanzil text with OCR output.
- Generic Arabic Tesseract has not been validated for Pakistani 15-line and Madani printed Quran pages. No claim of comprehensive Quran OCR accuracy. Real-page accuracy testing, qualified scholarly review, audio listening review, and physical-device QA remain required.

## Source-only acceptance
- Run source-policy checks, Kotlin/JVM tests, Android resource checks, Android Kotlin compilation and lint.
- Do not create APK/AAB, sign, publish or install packages. Device QA remains deferred until separately authorized.
- Source-only CI passing is not release certification.

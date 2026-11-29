# Recitation audio: stream first, cache each ayah for offline playback

The app uses the Al Quran Cloud ayah CDN for Mishary Alafasy (edition ar.alafasy). The URL format is documented at https://alquran.cloud/cdn:

https://cdn.islamic.network/quran/audio/128/ar.alafasy/{global-ayah-number}.mp3

The global number is 1–6,236 across the complete Quran, not the surah-local ayah number. AyahAudioAddress computes it from the bundled verse-count table. Source documentation: https://legacy.alquran.cloud/cdn.

## Playback and cache behavior
- On first play, Android MediaPlayer starts streaming the fixed HTTPS URL immediately.
- In parallel, AyahAudioCache downloads the same ayah to app-private files/quran_recitation_cache storage.
- The download is written to a temporary file, bounded to 16 MiB, checked for MP3 framing, hashed with SHA-256 and atomically renamed with its digest sidecar.
- On later play, the complete cached file is hash-checked and played from local storage. No network request is needed for a valid cached ayah.
- Failed or partial downloads are not treated as offline-ready. The app exposes a clear-cache action.
- Only the recitation audio uses the network. OCR, camera images, gallery images and Quran matching remain local.

## Rights and attribution
Al Quran Cloud's terms (https://alquran.cloud/terms-and-conditions) say its API/CDN is free and no API key is required. The terms permit streaming, embedding and downloading recitations for personal and educational use, while recitations remain subject to the reciter's copyright; commercial products may be asked to remove them. Do not assume this grants unrestricted commercial redistribution. Obtain written permission before commercial/monetized release.

## Remaining acceptance work
- Validate Alafasy audio playback and complete cache reuse on physical Android devices, including airplane-mode replay after the first download.
- Test interrupted downloads, disk-full behavior, storage usage, headphones, audio focus and app lifecycle.
- Independently listen-review the source recitation and have qualified reviewers check the Quran text/verse matching. SHA-256 proves byte integrity, not religious authenticity or tajweed.
- Pakistani 15-line and Madani page OCR still needs permissioned real-page evaluation and scholarly review.
- No APK/AAB is produced by the current source-only CI workflow.

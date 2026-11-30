# Arabic OCR recovery and multi-pass recognition

Updated 29 November 2026.

## What the supplied screen showed

The Live Quran Scan screen displayed **Resume automatic scanning**, not **Pause automatic scanning**. In this app that is an explicit paused state: `CameraSessionGate.claimFrame(..., paused = true)` refuses automatic preview frames, so waiting while that button says Resume does not start OCR. The manual **Scan photo** action can still request one capture while auto scanning is paused.

The pause can be selected in Settings or left behind after an automatically matched ayah opens the recitation screen. The live scanner now shows an explicit paused status, and it resumes automatic scanning when the user returns from that automatic recitation hand-off. A user-selected pause remains respected.

## Recognition pipeline changes

The app still uses the bundled generic Arabic `tessdata_fast/ara.traineddata` model and stays offline for image/OCR processing. The OCR pass now tries more than one image/layout representation:

1. Original camera/gallery bitmap with profile-prioritized AUTO, SINGLE_BLOCK and SINGLE_COLUMN segmentation.
2. Contrast-normalized grayscale bitmap.
3. Otsu black/white threshold variant (kept as an additional attempt because thin dots and harakat can be lost by thresholding).
4. Two or three overlapping strips for sufficiently large page-like images, each read with block/auto layout modes.
5. A lighter 90/180/270-degree retry when the first result has low confidence.
6. Sparse-text output is retained and combined with the primary OCR text for full-page verse matching.

The live analyzer requests 1280x960 rather than 960x720. **Scan photo** remains the higher-resolution still-capture route. The app also returns clearer guidance when automatic scanning is paused or the selected image has too little detail.

## Font/model limitations

The AUTO, Indo-Pak and Madani options are layout-order strategies over the same generic Arabic model. They are not separate trained font models. This change improves the number of OCR attempts and layout coverage; it does **not** guarantee every Arabic font, every Nastaliq/Naskh/Indo-Pak print, every Uthmani mark, or every low-quality photo.

A genuine all-font improvement needs appropriately licensed, human-labelled examples from the target Mushaf/print editions and model training/fine-tuning, followed by measured character/word/ayah accuracy tests. No new model weights or external OCR service were silently added.

## Quran safety

OCR output remains unverified. The app continues to compare recognized words against the bundled canonical Quran corpus, display review candidates, and avoid treating arbitrary OCR text as canonical Quran. Automatic recitation remains gated by the existing unique/full-ayah matching rules; ambiguous candidates require user review.

## Validation still required

- GitHub source validation and Android compilation/unit tests for this branch.
- Test the supplied device and additional Android phones with actual Pakistani 15-line and Madani Mushaf pages.
- Build a labelled image set covering Naskh, Indo-Pak/Nastaliq-like print, Uthmani marks, colored words, blur, glare, perspective and low light.
- Measure CER/WER and exact ayah-reference precision/recall per print family before claiming accuracy.
- Confirm the scanner resumes after the automatic recitation hand-off on a physical device.

The supplied screenshot is not included in the repository; it remains user-provided test material.

package com.awasigogera.quranscan.reader.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import com.googlecode.tesseract.android.TessBaseAPI
import com.awasigogera.quranscan.reader.core.ImagePreprocessor
import com.awasigogera.quranscan.reader.core.ScanImageQuality
import java.io.File
import java.security.MessageDigest

/**
 * Offline Arabic OCR. This recognizer never accesses the network; optional models are fetched separately with consent.
 * IMPORTANT: This is generic printed-Arabic recognition, NOT a trained and
 * independently benchmarked Quranic OCR system, and NOT a diacritic verifier.
 * Must be invoked from a background thread. No instance may be shared concurrently.
 */
class OfflineArabicOcr(private val context: Context) {
    enum class Profile { AUTO, INDO_PAK, MADANI }
    data class Scan(
        val rawUnverifiedText: String,
        val profile: Profile,
        val variantsChecked: Int,
        // OCR pipeline wall time, including diagnostics, model preparation and per-variant cleanup.
        val elapsedMs: Long,
        val quality: ScanImageQuality?,
        val sparseText: String,
        val lineAlternatives: List<String>,
        val supplementalReadings: List<String> = emptyList(),
        val scriptHint: ScriptHint = ScriptHint.UNKNOWN,
        val advancedModelUsed: Boolean = false
    ) {
        val previewText: String
            get() = rawUnverifiedText.ifBlank { sparseText }.ifBlank { supplementalReadings.firstOrNull().orEmpty() }
    }

    fun read(
        bitmap: Bitmap,
        profile: Profile,
        selectedRegion: Boolean = false,
        tryRotations: Boolean = false,
        automaticCamera: Boolean = false,
        onRecovery: () -> Unit = {}
    ): Scan {
        val startedAt = SystemClock.elapsedRealtime()
        val recovery = OcrRecoveryPolicy(SystemClock::elapsedRealtime)
        val quality = if (bitmap.width > 1 && bitmap.height > 1) {
            ScanImageQuality.measure(bitmap.width, bitmap.height, bitmap::getPixel)
        } else null
        val dataRoot = prepareModel("ara", MODEL_SHA256)
        val engine = TessBaseAPI()
        val (baseline, baselineScore) = try {
            check(engine.init(dataRoot.absolutePath, "ara")) { "Arabic OCR model failed to initialize" }
            val modes = ArabicOcrPassPlan.layouts(profile.name).map { layout ->
                when (layout) {
                    ArabicOcrPassPlan.Layout.AUTO -> TessBaseAPI.PageSegMode.PSM_AUTO
                    ArabicOcrPassPlan.Layout.SINGLE_BLOCK -> TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                    ArabicOcrPassPlan.Layout.SINGLE_COLUMN -> TessBaseAPI.PageSegMode.PSM_SINGLE_COLUMN
                    ArabicOcrPassPlan.Layout.SPARSE_TEXT -> TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                    ArabicOcrPassPlan.Layout.SINGLE_LINE -> TessBaseAPI.PageSegMode.PSM_SINGLE_LINE
                    ArabicOcrPassPlan.Layout.RAW_LINE -> TessBaseAPI.PageSegMode.PSM_RAW_LINE
                }
            }
            var bestText = ""
            var bestScore = -1
            var count = 0
            var sparseText = ""
            val lineAlternatives = linkedSetOf<String>()
            val ruledReadings = linkedSetOf<String>()

            fun checkCancellation() {
                if (Thread.currentThread().isInterrupted) throw InterruptedException("OCR cancelled")
            }

            fun tryModes(input: Bitmap, pageModes: List<Int> = modes, captureLines: Boolean = false, reviewOnly: Boolean = false): Boolean {
                for (mode in pageModes) {
                    checkCancellation()
                    if (!recovery.baselineAllowed()) return true
                    engine.setPageSegMode(mode)
                    engine.setImage(input)
                    val result = engine.getUTF8Text().orEmpty().trim()
                    if (result.isNotBlank()) {
                        if (reviewOnly) { if (ruledReadings.size < 4) ruledReadings.add(result.take(600)) }
                        else if (lineAlternatives.size < 12) lineAlternatives.add(result.take(if (captureLines) 600 else 2000))
                    }
                    val confidence = engine.meanConfidence().coerceIn(0, 100)
                    // Confidence is only OCR confidence, NOT Quran verification.
                    val arabicCount = result.count { it in '\u0621'..'\u064A' }
                    val score = if (arabicCount > 0) confidence * 100 + minOf(arabicCount, 100) else -1
                    if (!reviewOnly && score > bestScore) {
                        bestScore = score
                        bestText = result
                    }
                    count++
                    engine.clear()
                    if (count == 1) {
                        recovery.markFirstPass()
                        if (score < 9200) onRecovery()
                    }
                    // Stop early only for a very strong, substantial OCR result.
                    // Confidence remains model confidence, not Quran-text verification.
                    if (confidence >= 92 && arabicCount >= 60) return true
                }
                return false
            }

            fun tryOrientation(input: Bitmap, thorough: Boolean = true) {
                val attemptModes = if (thorough) modes else modes.take(2)
                if (tryModes(input, attemptModes) || !recovery.baselineAllowed()) return
                checkCancellation()
                val prepared = ImagePreprocessor.normalize(input)
                try {
                    if (tryModes(prepared, attemptModes) || !recovery.baselineAllowed()) return
                    if (thorough && recovery.baselineAllowed()) {
                        checkCancellation()
                        val thresholded = ImagePreprocessor.otsu(prepared)
                        try {
                            if (tryModes(thresholded, listOf(
                                    TessBaseAPI.PageSegMode.PSM_AUTO,
                                    TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                                ))) return
                        } finally {
                            thresholded.recycle()
                        }

                        if (!recovery.baselineAllowed()) return
                        checkCancellation()
                        val bands = ImagePreprocessor.pageBands(prepared)
                        try {
                            for (band in bands) {
                                checkCancellation()
                                if (tryModes(
                                        band,
                                        listOf(TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK,
                                            TessBaseAPI.PageSegMode.PSM_AUTO),
                                        captureLines = true
                                    )) break
                            }
                        } finally {
                            bands.forEach { if (!it.isRecycled) it.recycle() }
                        }
                    }
                } finally {
                    prepared.recycle()
                }
                if (thorough && recovery.baselineAllowed() && selectedRegion && input.width.toLong() >= 3L * input.height) {
                    checkCancellation()
                    val invert = quality?.lowLight == true
                    val padded = ImagePreprocessor.prepareLine(input, invert)
                    try {
                        tryModes(padded, listOf(TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK,
                            TessBaseAPI.PageSegMode.PSM_SINGLE_LINE, TessBaseAPI.PageSegMode.PSM_RAW_LINE),
                            captureLines = true)
                    } finally {
                        padded.recycle()
                    }
                    if (invert) {
                        val binary = ImagePreprocessor.prepareLine(input, invert = true, binary = true)
                        try {
                            tryModes(binary, listOf(TessBaseAPI.PageSegMode.PSM_RAW_LINE), captureLines = true)
                        } finally {
                            binary.recycle()
                        }
                    }
                }
            }
            tryOrientation(bitmap, thorough = !automaticCamera)
            // Extra overlapping horizontal regions for old ruled Indo-Pak prints.
            // Preserve the original OCR and never promote a crop alone to autoplay.
            if (!automaticCamera && recovery.baselineAllowed() && bestScore < 9200 && bitmap.width >= 480 && bitmap.height >= 200) {
                val strips = ImagePreprocessor.ruledPageStrips(bitmap)
                try {
                    for (strip in strips) {
                        checkCancellation()
                        if (!recovery.baselineAllowed()) break
                        val clean = ImagePreprocessor.prepareLine(strip, invert = false)
                        try {
                            tryModes(clean, listOf(TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK), captureLines = true, reviewOnly = true)
                        } finally { clean.recycle() }
                    }
                } finally { strips.forEach { if (it !== bitmap && !it.isRecycled) it.recycle() } }
            }
            if (tryRotations && !automaticCamera && bestScore < 6500) {
                for (angle in listOf(90f, 180f, 270f)) {
                    checkCancellation()
                    if (!recovery.baselineAllowed()) break
                    val rotation = Matrix().apply { postRotate(angle) }
                    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, rotation, false)
                    try {
                        // Rotation fallback is deliberately lighter to bound phone CPU time.
                        tryOrientation(rotated, thorough = false)
                    } finally {
                        if (rotated !== bitmap) rotated.recycle()
                    }
                    if (bestScore >= 6500) break
                }
            }
            if (recovery.baselineAllowed() && (selectedRegion || bestScore < 9200)) {
                checkCancellation()
                engine.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
                engine.setImage(bitmap)
                sparseText = engine.getUTF8Text().orEmpty().trim().take(10000)
                count++
                engine.clear()
            }
            Scan(
                bestText.take(10000), profile, count,
                SystemClock.elapsedRealtime() - startedAt, quality, sparseText, (ruledReadings + lineAlternatives).take(12)
            ) to bestScore
        } finally {
            engine.recycle()
        }
        val models = ArabicOcrPassPlan.supplementalModels(profile.name, if (automaticCamera) baselineScore else minOf(baselineScore, 9199), automaticCamera)
        val initialHint = ScriptHint.fromReadings(listOf(baseline.rawUnverifiedText, baseline.sparseText) + baseline.lineAlternatives)
        val hintedBaseline = baseline.copy(scriptHint = initialHint)
        if (models.isEmpty() || !recovery.additionalAllowed()) return hintedBaseline
        if (Thread.currentThread().isInterrupted) throw InterruptedException("OCR cancelled")
        val wideCrop = selectedRegion && bitmap.width.toLong() >= 3L * bitmap.height
        val input = if (wideCrop) ImagePreprocessor.prepareLine(bitmap, invert = quality?.lowLight == true)
            else ImagePreprocessor.normalize(bitmap)
        val readings = linkedSetOf<String>()
        var attempted = 0
        var advancedUsed = false
        try {
            val advanced = AdvancedOcrModels.modelFor(initialHint, profile.name)
            val bestRoot = if (recovery.additionalAllowed()) AdvancedOcrModels.available(context, advanced) else null
            if (bestRoot != null && recovery.additionalAllowed()) {
                val alternate = TessBaseAPI()
                try {
                    if (alternate.init(bestRoot.absolutePath, advanced.code)) {
                        alternate.setPageSegMode(if (wideCrop) TessBaseAPI.PageSegMode.PSM_SINGLE_LINE else TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK)
                        alternate.setImage(input)
                        attempted++
                        advancedUsed = true
                        val text = alternate.getUTF8Text().orEmpty().trim().take(10000)
                        if (text.any { it.isLetter() && it in '\u0600'..'\u06FF' }) readings.add(text)
                    }
                } catch (error: Exception) {
                    if (error is InterruptedException) throw error
                } finally { alternate.recycle() }
            }
            for (model in models) {
                if (!recovery.additionalAllowed() || readings.size >= 2) break
                if (Thread.currentThread().isInterrupted) throw InterruptedException("OCR cancelled")
                // Only one native engine and one prepared image at a time.
                val text = try {
                    val root = prepareModel(model.code, model.sha256)
                    val alternate = TessBaseAPI()
                    try {
                        if (!alternate.init(root.absolutePath, model.code)) continue
                        alternate.setPageSegMode(if (wideCrop) TessBaseAPI.PageSegMode.PSM_SINGLE_LINE
                            else TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK)
                        alternate.setImage(input)
                        attempted++
                        alternate.getUTF8Text().orEmpty().trim().take(10000)
                    } finally {
                        alternate.recycle()
                    }
                } catch (error: Exception) {
                    if (error is InterruptedException) throw error
                    // A missing supplemental model must not break the original Arabic scan.
                    continue
                }
                if (text.any { it.isLetter() && it in '\u0600'..'\u06FF' }) readings.add(text)
            }
        } finally {
            if (input !== bitmap) input.recycle()
        }
        return hintedBaseline.copy(variantsChecked = baseline.variantsChecked + attempted,
            elapsedMs = SystemClock.elapsedRealtime() - startedAt, supplementalReadings = readings.toList(),
            scriptHint = ScriptHint.fromReadings(listOf(baseline.rawUnverifiedText, baseline.sparseText) + readings),
            advancedModelUsed = advancedUsed)
    }

    private fun prepareModel(code: String, expected: String): File = synchronized(modelLock) {
        val folder = File(context.filesDir, "tesseract/tessdata")
        check(folder.isDirectory || folder.mkdirs()) { "Cannot make private OCR data folder" }
        val dest = File(folder, "$code.traineddata")
        val asset = "tessdata/$code.traineddata"
        // Verify packaged asset and extracted bytes, even if old model file is present.
        if (!dest.exists() || sha256(dest) != expected) {
            val temp = File(folder, "$code.traineddata.partial")
            try {
                context.assets.open(asset).use { input -> temp.outputStream().use { input.copyTo(it) } }
                check(sha256(temp) == expected) { "Packaged Arabic OCR model checksum mismatch" }
                if (dest.exists() && !dest.delete()) error("Cannot replace previous OCR model")
                check(temp.renameTo(dest)) { "Cannot install private OCR model" }
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
        folder.parentFile ?: error("Model path invalid")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        // Gallery and camera workers may overlap during navigation.
        private val modelLock = Any()
        // Debian tesseract-ocr-ara tessdata_fast model, Apache-2.0.
        const val MODEL_SHA256 = "e3206d3dc87fd50c24a0fb9f01838615911d25168f4e64415244b67d2bb3e729"
    }
}

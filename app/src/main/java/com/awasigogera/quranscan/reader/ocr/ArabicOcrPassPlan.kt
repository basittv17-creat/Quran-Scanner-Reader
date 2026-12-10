package com.awasigogera.quranscan.reader.ocr

/** Bounded OCR strategy. Supplemental models supply review evidence only. */
internal object ArabicOcrPassPlan {
    enum class Layout { AUTO, SINGLE_BLOCK, SINGLE_COLUMN, SPARSE_TEXT, SINGLE_LINE, RAW_LINE }

    enum class SupplementalModel(val code: String, val sha256: String) {
        ARABIC_SCRIPT("Arabic", "47c262ac4e843c024df87ffa1363b77a821a843c069c71ef7650f4d2ecfea1e8"),
        URDU("urd", "62e8250ce2a994106e313a82e26a516a39e2cf159d0ce3c5b5008387fd0d555f")
    }

    fun supplementalModels(profile: String, baselineScore: Int, automaticCamera: Boolean = false): List<SupplementalModel> {
        if (baselineScore >= 9200) return emptyList()
        val ordered = if (profile == "INDO_PAK") listOf(SupplementalModel.URDU, SupplementalModel.ARABIC_SCRIPT)
            else listOf(SupplementalModel.ARABIC_SCRIPT, SupplementalModel.URDU)
        return if (automaticCamera) ordered.take(1) else ordered
    }

    fun layouts(profile: String): List<Layout> = when (profile) {
        "INDO_PAK" -> listOf(Layout.SINGLE_BLOCK, Layout.SINGLE_COLUMN, Layout.AUTO)
        "MADANI" -> listOf(Layout.AUTO, Layout.SINGLE_COLUMN, Layout.SINGLE_BLOCK)
        else -> listOf(Layout.AUTO, Layout.SINGLE_BLOCK, Layout.SINGLE_COLUMN)
    }

    /** Split horizontally so every OCR strip retains the full width of Arabic text lines. */
    fun pageBandCount(width: Int, height: Int): Int {
        if (width < 600 || height < 520) return 0
        return if (height >= 1200) 3 else 2
    }
}

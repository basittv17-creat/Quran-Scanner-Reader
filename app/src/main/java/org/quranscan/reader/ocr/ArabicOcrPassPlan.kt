package org.quranscan.reader.ocr

/**
 * Bounded OCR layout strategy for a single generic Arabic model.
 * The print profiles only change segmentation order; they are not font-specific models.
 */
internal object ArabicOcrPassPlan {
    enum class Layout { AUTO, SINGLE_BLOCK, SINGLE_COLUMN, SPARSE_TEXT, SINGLE_LINE, RAW_LINE }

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

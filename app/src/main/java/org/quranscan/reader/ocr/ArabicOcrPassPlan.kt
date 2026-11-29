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

    /** Split page-like captures into overlapping strips only when enough pixels are available. */
    fun pageBandCount(width: Int, height: Int): Int {
        if (width < 320 || height < 320) return 0
        val longEdge = maxOf(width, height)
        val shortEdge = minOf(width, height)
        if (longEdge < 720 || longEdge.toDouble() / shortEdge.toDouble() < 1.12) return 0
        return if (longEdge >= 1200) 3 else 2
    }
}

package org.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.quranscan.reader.core.QuranVerseCounts
import org.quranscan.reader.core.ScanVerseReview
import org.quranscan.reader.core.VerseId

/** Synthetic text exercises matching policy, not Quran OCR accuracy or recitation. */
class ScanVerseReviewTest {
    private val first = VerseId(2, 3)
    private val second = VerseId(3, 4)
    private val textA = "الكتاب الجديد فوق الطاولة"
    private val textB = "الطالب يكتب مقالة قصيرة"
    private val corpus = buildMap {
        QuranVerseCounts.counts.forEachIndexed { surah, count ->
            for (ayah in 1..count) put(VerseId(surah + 1, ayah), "نص اصطناعي للاختبار فقط")
        }
        put(first, textA)
        put(second, textB)
    }

    @Test fun supplementaryExactCanBeReviewedButCannotAutoplay() {
        val result = ScanVerseReview.evaluate("", "", listOf(textA), emptyList(), corpus)
        assertEquals(first, result.candidates.single().id)
        assertNull(result.autoVerse)
    }

    @Test fun conflictingExactReadingsRequireReviewButAgreementKeepsBaselineAutoplay() {
        val conflict = ScanVerseReview.evaluate(textA, "", listOf(textB), emptyList(), corpus)
        assertEquals(setOf(first, second), conflict.candidates.map { it.id }.toSet())
        assertNull(conflict.autoVerse)

        val agreement = ScanVerseReview.evaluate(textA, "", listOf(textA), emptyList(), corpus)
        assertEquals(first, agreement.autoVerse)
    }

    @Test fun wordsFromDifferentModelOutputsDoNotJoin() {
        val result = ScanVerseReview.evaluate("", "", listOf("الكتاب الجديد", "فوق الطاولة"), emptyList(), corpus)
        assertTrue(result.candidates.any { it.id == first && it.wordCount == 2 })
        assertTrue(result.candidates.none { it.wordCount > 2 })
        assertNull(result.autoVerse)
    }
}

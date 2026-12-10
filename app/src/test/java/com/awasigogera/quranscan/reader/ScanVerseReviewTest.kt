package com.awasigogera.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.awasigogera.quranscan.reader.core.QuranVerseCounts
import com.awasigogera.quranscan.reader.core.ScanVerseReview
import com.awasigogera.quranscan.reader.core.VerseId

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

    @Test fun printedReferenceFromMixedPageIsReviewOnly() {
        val id = VerseId(15, 42)
        val actual = "إِنَّ عِبَادِي لَيْسَ لَكَ عَلَيْهِمْ سُلْطَانٌ إِلَّا مَنِ اتَّبَعَكَ مِنَ الْغَاوِينَ"
        val data = corpus + (id to actual)
        val result = ScanVerseReview.evaluate("مثال\nاردو عبارت\n١٥:٤٢", "", emptyList(), emptyList(), data)
        assertEquals(id, result.candidates.first().id)
        assertEquals(actual, result.candidates.first().canonicalArabic)
        assertNull(result.autoVerse)
    }

    @Test fun conflictingAlternativeOcrPreventsAutoplay() {
        val result = ScanVerseReview.evaluate(textA, "", emptyList(), listOf(textB), corpus)
        assertEquals(setOf(first, second), result.candidates.map { it.id }.toSet())
        assertNull(result.autoVerse)
    }

    @Test fun partialOlderPrintTextReturnsCompleteCanonicalAyahForReview() {
        val id = VerseId(9, 79)
        val actual = "الَّذِينَ يَلْمِزُونَ الْمُطَّوِّعِينَ مِنَ الْمُؤْمِنِينَ فِي الصَّدَقَاتِ وَالَّذِينَ لَا يَجِدُونَ إِلَّا جُهْدَهُمْ فَيَسْخَرُونَ مِنْهُمْ سَخِرَ اللَّهُ مِنْهُمْ وَلَهُمْ عَذَابٌ أَلِيمٌ"
        val data = corpus + (id to actual)
        val result = ScanVerseReview.evaluate("337 589", "", emptyList(),
            listOf("المطوعين من المؤمنين في الصدقات"), data)
        assertEquals(id, result.candidates.first().id)
        assertEquals(actual, result.candidates.first().canonicalArabic)
        assertNull(result.autoVerse)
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

package com.awasigogera.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.awasigogera.quranscan.reader.core.QuranVerseCounts
import com.awasigogera.quranscan.reader.core.VerseCandidates
import com.awasigogera.quranscan.reader.core.VerseId

/** Synthetic fixtures only; these tests do not claim real-Mushaf OCR accuracy. */
class VerseCandidatesPartialMatchTest {
    private val first = VerseId(2, 3)
    private val second = VerseId(3, 4)
    private val third = VerseId(4, 5)

    private fun corpus(): MutableMap<VerseId, String> = linkedMapOf<VerseId, String>().apply {
        QuranVerseCounts.counts.forEachIndexed { surah, count ->
            for (ayah in 1..count) put(VerseId(surah + 1, ayah), "نص اصطناعي للاختبار فقط")
        }
        put(first, "هَٰذَا مُحَمَّدٌ كَلَامٌ طَيِّبٌ")
        put(second, "إِنَّ مُحَمَّدٌ رَسُولٌ كَرِيمٌ")
        put(third, "آيَةٌ مُحَمَّدٌ حَقٌّ")
        put(VerseId(5, 6), "نُورٌ رَحْمَةٌ")
    }

    @Test fun aSingleDistinctArabicWordReturnsReviewCandidates() {
        val result = VerseCandidates.suggest("مُحَمَّدٌ", corpus(), limit = 8)

        assertEquals(setOf(first, second, third), result.map { it.id }.toSet())
        assertTrue(result.all { it.wordCount == 1 && it.firstWord >= 0 })
    }

    @Test fun frequentSingleWordReturnsBoundedCandidatesInsteadOfAnEmptyList() {
        val corpus = corpus()
        val references = (1..12).map { VerseId(2, it + 10) }
        references.forEach { corpus[it] = "اللَّهُ نُورٌ عَظِيمٌ" }

        val result = VerseCandidates.suggest("اللَّهُ", corpus, limit = 8)

        assertEquals(8, result.size)
        assertTrue(result.all { it.wordCount == 1 })
        assertEquals(result.size, result.map { it.id }.toSet().size)
    }

    @Test fun shortTwoLetterArabicWordsCanStillBeMatched() {
        val result = VerseCandidates.suggest("حَقٌّ", corpus(), limit = 8)

        assertTrue(result.any { it.id == third && it.wordCount == 1 })
    }

    @Test fun twoWordsMatchedInTheMiddleOrAtTheEndRetainTheirWordPosition() {
        val result = VerseCandidates.suggest("مُحَمَّدٌ حَقٌّ", corpus(), limit = 8)

        val match = result.single { it.id == third }
        assertEquals(1, match.firstWord)
        assertEquals(2, match.wordCount)
    }

    @Test fun repeatedOccurrencesInOneAyahAreDeduplicated() {
        val corpus = corpus()
        val repeated = VerseId(2, 9)
        corpus[repeated] = "مُحَمَّدٌ نُورٌ مُحَمَّدٌ"

        val result = VerseCandidates.suggest("مُحَمَّدٌ", corpus, limit = 8)

        assertEquals(1, result.count { it.id == repeated })
    }

    @Test fun wordsSeparatedByAnotherScriptAreNotJoinedIntoOnePhrase() {
        val target = VerseId(5, 6)
        val result = VerseCandidates.suggest("نُورٌ English رَحْمَةٌ", corpus(), limit = 8)

        assertTrue(result.any { it.id == target })
        assertFalse(result.any { it.id == target && it.wordCount >= 2 })
    }

    @Test fun urduWordIsNotSplitIntoFalseArabicFragments() {
        val data = corpus()
        val target = VerseId(5, 6)
        val result = VerseCandidates.suggest("نورپھر رحمة", data)
        assertTrue(result.any { it.id == target && it.wordCount == 1 })
        assertFalse(result.any { it.id == target && it.wordCount >= 2 })
    }

    @Test fun incompleteCorpusStillFailsClosed() {
        val corpus = corpus()
        corpus.remove(first)
        assertTrue(VerseCandidates.suggest("مُحَمَّدٌ", corpus).isEmpty())
    }
}

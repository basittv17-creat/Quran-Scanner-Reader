package com.awasigogera.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.awasigogera.quranscan.reader.core.QuranOnlineTextVerifier
import com.awasigogera.quranscan.reader.core.VerseId

/** The online verifier's text comparison is tested locally; no network calls are made. */
class QuranOnlineTextVerifierTest {
    @Test fun globalAyahNumbersMatchCanonicalQuranReferences() {
        assertEquals(1, QuranOnlineTextVerifier.globalAyahNumber(VerseId(1, 1)))
        assertEquals(160, QuranOnlineTextVerifier.globalAyahNumber(VerseId(2, 153)))
        assertEquals(6236, QuranOnlineTextVerifier.globalAyahNumber(VerseId(114, 6)))
    }

    @Test fun arabicDiacriticsAndAlifVariantsDoNotChangeTheComparedWords() {
        assertTrue(
            QuranOnlineTextVerifier.sameNormalizedAyah(
                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                "بسم الله الرحمن الرحيم"
            )
        )
    }

    @Test fun aChangedArabicWordIsNotAcceptedAsTheSameAyah() {
        assertFalse(
            QuranOnlineTextVerifier.sameNormalizedAyah(
                "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                "الْحَمْدُ لِلَّهِ رَبِّ الْمُؤْمِنِينَ"
            )
        )
    }

    @Test fun isolatedOneLetterArabicWordsAreNotIgnored() {
        assertFalse(
            QuranOnlineTextVerifier.sameNormalizedAyah(
                "وَ اللَّهُ",
                "اللَّهُ"
            )
        )
    }

    @Test fun emptyOrNonArabicTextCannotVerifyAnAyah() {
        assertFalse(QuranOnlineTextVerifier.sameNormalizedAyah("", ""))
        assertFalse(QuranOnlineTextVerifier.sameNormalizedAyah(" ", "نص"))
    }
}

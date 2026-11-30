package org.quranscan.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.quranscan.reader.core.QuranOnlineTextVerifier

/** The online verifier's text comparison is tested locally; no network calls are made. */
class QuranOnlineTextVerifierTest {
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

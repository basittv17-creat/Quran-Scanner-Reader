package com.awasigogera.quranscan.reader

import com.awasigogera.quranscan.reader.audio.AudioVerseKey
import com.awasigogera.quranscan.reader.audio.AyahAudioAddress
import com.awasigogera.quranscan.reader.audio.FullRecitationSequence
import org.junit.Assert.*
import org.junit.Test

class FullRecitationSequenceTest {
    @Test fun allVersesRoundTrip() {
        for (n in 1..6236) assertEquals(n, AyahAudioAddress.globalAyah(FullRecitationSequence.key(n)))
    }
    @Test fun boundariesNeverWrap() {
        assertEquals(AudioVerseKey(1, 1), FullRecitationSequence.key(1))
        assertEquals(AudioVerseKey(2, 1), FullRecitationSequence.nextAyah(AudioVerseKey(1, 7)))
        assertEquals(AudioVerseKey(3, 1), FullRecitationSequence.nextSurah(AudioVerseKey(2, 100)))
        assertEquals(AudioVerseKey(114, 6), FullRecitationSequence.key(6236))
        assertNull(FullRecitationSequence.nextAyah(AudioVerseKey(114, 6)))
        assertNull(FullRecitationSequence.nextSurah(AudioVerseKey(114, 1)))
    }
}

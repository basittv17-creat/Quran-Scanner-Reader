package com.awasigogera.quranscan.reader.audio

import com.awasigogera.quranscan.reader.core.QuranVerseCounts

/** One continuous Quran sequence. Never wraps or skips a missing recording. */
object FullRecitationSequence {
    fun key(number: Int): AudioVerseKey {
        require(number in 1..QuranVerseCounts.totalVerses)
        var remaining = number
        for (surah in 1..114) {
            val count = QuranVerseCounts.counts[surah - 1]
            if (remaining <= count) return AudioVerseKey(surah, remaining)
            remaining -= count
        }
        error("Invalid verse number")
    }

    fun nextAyah(current: AudioVerseKey): AudioVerseKey? {
        val number = AyahAudioAddress.globalAyah(current)
        return if (number < QuranVerseCounts.totalVerses) key(number + 1) else null
    }

    fun nextSurah(key: AudioVerseKey): AudioVerseKey? =
        if (key.surah in 1..113) AudioVerseKey(key.surah + 1, 1) else null
}

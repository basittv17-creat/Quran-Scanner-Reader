package org.quranscan.reader.audio

import org.quranscan.reader.core.QuranVerseCounts

/** Stable Al Quran Cloud CDN address for one global ayah number. */
object AyahAudioAddress {
    const val EDITION = "ar.alafasy"
    const val BITRATE = 128
    const val CDN_BASE_URL = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/"

    fun globalAyah(key: AudioVerseKey): Int {
        require(QuranVerseCounts.valid(key.surah, key.ayah)) { "Invalid Quran verse reference" }
        var number = key.ayah
        for (surah in 1 until key.surah) number += QuranVerseCounts.counts[surah - 1]
        return number
    }

    fun url(key: AudioVerseKey): String = "$CDN_BASE_URL${globalAyah(key)}.mp3"
}

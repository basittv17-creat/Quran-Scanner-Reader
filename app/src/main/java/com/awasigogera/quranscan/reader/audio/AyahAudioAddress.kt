package com.awasigogera.quranscan.reader.audio

import com.awasigogera.quranscan.reader.core.QuranVerseCounts

/** Fixed, provider-published Hafs per-ayah recordings. No arbitrary URL input. */
enum class OnlineReciter(val cdnBase: String, val cachePrefix: String) {
    ABDUL_BASIT_192("https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/", "abdulbasit-192-"),
    ABDUL_BASIT_64("https://cdn.islamic.network/quran/audio/64/ar.abdulbasitmurattal/", "abdulbasit-64-"),
    ALAFASY_128("https://cdn.islamic.network/quran/audio/128/ar.alafasy/", "");

    companion object {
        const val PREFERENCE_KEY = "online_reciter"
        val DEFAULT = ABDUL_BASIT_192
        fun fromPreference(value: String?): OnlineReciter =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

object AyahAudioAddress {
    fun globalAyah(key: AudioVerseKey): Int {
        require(QuranVerseCounts.valid(key.surah, key.ayah)) { "Invalid Quran verse reference" }
        var number = key.ayah
        for (surah in 1 until key.surah) number += QuranVerseCounts.counts[surah - 1]
        return number
    }

    fun url(key: AudioVerseKey, reciter: OnlineReciter = OnlineReciter.DEFAULT): String =
        "${reciter.cdnBase}${globalAyah(key)}.mp3"

    // Keep historical Alafasy cache filenames, never reuse them for Abdul Basit.
    fun cacheStem(key: AudioVerseKey, reciter: OnlineReciter): String =
        "${reciter.cachePrefix}${globalAyah(key)}"

    fun isApprovedUrl(url: String): Boolean = OnlineReciter.entries.any { reciter ->
        val number = url.removePrefix(reciter.cdnBase).removeSuffix(".mp3").toIntOrNull()
        number != null && number in 1..6236 && url == "${reciter.cdnBase}$number.mp3"
    }
}

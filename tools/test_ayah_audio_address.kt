package com.awasigogera.quranscan.reader.audio

fun verifyAyahAudioAddress() {
    check(AyahAudioAddress.globalAyah(AudioVerseKey(1, 1)) == 1)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(2, 1)) == 8)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(2, 255)) == 262)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(114, 6)) == 6236)
    val key = AudioVerseKey(2, 153)
    check(OnlineReciter.fromPreference(null) == OnlineReciter.ABDUL_BASIT_192)
    check(OnlineReciter.fromPreference("bad") == OnlineReciter.ABDUL_BASIT_192)
    check(AyahAudioAddress.url(key) == "https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/160.mp3")
    check(AyahAudioAddress.url(key, OnlineReciter.ABDUL_BASIT_64) == "https://cdn.islamic.network/quran/audio/64/ar.abdulbasitmurattal/160.mp3")
    check(AyahAudioAddress.url(key, OnlineReciter.ALAFASY_128) == "https://cdn.islamic.network/quran/audio/128/ar.alafasy/160.mp3")
    check(OnlineReciter.entries.map { AyahAudioAddress.cacheStem(key, it) }.distinct().size == 3)
    check(AyahAudioAddress.cacheStem(key, OnlineReciter.ALAFASY_128) == "160")
    for (reciter in OnlineReciter.entries) {
        for (number in listOf(AudioVerseKey(1, 1), key, AudioVerseKey(114, 6))) {
            check(AyahAudioAddress.isApprovedUrl(AyahAudioAddress.url(number, reciter)))
        }
    }
    check(!AyahAudioAddress.isApprovedUrl("https://example.com/160.mp3"))
    check(!AyahAudioAddress.isApprovedUrl(OnlineReciter.DEFAULT.cdnBase + "0.mp3"))
    check(!AyahAudioAddress.isApprovedUrl(AyahAudioAddress.url(key) + "?other=1"))
    for (invalid in listOf(AudioVerseKey(0, 1), AudioVerseKey(1, 8), AudioVerseKey(115, 1))) {
        check(runCatching { AyahAudioAddress.globalAyah(invalid) }.isFailure)
    }
    println("PASS: reciter defaults, CDN ayah numbering, URL allowlist and separate offline cache identities")
}

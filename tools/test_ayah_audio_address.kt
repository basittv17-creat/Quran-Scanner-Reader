package org.quranscan.reader.audio

fun verifyAyahAudioAddress() {
    check(AyahAudioAddress.globalAyah(AudioVerseKey(1, 1)) == 1)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(2, 1)) == 8)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(2, 255)) == 262)
    check(AyahAudioAddress.globalAyah(AudioVerseKey(114, 6)) == 6236)
    check(AyahAudioAddress.url(AudioVerseKey(2, 255)) ==
        "https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3")
    for (invalid in listOf(AudioVerseKey(0, 1), AudioVerseKey(1, 8), AudioVerseKey(115, 1))) {
        check(runCatching { AyahAudioAddress.globalAyah(invalid) }.isFailure)
    }
    println("PASS: Alafasy CDN ayah numbering and URL allowlist")
}

package com.awasigogera.quranscan.reader.core

import android.os.SystemClock

/** Offline first. Only opted-in, uncertain OCR text may be sent, never images. */
internal object AutomaticQuranLookup {
    const val PREFERENCE = "automatic_online_quran_lookup"
    private val urduOnly = Regex("[ٹڈڑںھہۂےگپچژڤ]")
    private var lastAttempt: Long? = null

    internal fun query(readings: List<String>): String? =
        readings.asSequence().take(16).flatMap { it.lineSequence() }.take(80)
            .map { line -> line.trim().split(Regex("\\s+")).map { word ->
                if (urduOnly.containsMatchIn(word)) "" else VerseCandidates.normalizedWords(word).joinToString("")
            } }
            .flatMap { words -> words.windowed(3, 1).asSequence() }
            .filter { words -> words.all { it.length >= 2 } && words.sumOf { it.length } >= 9 }
            .maxByOrNull { words -> words.sumOf { it.length }.coerceAtMost(25) }
            ?.joinToString(" ")?.takeIf { it.length in 9..80 }

    private fun reserve(): Boolean = synchronized(this) {
        val now = SystemClock.elapsedRealtime()
        val previous = lastAttempt
        if (previous != null && now - previous in 0L..29_999L) false
        else { lastAttempt = now; true }
    }

    fun resolve(local: ScanVerseReview.Result, readings: List<String>, corpus: Map<VerseId, String>,
                enabled: Boolean, onOnlineStart: () -> Unit = {}, current: () -> Boolean): ScanVerseReview.Result {
        if (!enabled || !current() || local.autoVerse != null ||
            local.candidates.any { it.tokenCoverage >= 1f || it.wordCount >= 3 }) return local
        val phrase = query(readings) ?: return local
        if (!reserve() || !current()) return local
        onOnlineStart()
        val remote = runCatching { QuranOnlineSearch.find(phrase, corpus) }.getOrDefault(emptyList())
        if (!current()) return local
        if (remote.isEmpty()) return local.copy(onlineAttempted = true)
        return ScanVerseReview.Result((remote + local.candidates).distinctBy { it.id }.take(8), null,
            onlineAttempted = true, onlineFound = true)
    }
}

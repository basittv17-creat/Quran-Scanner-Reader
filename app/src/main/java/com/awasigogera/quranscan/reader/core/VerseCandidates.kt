package com.awasigogera.quranscan.reader.core

import java.text.Normalizer

/** Finds contiguous Quran word matches for review while preserving canonical text and positions. */
object VerseCandidates {
    data class Suggestion(
        val id: VerseId,
        val canonicalArabic: String,
        val tokenCoverage: Float,
        val firstWord: Int = -1,
        val wordCount: Int = 0
    )

    private val marks = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabic = Regex("[^\\p{IsArabic} \\t]")
    private val urduOnly = Regex("[ٹڈڑںھہۂےگپچژڤ]")
    private val whitespace = Regex("\\s+")
    private val arabicWord = Regex("[\\p{IsArabic}&&\\p{L}]+")

    private fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
        .replace(marks, "")
        .replace('ٱ', 'ا').replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ی', 'ي').replace('ک', 'ك')

    fun normalizedWords(text: String): List<String> = arabicWord.findAll(normalize(text))
        .map { it.value }.filter { it.length >= 2 }.toList()

    fun suggest(rawOcr: String, corpus: Map<VerseId, String>, limit: Int = 8): List<Suggestion> {
        if (rawOcr.length !in 1..20001 || corpus.size != 6236) return emptyList()
        // Keep boundaries between scripts, punctuation and lines so separate snippets cannot join.
        val withoutUrduWords = arabicWord.replace(Normalizer.normalize(rawOcr, Normalizer.Form.NFKC).replace(marks, "")) { word ->
            if (urduOnly.containsMatchIn(word.value)) "|" else word.value
        }
        val runs = normalize(withoutUrduWords).replace(nonArabic, "|").split('|').asSequence()
            .map { piece -> arabicWord.findAll(piece).map { it.value }.toList() }
            .filter { it.isNotEmpty() }
            .take(128)
            .toList()
        val positions = mutableMapOf<String, MutableList<Pair<List<String>, Int>>>()
        for (run in runs) {
            for (i in 0 until minOf(run.size, 512)) {
                val hits = positions.getOrPut(run[i]) { mutableListOf() }
                if (hits.size < 32) hits.add(run to i)
            }
        }
        if (positions.isEmpty()) return emptyList()

        // Keep the best contiguous run per ayah. A one-word match is still useful as
        // a review candidate, but it is never enough evidence for automatic recitation.
        val maximum = limit.coerceIn(1, 8)
        val bestByVerse = linkedMapOf<VerseId, Suggestion>()
        var longest = 0
        for ((id, arabic) in corpus) {
            // Keep the same whitespace boundaries as imported word-timing files.
            val canonicalWords = whitespace.split(arabic).map { word ->
                val normalized = normalize(word)
                arabicWord.findAll(normalized).joinToString("") { it.value }
            }
            var verseBest = 0
            var verseStart = -1
            for ((start, word) in canonicalWords.withIndex()) {
                if (word.length < 2) continue
                for ((run, index) in positions[word].orEmpty()) {
                    var count = 1
                    while (start + count < canonicalWords.size && index + count < run.size &&
                        canonicalWords[start + count].isNotEmpty() &&
                        canonicalWords[start + count] == run[index + count]) count++
                    if (count > verseBest || (count == verseBest && (verseStart < 0 || start < verseStart))) {
                        verseBest = count
                        verseStart = start
                    }
                }
            }
            if (verseBest == 0) continue
            if (verseBest > longest) {
                longest = verseBest
                bestByVerse.clear()
            }
            if (verseBest == longest) {
                val candidate = Suggestion(
                    id, arabic, verseBest.toFloat() / canonicalWords.size.coerceAtLeast(1),
                    verseStart, verseBest
                )
                val previous = bestByVerse[id]
                if (previous == null || candidate.tokenCoverage > previous.tokenCoverage ||
                    (candidate.tokenCoverage == previous.tokenCoverage && candidate.firstWord < previous.firstWord)) {
                    bestByVerse[id] = candidate
                }
            }
        }
        return bestByVerse.values
            .sortedWith(compareByDescending<Suggestion> { it.tokenCoverage }
                .thenBy { it.id.surah }.thenBy { it.id.ayah })
            .take(maximum)
    }

    /** Recover a review-only full-verse candidate from a short noisy OCR line. */
    fun suggestNoisyLine(lines: List<String>, corpus: Map<VerseId, String>): Suggestion? {
        if (corpus.size != 6236) return null
        val readings = lines.asSequence().flatMap { it.lineSequence() }
            .map { normalizedWords(it) }.filter { it.size in 3..9 }
            .map { it.joinToString("") }.filter { it.length in 16..36 }.distinct().take(8).toList()
        if (readings.isEmpty()) return null
        val keys = corpus.mapNotNull { (id, arabic) ->
            val key = normalizedWords(arabic).joinToString("")
            if (key.length in 11..41) Suggestion(id, arabic, 0f) to key else null
        }
        var best: Suggestion? = null
        for (reading in readings) {
            // Keep a two-edit lead over any other verse. A near match is never eligible for autoplay.
            val maxEdits = minOf(4, reading.length / 5)
            var closest = maxEdits + 2
            var runnerUp = maxEdits + 2
            var candidate: Suggestion? = null
            for ((possible, key) in keys) {
                if (kotlin.math.abs(key.length - reading.length) > closest + 1) continue
                val edits = editDistance(reading, key)
                if (edits < closest) {
                    runnerUp = closest
                    closest = edits
                    candidate = possible
                } else if (edits < runnerUp) {
                    runnerUp = edits
                }
            }
            if (candidate != null && closest <= maxEdits && runnerUp - closest >= 2) {
                if (best != null && best.id != candidate.id) return null
                best = candidate
            }
        }
        return best
    }

    private fun editDistance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for ((i, letter) in a.withIndex()) {
            current[0] = i + 1
            for (j in b.indices) {
                val substitution = previous[j] + if (letter == b[j]) 0 else 1
                current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, substitution)
            }
            val completed = current
            current = previous
            previous = completed
        }
        return previous.last()
    }
}

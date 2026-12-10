package com.awasigogera.quranscan.reader.core

/** Printed references are review hints, never evidence for autoplay. */
internal object PrintedVerseReference {
    private val reference = Regex("""^\s*([0-9]{1,3})\s*[:：]\s*([0-9]{1,3})\s*$""")
    fun parse(value: String): VerseId? {
        val ascii = value.map { c ->
            val digit = Character.digit(c, 10)
            if (digit >= 0) ('0'.code + digit).toChar() else c
        }.joinToString("")
        val match = reference.matchEntire(ascii) ?: return null
        return runCatching { VerseId(match.groupValues[1].toInt(), match.groupValues[2].toInt()) }.getOrNull()
    }
    fun find(readings: List<String>, corpus: Map<VerseId, String>): List<VerseCandidates.Suggestion> =
        readings.asSequence().flatMap { it.lineSequence() }.take(500)
            .mapNotNull(::parse).distinct().mapNotNull { id ->
                corpus[id]?.let { VerseCandidates.Suggestion(id, it, 0f) }
            }.take(8).toList()
}

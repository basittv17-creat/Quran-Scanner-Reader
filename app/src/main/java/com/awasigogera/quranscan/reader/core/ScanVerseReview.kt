package com.awasigogera.quranscan.reader.core

/** Keep OCR readings independent; the new models may suggest or veto, never authorize autoplay. */
internal object ScanVerseReview {
    data class Result(val candidates: List<VerseCandidates.Suggestion>, val autoVerse: VerseId?,
        val onlineAttempted: Boolean = false, val onlineFound: Boolean = false)

    fun evaluate(
        primary: String,
        sparse: String,
        supplemental: List<String>,
        noisyLines: List<String>,
        corpus: Map<VerseId, String>
    ): Result {
        if (corpus.size != QuranVerseCounts.totalVerses) return Result(emptyList(), null)
        val matcher = ConservativeVerseMatcher(corpus)
        val exact = matcher.matchAlternatives(primary, sparse)
        val page = QuranPageVerseMatcher.findAlternatives(primary, sparse, corpus)
        val extra = supplemental.asSequence().filter { it.isNotBlank() && it != primary && it != sparse }
            .distinct().take(2).toList()
        val supplementalExact = extra.mapNotNull {
            (matcher.match(it) as? RecognitionResult.VerifiedCandidate)?.match
        }
        val alternateFull = noisyLines.asSequence().filter { it.isNotBlank() && it != primary && it != sparse }
            .distinct().take(12).flatMap { reading ->
                val direct = (matcher.match(reading) as? RecognitionResult.VerifiedCandidate)?.match
                (listOfNotNull(direct?.let { VerseCandidates.Suggestion(it.id, it.canonicalArabic, 1f) }) +
                    QuranPageVerseMatcher.find(reading, corpus).matches).asSequence()
            }.toList()
        val fullMatches = (
            exact.map { VerseCandidates.Suggestion(it.id, it.canonicalArabic, 1f) } +
                page?.matches.orEmpty() +
                supplementalExact.map { VerseCandidates.Suggestion(it.id, it.canonicalArabic, 1f) } +
                extra.flatMap { QuranPageVerseMatcher.find(it, corpus).matches } + alternateFull
            ).distinctBy { it.id }
        if (fullMatches.isNotEmpty()) {
            val auto = (exact.singleOrNull()?.id ?: page?.autoPlayable?.id)
                ?.takeIf { fullMatches.size == 1 && fullMatches.single().id == it }
            return Result(fullMatches, auto)
        }
        val readings = (listOf(primary, sparse) + extra + noisyLines.take(12)).distinct()
        val references = PrintedVerseReference.find(readings, corpus)
        val near = VerseCandidates.suggestNoisyLine(readings, corpus)
        val reviews = readings
            .filter { it.isNotBlank() }
            .flatMap { VerseCandidates.suggest(it, corpus) }
            .sortedWith(compareByDescending<VerseCandidates.Suggestion> { it.wordCount }
                .thenByDescending { it.tokenCoverage }.thenBy { it.id.surah }.thenBy { it.id.ayah })
            .distinctBy { it.id }
            .take(8)
        return Result((references + listOfNotNull(near) + reviews)
            .distinctBy { it.id }.take(8), null)
    }
}

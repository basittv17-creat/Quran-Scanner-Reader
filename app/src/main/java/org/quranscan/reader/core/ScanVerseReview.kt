package org.quranscan.reader.core

/** Keep OCR readings independent; the new models may suggest or veto, never authorize autoplay. */
internal object ScanVerseReview {
    data class Result(val candidates: List<VerseCandidates.Suggestion>, val autoVerse: VerseId?)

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
        val fullMatches = (
            exact.map { VerseCandidates.Suggestion(it.id, it.canonicalArabic, 1f) } +
                page?.matches.orEmpty() +
                supplementalExact.map { VerseCandidates.Suggestion(it.id, it.canonicalArabic, 1f) }
            ).distinctBy { it.id }
        if (fullMatches.isNotEmpty()) {
            val auto = (exact.singleOrNull()?.id ?: page?.autoPlayable?.id)
                ?.takeIf { fullMatches.size == 1 && fullMatches.single().id == it }
            return Result(fullMatches, auto)
        }
        val reviews = (listOf(primary + "\n" + sparse) + extra)
            .filter { it.isNotBlank() }
            .flatMap { VerseCandidates.suggest(it, corpus) }
            .sortedWith(compareByDescending<VerseCandidates.Suggestion> { it.wordCount }
                .thenByDescending { it.tokenCoverage }.thenBy { it.id.surah }.thenBy { it.id.ayah })
            .distinctBy { it.id }
            .take(8)
        return Result(reviews.ifEmpty { listOfNotNull(VerseCandidates.suggestNoisyLine(noisyLines, corpus)) }, null)
    }
}

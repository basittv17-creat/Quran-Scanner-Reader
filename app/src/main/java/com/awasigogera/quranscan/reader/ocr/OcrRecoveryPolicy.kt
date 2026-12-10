package com.awasigogera.quranscan.reader.ocr

/** Soft additional-pass budget: a native recognition already in progress can finish later. */
internal class OcrRecoveryPolicy(private val clock: () -> Long) {
    private var firstPassAt: Long? = null
    fun markFirstPass() { if (firstPassAt == null) firstPassAt = clock() }
    fun baselineAllowed(): Boolean = firstPassAt?.let { clock() - it < 1_500L } ?: true
    fun additionalAllowed(): Boolean = firstPassAt?.let { clock() - it < 3_000L } ?: true
}

/** Script evidence only, not exact font identification. */
enum class ScriptHint {
    ARABIC_SCRIPT, URDU_INFLUENCED, UNKNOWN;
    companion object {
        private val urduLetters = setOf('ٹ', 'ڈ', 'ڑ', 'ں', 'ھ', 'ے', 'گ', 'پ', 'چ', 'ژ')
        fun fromReadings(readings: List<String>): ScriptHint {
            val evidence = readings.take(4).map { it.take(2000) }
            if (evidence.any { text -> text.filter { it in urduLetters }.toSet().size >= 2 }) return URDU_INFLUENCED
            if (evidence.any { text -> text.count { it in '\u0621'..'\u064A' } >= 4 }) return ARABIC_SCRIPT
            return UNKNOWN
        }
    }
}

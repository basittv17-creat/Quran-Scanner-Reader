package com.awasigogera.quranscan.reader.core

/** Pure, bounded Otsu threshold selection so the image conversion can be unit tested. */
internal object OtsuThreshold {
    fun calculate(histogram: IntArray): Int {
        require(histogram.size == 256)
        require(histogram.all { it >= 0 })
        val total = histogram.sumOf { it.toLong() }
        if (total == 0L) return 127
        val totalSum = histogram.indices.sumOf { it.toLong() * histogram[it] }
        var backgroundWeight = 0L
        var backgroundSum = 0L
        var maximumVariance = -1.0
        var threshold = 127
        for (level in 0..255) {
            backgroundWeight += histogram[level]
            if (backgroundWeight == 0L) continue
            val foregroundWeight = total - backgroundWeight
            if (foregroundWeight == 0L) break
            backgroundSum += level.toLong() * histogram[level]
            val backgroundMean = backgroundSum.toDouble() / backgroundWeight
            val foregroundMean = (totalSum - backgroundSum).toDouble() / foregroundWeight
            val difference = backgroundMean - foregroundMean
            val variance = backgroundWeight.toDouble() * foregroundWeight.toDouble() * difference * difference
            if (variance > maximumVariance) {
                maximumVariance = variance
                threshold = level
            }
        }
        return threshold
    }
}

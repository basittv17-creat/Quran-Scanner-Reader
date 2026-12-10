package com.awasigogera.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.awasigogera.quranscan.reader.core.OtsuThreshold

class OtsuThresholdTest {
    @Test fun separatesBlackInkFromWhitePaperAtTheThresholdBoundary() {
        val histogram = IntArray(256)
        histogram[0] = 500
        histogram[255] = 500
        val threshold = OtsuThreshold.calculate(histogram)

        assertEquals(0, threshold)
        assertFalse(0 > threshold)
        assertTrue(255 > threshold)
    }

    @Test fun selectsAThresholdBetweenTwoGrayLevels() {
        val histogram = IntArray(256)
        histogram[24] = 100
        histogram[210] = 900
        val threshold = OtsuThreshold.calculate(histogram)

        assertEquals(24, threshold)
        assertFalse(24 > threshold)
        assertTrue(210 > threshold)
    }

    @Test fun uniformAndEmptyImagesUseSafeFallbackThreshold() {
        val empty = IntArray(256)
        val uniform = IntArray(256).apply { this[180] = 1000 }

        assertEquals(127, OtsuThreshold.calculate(empty))
        assertEquals(127, OtsuThreshold.calculate(uniform))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsHistogramWithWrongLength() {
        OtsuThreshold.calculate(IntArray(255))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeHistogramCounts() {
        OtsuThreshold.calculate(IntArray(256).apply { this[20] = -1 })
    }
}

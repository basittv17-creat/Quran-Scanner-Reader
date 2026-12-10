package com.awasigogera.quranscan.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import com.awasigogera.quranscan.reader.ocr.ArabicOcrPassPlan

class ArabicOcrPassPlanTest {
    @Test fun everyPrintProfileUsesAllGeneralArabicLayoutsInDifferentOrder() {
        val expected = setOf(
            ArabicOcrPassPlan.Layout.AUTO,
            ArabicOcrPassPlan.Layout.SINGLE_BLOCK,
            ArabicOcrPassPlan.Layout.SINGLE_COLUMN
        )
        val auto = ArabicOcrPassPlan.layouts("AUTO")
        val indoPak = ArabicOcrPassPlan.layouts("INDO_PAK")
        val madani = ArabicOcrPassPlan.layouts("MADANI")

        assertEquals(expected, auto.toSet())
        assertEquals(expected, indoPak.toSet())
        assertEquals(expected, madani.toSet())
        assertNotEquals(auto, indoPak)
        assertNotEquals(auto, madani)
    }

    @Test fun unknownProfileSafelyFallsBackToAutomaticLayoutOrder() {
        assertEquals(ArabicOcrPassPlan.layouts("AUTO"), ArabicOcrPassPlan.layouts("unknown"))
    }

    @Test fun fallbackModelsAreBoundedAndPrioritizedByProfile() {
        val arabic = ArabicOcrPassPlan.SupplementalModel.ARABIC_SCRIPT
        val urdu = ArabicOcrPassPlan.SupplementalModel.URDU
        assertEquals(listOf(urdu, arabic), ArabicOcrPassPlan.supplementalModels("INDO_PAK", 4500))
        assertEquals(listOf(arabic, urdu), ArabicOcrPassPlan.supplementalModels("MADANI", 9100))
        assertEquals(listOf(urdu), ArabicOcrPassPlan.supplementalModels("INDO_PAK", 0, automaticCamera = true))
        assertEquals(listOf(arabic), ArabicOcrPassPlan.supplementalModels("AUTO", -1, automaticCamera = true))
        assertEquals(emptyList<ArabicOcrPassPlan.SupplementalModel>(),
            ArabicOcrPassPlan.supplementalModels("AUTO", 9200))
    }

    @Test fun pageBandsKeepFullArabicLineWidthAndUseBoundedHorizontalStrips() {
        assertEquals(2, ArabicOcrPassPlan.pageBandCount(1500, 1000))
        assertEquals(3, ArabicOcrPassPlan.pageBandCount(1000, 1500))
        assertEquals(2, ArabicOcrPassPlan.pageBandCount(900, 700))
        assertEquals(2, ArabicOcrPassPlan.pageBandCount(700, 900))
        assertEquals(0, ArabicOcrPassPlan.pageBandCount(500, 500))
        assertEquals(0, ArabicOcrPassPlan.pageBandCount(640, 320))
        assertEquals(0, ArabicOcrPassPlan.pageBandCount(900, 200))
        assertEquals(2, ArabicOcrPassPlan.pageBandCount(1200, 900))
        assertEquals(3, ArabicOcrPassPlan.pageBandCount(1200, 1400))
    }
}

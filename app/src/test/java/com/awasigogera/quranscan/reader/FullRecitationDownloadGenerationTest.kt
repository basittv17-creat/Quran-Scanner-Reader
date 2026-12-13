package com.awasigogera.quranscan.reader

import com.awasigogera.quranscan.reader.audio.FullRecitationDownloadGeneration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FullRecitationDownloadGenerationTest {
    @Test fun repairRejectsEarlierDownloadCompletion() {
        val generation = FullRecitationDownloadGeneration()
        val previous = generation.capture()
        assertTrue(generation.accepts(previous))
        generation.invalidate()
        assertFalse(generation.accepts(previous))
        assertTrue(generation.accepts(generation.capture()))
    }

    @Test fun cancelAndRepeatedRepairRejectAllPriorEpochs() {
        val generation = FullRecitationDownloadGeneration()
        val first = generation.capture()
        generation.invalidate()
        val second = generation.capture()
        generation.invalidate()
        assertFalse(generation.accepts(first))
        assertFalse(generation.accepts(second))
        assertTrue(generation.accepts(generation.capture()))
    }
}

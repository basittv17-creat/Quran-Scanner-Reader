package com.awasigogera.quranscan.reader

import com.awasigogera.quranscan.reader.ocr.OcrRecoveryPolicy
import com.awasigogera.quranscan.reader.ocr.ScriptHint
import org.junit.Assert.*
import org.junit.Test

class OcrRecoveryPolicyTest {
    @Test fun retryBudgetStartsAfterFirstPass() {
        var now = 0L
        val budget = OcrRecoveryPolicy { now }
        now = 5000
        assertTrue(budget.baselineAllowed())
        budget.markFirstPass()
        now = 6499
        assertTrue(budget.baselineAllowed())
        now = 6500
        assertFalse(budget.baselineAllowed())
        assertTrue(budget.additionalAllowed())
        budget.markFirstPass()
        now = 8000
        assertFalse(budget.additionalAllowed())
    }
    @Test fun scriptHintsAreNotFontNames() {
        assertEquals(ScriptHint.UNKNOWN, ScriptHint.fromReadings(listOf("123")))
        assertEquals(ScriptHint.ARABIC_SCRIPT, ScriptHint.fromReadings(listOf("الحمد لله")))
        assertEquals(ScriptHint.URDU_INFLUENCED, ScriptHint.fromReadings(listOf("پڑھنے")))
    }
}

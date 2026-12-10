package com.awasigogera.quranscan.reader

import android.content.Context
import com.awasigogera.quranscan.reader.ocr.AdvancedOcrModels
import com.awasigogera.quranscan.reader.ocr.OfflineArabicOcr
import com.awasigogera.quranscan.reader.ocr.ScriptHint
import com.awasigogera.quranscan.reader.core.ScanVerseReview

internal object OcrScanFeedback {
    fun requestIfUncertain(context: Context, scan: OfflineArabicOcr.Scan, local: ScanVerseReview.Result): AdvancedOcrModels.Request? {
        if (local.autoVerse != null || local.candidates.any { it.tokenCoverage >= 1f || it.wordCount >= 3 }) return null
        return AdvancedOcrModels.request(context, AdvancedOcrModels.modelFor(scan.scriptHint, scan.profile.name))
    }

    fun messages(context: Context, scan: OfflineArabicOcr.Scan, request: AdvancedOcrModels.Request?): List<String> {
        val hint = when (scan.scriptHint) {
            ScriptHint.ARABIC_SCRIPT -> R.string.scan_script_arabic
            ScriptHint.URDU_INFLUENCED -> R.string.scan_script_urdu
            ScriptHint.UNKNOWN -> R.string.scan_script_unknown
        }
        return listOfNotNull(context.getString(hint),
            context.getString(R.string.scan_advanced_used).takeIf { scan.advancedModelUsed },
            when (request) {
                AdvancedOcrModels.Request.QUEUED, AdvancedOcrModels.Request.PENDING -> context.getString(R.string.scan_advanced_pending)
                AdvancedOcrModels.Request.RETRY_LATER -> context.getString(R.string.scan_advanced_retry)
                AdvancedOcrModels.Request.READY -> context.getString(R.string.scan_advanced_ready)
                else -> null
            })
    }
}

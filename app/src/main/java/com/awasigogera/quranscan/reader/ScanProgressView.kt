package com.awasigogera.quranscan.reader

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Real indeterminate activity indicator; no fabricated completion percentage. */
internal class ScanProgressView(context: Context) : LinearLayout(context) {
    private val gold = Color.rgb(216, 173, 86)
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
    private val spinner = ProgressBar(context).apply {
        isIndeterminate = true
        indeterminateTintList = ColorStateList.valueOf(gold)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val message = TextView(context).apply {
        setTextColor(gold)
        textSize = 15f
        gravity = Gravity.CENTER
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.rgb(12, 83, 65))
        setPadding(dp(12), dp(12), dp(12), dp(12))
        addView(spinner, LayoutParams(dp(48), dp(48)))
        addView(message, LayoutParams(-1, -2).apply { topMargin = dp(8) })
        visibility = View.GONE
    }
    fun show(stage: Int) {
        message.setText(stage)
        visibility = View.VISIBLE
        spinner.visibility = View.VISIBLE
    }
    fun hide() { visibility = View.GONE }
}

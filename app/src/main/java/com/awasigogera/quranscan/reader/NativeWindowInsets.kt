package com.awasigogera.quranscan.reader

import android.view.View
import android.view.Window
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** Use the same edge-to-edge behavior on older Android and enforced API 35+ windows. */
fun Window.enableReaderEdgeToEdge() {
    WindowCompat.enableEdgeToEdge(this)
    // Reader windows use dark green backgrounds; keep light system-bar icons.
    WindowCompat.getInsetsController(this, decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}

/** Keep native controls clear of system bars, cutouts and the keyboard. */
fun View.applyReaderInsets() {
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
        view.setPadding(left + safe.left, top + safe.top, right + safe.right, bottom + safe.bottom)
        insets
    }
    // Several screens install this listener before setContentView. Request again
    // when attached so the first layout also receives the current insets.
    if (isAttachedToWindow) {
        ViewCompat.requestApplyInsets(this)
    } else {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                view.removeOnAttachStateChangeListener(this)
                ViewCompat.requestApplyInsets(view)
            }
            override fun onViewDetachedFromWindow(view: View) = Unit
        })
    }
}

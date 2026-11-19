package com.waveline.localnotifications.ui.common

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Draws the app edge-to-edge (enforced from Android 15 for apps targeting SDK 35).
 * Status bar icons are light because every screen has a primary-coloured app bar
 * behind them.
 */
fun ComponentActivity.enableEdgeToEdgeWithLightStatusIcons() {
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
}

/**
 * Pads this view by the system bars (and display cutout) so its content is not
 * drawn under them. Left/right insets are always applied; [top] and [bottom] opt in
 * so the app bar takes the status bar and the content takes the navigation bar.
 * The view's original padding is preserved.
 */
fun View.applySystemBarsPadding(top: Boolean = false, bottom: Boolean = false) {
    val initialLeft = paddingLeft
    val initialTop = paddingTop
    val initialRight = paddingRight
    val initialBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
        )
        view.updatePadding(
            left = initialLeft + bars.left,
            top = initialTop + if (top) bars.top else 0,
            right = initialRight + bars.right,
            bottom = initialBottom + if (bottom) bars.bottom else 0,
        )
        insets
    }
}

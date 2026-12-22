package io.github.mikadolebg.qurancompanion

import android.view.View

/**
 * Keeps [band] and [content] clear of the system's bars, of the camera and of the keyboard, the
 * band's colour going on under the status bar. Zeros where the system does it (before Android 15).
 */
@Suppress("DEPRECATION") // one call for every version, the keyboard included
fun keepClear(band: View, content: View) {
    (band.parent as View).setOnApplyWindowInsetsListener { _, insets ->
        insets.run {
            band.setPadding(systemWindowInsetLeft, systemWindowInsetTop, systemWindowInsetRight, 0)
            content.setPadding(systemWindowInsetLeft, 0, systemWindowInsetRight, systemWindowInsetBottom)
        }
        insets.consumeSystemWindowInsets()
    }
}

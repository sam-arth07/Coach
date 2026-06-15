package com.example.coach

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.os.Build
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()


@Composable
actual fun SystemAppearance(isDark: Boolean) {
    val view = LocalView.current

    if (!view.isInEditMode) {
        DisposableEffect(isDark) {
            val window = view.context.findWindow()

            if (window != null) {
                val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

                // true = Dark Icons (for Light Mode)
                // false = White Icons (for Dark Mode)
                windowInsetsController.isAppearanceLightStatusBars = !isDark
                windowInsetsController.isAppearanceLightNavigationBars = !isDark
            }

            onDispose {}
        }
    }
}

// Helper function to safely extract Activity Window across CMP contexts
private fun Context.findWindow(): Window? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context.window
        context = context.baseContext
    }
    return null
}
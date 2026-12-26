package com.example.coach

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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

/**
 * Returns a lambda that launches the platform chooser for [Intent.ACTION_SEND].
 * Context is captured at composition time and stable across recompositions.
 */
@Composable
actual fun rememberShareText(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text: String ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, null))
        }
    }
}

/** Pixels. The picker halves the photo until it fits. */
actual val readablePhotoSize: Int = 2048

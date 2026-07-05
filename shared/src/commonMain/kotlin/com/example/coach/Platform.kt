package com.example.coach

import androidx.compose.runtime.Composable

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

/**
 * Platform-specific styling for system bars (status bar, navigation bar).
 * @param isDark Whether the current theme is dark.
 */
@Composable
expect fun SystemAppearance(isDark: Boolean)

/**
 * Returns a lambda that triggers the platform's native share sheet for the
 * given text. Composable so that Android can capture [LocalContext] at
 * call-site; the returned lambda is stable and safe to call from click handlers.
 *
 * Usage (in a Screen composable):
 * ```
 * val shareText = rememberShareText()
 * ShareOptionButton { shareText("coachapp://coach/$id") }
 * ```
 */
@Composable
expect fun rememberShareText(): (String) -> Unit

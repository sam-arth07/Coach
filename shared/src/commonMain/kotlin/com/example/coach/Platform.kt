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

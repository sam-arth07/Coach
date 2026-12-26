package com.example.coach.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.example.coach.SystemAppearance

/**
 * The primary Design System entry point for the Coach project.
 * Uses CompositionLocal to provide a robust, scalable theming foundation.
 */
@Composable
fun CoachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkCoachColors else LightCoachColors
    val typography = DefaultCoachTypography
    val spacing = CoachSpacing()
    val shapes = CoachShapes()

    SystemAppearance(isDark = darkTheme)

    CompositionLocalProvider(
        LocalCoachColors provides colors,
        LocalCoachTypography provides typography,
        LocalCoachSpacing provides spacing,
        LocalCoachShapes provides shapes
    ) {
        // Also provide MaterialTheme for standard components compatibility
        MaterialTheme(colorScheme = colors.toMaterial()) {
            // Text and icons that are not in a Material container and have no color of their own.
            CompositionLocalProvider(LocalContentColor provides colors.textPrimary, content = content)
        }
    }
}

/**
 * Easy access object for the Coach Design System tokens.
 */
object CoachTheme {
    val colors: CoachColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachColors.current

    val typography: CoachTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachTypography.current

    val spacing: CoachSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachSpacing.current

    val shapes: CoachShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachShapes.current
}

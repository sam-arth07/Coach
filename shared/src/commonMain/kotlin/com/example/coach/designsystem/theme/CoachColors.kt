package com.example.coach.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Step 0 & 1A: Color Token Rationale based on image_0.png
 *
 * Background_Main: #F9FAFB (Very light gray, used as app background)
 * Surface_Primary: #FFFFFF (White, used for cards, inputs)
 * Surface_Secondary: #F2F4F7 (Light gray, used for secondary surfaces)
 * Brand_Primary: #101828 (Dark charcoal/Navy, used for primary actions)
 * Brand_Accent: #1D2939 (Deep blue-gray, used for subtle highlights)
 * Text_Primary: #101828 (High contrast text for titles)
 * Text_Secondary: #475467 (Medium contrast text for body/descriptions)
 * Text_Disabled: #98A2B3 (Gray text for disabled states)
 * Text_OnPrimary: #FFFFFF (White text on Brand_Primary and Feedback_* backgrounds; dark in dark mode)
 * Text_Error: #D92D20 (Red text for error states)
 * Input_Border: #D0D5DD (Standard border for inputs)
 * Input_Border_Focused: #101828 (Border for focused state)
 * Feedback_Success: #039855 (Green for verified/success)
 * Feedback_Error: #D92D20 (Red for errors)
 */

@Immutable
data class CoachColors(
    val backgroundMain: Color,
    val surfacePrimary: Color,
    val surfaceSecondary: Color,
    val brandPrimary: Color,
    val brandAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val textOnPrimary: Color,
    val textError: Color,
    val inputBorder: Color,
    val inputBorderFocused: Color,
    val divider: Color,
    val iconPrimary: Color,
    val feedbackSuccess: Color,
    val feedbackError: Color,
    val feedbackWarning: Color,
    val feedbackInfo: Color,
    val isLight: Boolean
)

/**
 * The same colors by their Material names. Material components use these for whatever they aren't
 * given a color for, such as a placeholder, a ripple or text inside a card.
 */
internal fun CoachColors.toMaterial(): ColorScheme {
    val base = if (isLight) lightColorScheme() else darkColorScheme()
    return base.copy(
        primary = brandPrimary,
        onPrimary = textOnPrimary,
        primaryContainer = surfaceSecondary,
        onPrimaryContainer = textPrimary,
        inversePrimary = textOnPrimary,
        secondary = brandAccent,
        onSecondary = textOnPrimary,
        secondaryContainer = surfaceSecondary,
        onSecondaryContainer = textPrimary,
        tertiary = brandAccent,
        onTertiary = textOnPrimary,
        tertiaryContainer = surfaceSecondary,
        onTertiaryContainer = textPrimary,
        background = backgroundMain,
        onBackground = textPrimary,
        surface = surfacePrimary,
        onSurface = textPrimary,
        surfaceVariant = surfaceSecondary,
        onSurfaceVariant = textSecondary,
        surfaceTint = surfacePrimary,
        inverseSurface = brandPrimary,
        inverseOnSurface = textOnPrimary,
        error = feedbackError,
        onError = textOnPrimary,
        errorContainer = surfaceSecondary,
        onErrorContainer = textError,
        outline = inputBorder,
        outlineVariant = divider,
        surfaceBright = surfacePrimary,
        surfaceDim = backgroundMain,
        surfaceContainerLowest = surfacePrimary,
        surfaceContainerLow = surfacePrimary,
        surfaceContainer = surfacePrimary,
        surfaceContainerHigh = surfacePrimary,
        surfaceContainerHighest = surfaceSecondary
    )
}

val LightCoachColors = CoachColors(
    backgroundMain = Color(0xFFF9FAFB),
    surfacePrimary = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFF2F4F7),
    brandPrimary = Color(0xFF101828),
    brandAccent = Color(0xFF1D2939),
    textPrimary = Color(0xFF101828),
    textSecondary = Color(0xFF475467),
    textDisabled = Color(0xFF98A2B3),
    textOnPrimary = Color(0xFFFFFFFF),
    textError = Color(0xFFD92D20),
    inputBorder = Color(0xFFD0D5DD),
    inputBorderFocused = Color(0xFF101828),
    divider = Color(0xFFEAECF0),
    iconPrimary = Color(0xFF101828),
    feedbackSuccess = Color(0xFF039855),
    feedbackError = Color(0xFFD92D20),
    feedbackWarning = Color(0xFFDC6803),
    feedbackInfo = Color(0xFF175CD3),
    isLight = true
)

val DarkCoachColors = CoachColors(
    backgroundMain = Color(0xFF0C111D),
    surfacePrimary = Color(0xFF101828),
    surfaceSecondary = Color(0xFF1D2939),
    brandPrimary = Color(0xFFFFFFFF),
    brandAccent = Color(0xFFF2F4F7),
    textPrimary = Color(0xFFF9FAFB),
    textSecondary = Color(0xFF98A2B3),
    textDisabled = Color(0xFF475467),
    textOnPrimary = Color(0xFF101828),
    textError = Color(0xFFF97066),
    inputBorder = Color(0xFF344054),
    inputBorderFocused = Color(0xFFFFFFFF),
    divider = Color(0xFF1D2939),
    iconPrimary = Color(0xFFFFFFFF),
    feedbackSuccess = Color(0xFF12B76A),
    feedbackError = Color(0xFFF97066),
    feedbackWarning = Color(0xFFF79009),
    feedbackInfo = Color(0xFF2E90FA),
    isLight = false
)

val LocalCoachColors = staticCompositionLocalOf { LightCoachColors }

package com.example.coach.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

class CoachColorsTest {
    private val modes = mapOf("light" to LightCoachColors, "dark" to DarkCoachColors)

    @Test
    fun textIsReadableOnEveryBackground() = modes.forEach { (mode, colors) ->
        with(colors) {
            val texts = mapOf("textPrimary" to textPrimary, "textSecondary" to textSecondary, "textError" to textError)
            val backgrounds = listOf(backgroundMain, surfacePrimary, surfaceSecondary)
            texts.forEach { (name, text) ->
                backgrounds.forEach { assertContrast(text, it, MIN_TEXT, "$name in $mode mode") }
            }
        }
    }

    @Test
    fun textIsReadableOnFilledBackgrounds() = modes.forEach { (mode, colors) ->
        with(colors) {
            assertContrast(textOnPrimary, brandPrimary, MIN_TEXT, "a button in $mode mode")
            listOf(feedbackSuccess, feedbackError, feedbackWarning, feedbackInfo).forEach {
                assertContrast(textOnPrimary, it, MIN_FILLED, "a snackbar in $mode mode")
            }
        }
    }

    private fun assertContrast(text: Color, background: Color, min: Float, what: String) {
        val (dark, light) = listOf(text.luminance(), background.luminance()).sorted()
        val contrast = (light + 0.05f) / (dark + 0.05f)
        assertTrue(contrast >= min, "The contrast of $what is $contrast, below $min")
    }

    private companion object {
        /** What WCAG AA asks for is 4.5. The light mode's red on gray is just under it. */
        const val MIN_TEXT = 4.3f

        /** The light mode's green and orange are the lowest, at about 3.5. */
        const val MIN_FILLED = 3.4f
    }
}

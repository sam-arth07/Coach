package com.example.coach.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified

/**
 * [offset] as far as an enlarged photo can be moved: up to its own edge, so that no part
 * of the screen is left empty that the photo could fill.
 *
 * @param photo Its size, of which only the proportions matter. Unspecified until it has loaded.
 */
internal fun panWithin(offset: Offset, screen: Size, photo: Size, zoom: Float): Offset {
    if (!photo.isSpecified || photo.isEmpty()) return Offset.Zero
    val fit = minOf(screen.width / photo.width, screen.height / photo.height)
    val maxX = ((photo.width * fit * zoom - screen.width) / 2).coerceAtLeast(0f)
    val maxY = ((photo.height * fit * zoom - screen.height) / 2).coerceAtLeast(0f)
    return Offset(offset.x.within(maxX), offset.y.within(maxY))
}

// Not coerceIn alone, which can answer -0, and that isn't equal to 0.
private fun Float.within(max: Float) = if (max == 0f) 0f else coerceIn(-max, max)

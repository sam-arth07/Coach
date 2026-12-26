package com.example.coach.designsystem.components

import kotlin.math.roundToInt

/** "4.3 (12)", "5" or, without a rating, "--". */
internal fun ratingLabel(rating: Double?, ratingCount: Int? = null): String {
    if (rating == null) return "--"
    // Cutting off instead of rounding would show 4.3, which is 4.29999..., as 4.2.
    val tenths = (rating * 10).roundToInt()
    val label = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    return if (ratingCount != null) "$label ($ratingCount)" else label
}

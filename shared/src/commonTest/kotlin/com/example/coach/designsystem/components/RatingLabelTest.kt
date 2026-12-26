package com.example.coach.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals

class RatingLabelTest {
    @Test
    fun showsEveryTenthAsItIs() {
        for (tenths in 10..50) {
            val expected = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
            assertEquals(expected, ratingLabel(tenths / 10.0))
        }
    }

    @Test
    fun roundsAndAddsTheCount() {
        assertEquals("4.7 (3)", ratingLabel(14 / 3.0, ratingCount = 3))
        assertEquals("5 (40)", ratingLabel(4.96, ratingCount = 40))
        assertEquals("--", ratingLabel(null))
    }
}

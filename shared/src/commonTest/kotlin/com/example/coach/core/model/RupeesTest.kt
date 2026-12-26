package com.example.coach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RupeesTest {
    @Test
    fun groupsDigitsAsInIndia() {
        val expected = mapOf(0L to "₹0", 800L to "₹800", 9_600L to "₹9,600", 125_000L to "₹1,25,000", 12_345_678L to "₹1,23,45,678")
        expected.forEach { (amount, text) -> assertEquals(text, amount.inRupees()) }
    }
}

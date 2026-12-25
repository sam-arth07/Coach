package com.example.coach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CountryTest {
    private fun country(isoCode: String) = SUPPORTED_COUNTRIES.first { it.isoCode == isoCode }

    @Test
    fun everyUsualWayToWriteANumberGivesTheSameOne() {
        listOf("9876543210", "09876543210", "+91 98765 43210", "919876543210", "+91 09876543210", "00919876543210").forEach {
            assertEquals("+919876543210", country("IN").toE164(it), it)
        }
        assertEquals("+15555550100", country("US").toE164("+1 (555) 555-0100"))
        assertEquals("+447911123456", country("GB").toE164("07911 123456"))
        assertEquals("+447911123456", country("GB").toE164("+44 7911 123456"))
        assertEquals("+447911123456", country("GB").toE164("0044 7911 123456"))
        assertEquals("+447911123456", country("GB").toE164(" (+44) 7911 123456"))
    }

    @Test
    fun aNumberThatStartsLikeTheDialCodeIsKeptWhole() {
        assertEquals("+919198765432", country("IN").toE164("9198765432"))
    }

    @Test
    fun wrongLengthIsRefused() {
        listOf("", "+", "987654321", "98765432100", "+4479111234567").forEach {
            assertNull(country("IN").toE164(it), it)
        }
        assertNull(country("GB").toE164("07911"))
    }

    @Test
    fun aNumberFromAnotherCountryIsRefused() {
        assertNull(country("GB").toE164("+91 98765 43210"))
        assertNull(country("GB").toE164("0091 98765 43210"))
    }
}

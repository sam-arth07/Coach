package com.example.coach.core.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OtpCodeTest {
    @Test
    fun findsTheCodeWhereverItIs() {
        assertEquals("482913", findOtpCode("482913 is your verification code for COACH."))
        assertEquals("012345", findOtpCode("Your code: 012345. Don't share it."))
        assertEquals("482913", findOtpCode("Call 18001234567 for help. Code:\n482913"))
    }

    @Test
    fun ignoresTextsWithoutOne() {
        assertNull(findOtpCode("Your parcel 12345678 arrives at 10:30"))
        assertNull(findOtpCode(""))
    }
}

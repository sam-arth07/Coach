package com.example.coach.feature.onboarding

import com.example.coach.core.model.SUPPORTED_COUNTRIES
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.feature.onboarding.MobileVerificationContract.Intent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MobileVerificationViewModelTest {
    private val viewModel = MobileVerificationViewModel(FakeAuthClient())

    @Test
    fun pastedNumberKeepsItsPlusWhateverComesBeforeIt() {
        viewModel.handleIntent(Intent.OnCountrySelected(SUPPORTED_COUNTRIES.first { it.isoCode == "GB" }))
        viewModel.handleIntent(Intent.OnMobileNumberChange("\u202A(+44) 7911 123456"))

        assertEquals("+447911123456", viewModel.state.value.mobileNumber)
        assertEquals("+447911123456", viewModel.state.value.e164Number)
    }

    @Test
    fun sendIsOnlyPossibleForAWholeNumberInTheChosenCountry() {
        viewModel.handleIntent(Intent.OnTermsAcceptedChange(true))
        viewModel.handleIntent(Intent.OnMobileNumberChange("98765"))
        assertFalse(viewModel.state.value.isSendOtpEnabled)

        viewModel.handleIntent(Intent.OnMobileNumberChange("9876543210"))
        assertTrue(viewModel.state.value.isSendOtpEnabled)
    }
}

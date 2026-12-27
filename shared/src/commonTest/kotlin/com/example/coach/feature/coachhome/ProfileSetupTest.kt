package com.example.coach.feature.coachhome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockProfileImageRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.SessionPackage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSetupTest {
    private val profiles = MockCoachProfileRepository()
    private val viewModel by lazy {
        EditCoachProfileViewModel(profiles, MockCoachRepository(profiles), MockProfileImageRepository())
    }
    private val effects = mutableListOf<EditCoachProfileContract.Effect>()
    private val section get() = viewModel.state.value.section

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.open(profile: CoachProfile, start: ProfileSection) {
        profiles.update(profile)
        backgroundScope.launch { viewModel.effect.collect(effects::add) }
        send(EditCoachProfileContract.Intent.Load(start))
    }

    private fun TestScope.send(vararg intents: EditCoachProfileContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        advanceTimeBy(5_000)
    }

    @Test
    fun eachStepIsSavedAndLeadsToTheNextOpenOne() = runTest {
        open(CoachProfile(), ProfileSection.PRICING)
        send(EditCoachProfileContract.Intent.OnPriceChanged("500"))
        viewModel.handleIntent(EditCoachProfileContract.Intent.OnSaveClicked)
        runCurrent()
        assertTrue(viewModel.state.value.isSaving)
        // Too late, the first one is on its way.
        viewModel.handleIntent(EditCoachProfileContract.Intent.OnPriceChanged("600"))
        advanceTimeBy(5_000)
        assertEquals(500, profiles.profile.value.pricePerSession)
        assertEquals(ProfileSection.DELIVERY_MODE, section)
        assertFalse(viewModel.state.value.hasUnsavedChanges)
        assertTrue(viewModel.state.value.steps.first { it.section == ProfileSection.PRICING }.done)

        send(EditCoachProfileContract.Intent.OnSkipClicked)
        assertEquals(null, profiles.profile.value.deliveryMode)
        assertEquals(ProfileSection.PHOTOS, section)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun aSkippedStepDoesNotComeAgainAndTheHoursAreLast() = runTest {
        open(ready.copy(bio = "", availabilitySet = false), ProfileSection.BIO)
        send(EditCoachProfileContract.Intent.OnSkipClicked)
        assertEquals(ProfileSection.AVAILABILITY, section)

        send(EditCoachProfileContract.Intent.OnAvailabilityToggled, EditCoachProfileContract.Intent.OnSaveClicked)
        assertTrue(profiles.profile.value.availabilitySet)
        assertEquals(listOf<Any>(EditCoachProfileContract.Effect.ContinueWithSessionHours), effects)
    }

    @Test
    fun aTypedPackageIsSavedWithoutTappingAdd() = runTest {
        open(ready.copy(packages = emptyList()), ProfileSection.PACKAGES)
        send(EditCoachProfileContract.Intent.OnNewPackageNameChanged("Starter"), EditCoachProfileContract.Intent.OnSaveClicked)
        // The prices are missing.
        assertEquals(ProfileSection.PACKAGES, section)
        assertEquals(emptyList(), profiles.profile.value.packages)

        send(
            EditCoachProfileContract.Intent.OnNewPackageHourlyChanged("500"),
            EditCoachProfileContract.Intent.OnNewPackageMonthlyChanged("4000"),
            EditCoachProfileContract.Intent.OnSaveClicked
        )
        assertEquals(listOf("Starter"), profiles.profile.value.packages.map { it.name })
    }

    /** Only the hours are missing. */
    private val ready = CoachProfile(
        pricePerSession = 500,
        deliveryMode = DeliveryMode.REMOTE,
        galleryRefs = listOf("a"),
        bio = "Hi",
        categoryIds = listOf("yoga"),
        experienceYears = 3,
        packages = listOf(SessionPackage("Monthly", 500, 4000)),
        availabilitySet = true
    )
}

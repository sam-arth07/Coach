package com.example.coach.feature.booking

import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.HoursWindow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class SessionHoursViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val bookings = FakeBookings()

    /** The backend takes the days of the profile from the hours. */
    private val profiles = object : CoachProfileRepository by MockCoachProfileRepository() {
        override val profile = MutableStateFlow(CoachProfile())
        override suspend fun reload() =
            profile.update { it.copy(sessionDays = bookings.hours.windows.map(HoursWindow::day).distinct()) }
    }
    private val viewModel by lazy { SessionHoursViewModel(bookings, profiles) }
    private val state get() = viewModel.state.value
    private val effects = mutableListOf<SessionHoursContract.Effect>()

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
    }

    private fun TestScope.send(vararg intents: SessionHoursContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun window(day: DayOfWeek, from: Int, to: Int) = HoursWindow(day, from * 60, to * 60)

    @Test
    fun firstVisitHasNothingToSaveOrToLose() = runTest {
        open()
        assertFalse(state.hasUnsavedChanges || state.canSave)
        send(SessionHoursContract.Intent.OnBackClicked)
        assertEquals<List<SessionHoursContract.Effect>>(listOf(SessionHoursContract.Effect.NavigateBack), effects)
    }

    @Test
    fun theFirstHoursOfAListedCoachAreCelebratedOnce() = runTest {
        profiles.profile.value =
            CoachProfile(pricePerSession = 500, deliveryMode = DeliveryMode.REMOTE, availabilitySet = true)
        open()
        repeat(2) { day ->
            send(SessionHoursContract.Intent.OnDayAdded(DayOfWeek.entries[day]), SessionHoursContract.Intent.OnSaveClicked)
        }
        assertEquals(1, effects.count { it == SessionHoursContract.Effect.NavigateToReady })
        assertEquals(SessionHoursContract.Effect.NavigateToReady, effects.first())
        assertEquals(SessionHoursContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun newDayStartsWithTheHoursOfTheLastOneAndSaves() = runTest {
        open()
        send(
            SessionHoursContract.Intent.OnDayAdded(DayOfWeek.FRIDAY),
            SessionHoursContract.Intent.OnTimeClicked(SessionHoursContract.Picking(0, isStart = true)),
            // Moves the whole window from 9-12 to 7-10.
            SessionHoursContract.Intent.OnTimePicked(7 * 60),
            SessionHoursContract.Intent.OnMoreHoursClicked(DayOfWeek.FRIDAY),
            SessionHoursContract.Intent.OnDayAdded(DayOfWeek.MONDAY)
        )
        assertNull(state.picking)
        val expected = listOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY).flatMap { listOf(window(it, 7, 10), window(it, 11, 13)) }
        assertEquals(expected, state.hours.windows)
        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), state.days.keys.toList())

        send(SessionHoursContract.Intent.OnSaveClicked)
        assertEquals(expected, bookings.hours.windows)
        assertEquals(60, bookings.hours.sessionMinutes)
        assertEquals(SessionHoursContract.Effect.NavigateBack, effects.last())
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun hoursTheBackendWouldRefuseCannotBeSaved() = runTest {
        bookings.hours = BookingHours("Asia/Kolkata", 60, listOf(window(DayOfWeek.MONDAY, 7, 10)))
        open()
        send(SessionHoursContract.Intent.OnLengthSelected(90), SessionHoursContract.Intent.OnMoreHoursClicked(DayOfWeek.MONDAY))
        assertTrue(state.canSave)

        send(
            SessionHoursContract.Intent.OnTimeClicked(SessionHoursContract.Picking(1, isStart = true)),
            SessionHoursContract.Intent.OnTimePicked(9 * 60)
        )
        assertEquals("Monday: two times overlap", state.problem)
        assertFalse(state.canSave)

        send(
            SessionHoursContract.Intent.OnWindowRemoved(1),
            SessionHoursContract.Intent.OnTimeClicked(SessionHoursContract.Picking(0, isStart = false))
        )
        assertEquals(7 * 60 + 30, state.pickableMinutes.first())
        send(SessionHoursContract.Intent.OnTimePicked(8 * 60))
        assertEquals("Monday: a 90 minute session doesn't fit", state.problem)
        send(SessionHoursContract.Intent.OnBackClicked)
        assertTrue(state.isConfirmingDiscard)
    }

    @Test
    fun aPastedInvitationIsSavedAsItsLink() = runTest {
        open()
        send(SessionHoursContract.Intent.OnMeetingLinkChanged("my room"))
        assertEquals("The meeting link doesn't look right", state.problem)

        send(
            SessionHoursContract.Intent.OnMeetingLinkChanged("Join here: https://meet.google.com/abc-defg-hij\nSee you"),
            SessionHoursContract.Intent.OnSaveClicked
        )
        assertEquals("https://meet.google.com/abc-defg-hij", bookings.hours.meetingLink)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun theAddressIsSavedWithTheHours() = runTest {
        open()
        send(
            SessionHoursContract.Intent.OnAddressChanged("12 MG Road, Bengaluru"),
            SessionHoursContract.Intent.OnSaveClicked
        )
        assertEquals("12 MG Road, Bengaluru", bookings.hours.address)
    }

    @Test
    fun hoursStayInTheirZoneUntilTheCoachChangesIt() = runTest {
        bookings.hours = BookingHours("Pacific/Chatham", 60, listOf(window(DayOfWeek.MONDAY, 7, 10)))
        open()
        assertEquals("Pacific/Chatham", state.hours.timeZone)
        send(SessionHoursContract.Intent.OnUsePhoneTimeZoneClicked)
        assertEquals(state.phoneTimeZone, state.hours.timeZone)
        assertTrue(state.canSave)
    }

    @Test
    fun runningSaveCannotBeChangedOrLeft() = runTest {
        open()
        send(SessionHoursContract.Intent.OnDayAdded(DayOfWeek.MONDAY))
        val pending = Job()
        bookings.savePending = pending
        send(
            SessionHoursContract.Intent.OnSaveClicked,
            SessionHoursContract.Intent.OnLengthSelected(30),
            SessionHoursContract.Intent.OnBackClicked
        )
        assertEquals(60, state.hours.sessionMinutes)
        assertFalse(state.isConfirmingDiscard)
        assertEquals(emptyList(), effects)

        pending.complete()
        runCurrent()
        assertEquals(SessionHoursContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun failedSaveKeepsTheChanges() = runTest {
        open()
        send(SessionHoursContract.Intent.OnDayAdded(DayOfWeek.MONDAY))
        bookings.failure = IllegalStateException("offline")
        send(SessionHoursContract.Intent.OnSaveClicked)
        assertTrue(state.canSave)
        assertNotNull(effects.single() as? SessionHoursContract.Effect.ShowSnackbar)
    }

    @Test
    fun fullDayTakesNoMoreHours() {
        val hours = BookingHours("Asia/Kolkata", 60, listOf(window(DayOfWeek.MONDAY, 18, 23)))
        assertNull(hours.nextWindow(DayOfWeek.MONDAY))
    }

    @Test
    fun daysOffAreKeptInOrderAndSaved() = runTest {
        val (monday, tuesday) = listOf(LocalDate(2027, 1, 4), LocalDate(2027, 1, 5))
        open()
        send(SessionHoursContract.Intent.OnAddDayOffClicked)
        assertTrue(state.isPickingDayOff)
        send(SessionHoursContract.Intent.OnDayOffPicked(tuesday))
        assertFalse(state.isPickingDayOff)
        // Picking one twice changes nothing.
        send(SessionHoursContract.Intent.OnDayOffPicked(monday), SessionHoursContract.Intent.OnDayOffPicked(tuesday))
        assertEquals(listOf(monday, tuesday), state.hours.daysOff)

        send(SessionHoursContract.Intent.OnDayOffRemoved(tuesday), SessionHoursContract.Intent.OnSaveClicked)
        assertEquals(listOf(monday), bookings.hours.daysOff)
        assertTrue("\"daysOff\":[\"2027-01-04\"]" in Json.encodeToString(bookings.hours))
    }
}

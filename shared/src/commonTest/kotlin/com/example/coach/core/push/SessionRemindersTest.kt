package com.example.coach.core.push

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.AccountCache
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.SavedSessions
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.booking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SessionRemindersTest {
    @Test
    fun remindsOfWhatIsAheadUntilSignedOut() = runTest {
        val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
        val store = InMemorySessionStore()
        val session = SessionManager(auth, FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH)), store, backgroundScope)
        val saved = SavedSessions(AccountCache(store, session))
        val seen = mutableListOf<List<String>>()
        backgroundScope.launch { saved.reminders(session).collect { list -> seen += list.map { it.id } } }
        runCurrent()

        val now = Clock.System.now().toEpochMilliseconds()
        val sessions = listOf(
            booking("next", startsAt = now + 2 * HOUR_MS),
            booking("off", startsAt = now + 3 * HOUR_MS).copy(status = BookingStatus.CANCELLED)
        )
        repeat(2) {
            saved.saving(asCoach = true) { sessions }
            runCurrent()
        }
        auth.signOut()
        runCurrent()
        assertEquals(listOf(emptyList(), listOf("session-next-${now + 2 * HOUR_MS}"), emptyList()), seen)
    }

    @Test
    fun loadsTheOtherRolesSessionsWheneverTheAppIsOpened() = runTest {
        val store = InMemorySessionStore()
        val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
        val session = SessionManager(auth, FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH)), store, backgroundScope)
        val saved = SavedSessions(AccountCache(store, session))
        val asked = mutableListOf<Boolean>()
        val bookings = object : BookingRepository by FakeBookings() {
            override fun upcoming(asCoach: Boolean) = flow {
                asked += asCoach
                emit(Result.failure<List<Booking>>(IllegalStateException("offline")))
            }
        }
        val visibility = AppVisibility()
        backgroundScope.launch { saved.keepOtherRoleUpToDate(session, visibility, bookings) }
        runCurrent()

        fun open() {
            visibility.onHidden()
            runCurrent()
            visibility.onShown()
            runCurrent()
        }
        open()
        assertEquals(emptyList(), asked)

        // They used the other role here before.
        saved.saving(asCoach = false) { emptyList() }
        open()
        open()
        assertEquals(listOf(false, false), asked)
    }

    @Test
    fun saysWithWhomAndWhen() {
        val session = booking("b1", startsAt = 17 * HOUR_MS).copy(deliveryMode = DeliveryMode.REMOTE, coacheeName = "")
        val reminder = session.reminder(UserRole.COACH, TimeZone.UTC)
        assertEquals("session-b1-${17 * HOUR_MS}", reminder.id)
        assertEquals("Session with your coachee", reminder.title)
        assertEquals("Starts at 5:00 PM, online", reminder.body)
        assertEquals(17 * HOUR_MS - 45 * 60_000, reminder.atEpochMs)
        assertEquals(mapOf("type" to "session", "bookingId" to "b1", "role" to "COACH"), reminder.data)
    }
}

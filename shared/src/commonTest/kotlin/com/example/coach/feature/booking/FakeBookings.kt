package com.example.coach.feature.booking

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.Earnings
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.OwnTime
import com.example.coach.core.model.OwnTimes
import com.example.coach.core.model.PastSummary
import com.example.coach.core.model.Progress
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.time.dateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal const val HOUR_MS = 3_600_000L

/** 2100-01-01, so that sessions in tests stay in the future. */
internal const val FUTURE_MS = 4_102_444_800_000L

internal fun booking(id: String, startsAt: Long = FUTURE_MS, upcoming: Boolean = true) = Booking(
    id = id,
    threadId = "t1",
    coachId = "c1",
    coachName = "Asha Rao",
    coacheeName = "Ravi",
    startsAtEpochMs = startsAt,
    endsAtEpochMs = startsAt + HOUR_MS,
    deliveryMode = DeliveryMode.REMOTE,
    price = 800,
    status = BookingStatus.CONFIRMED,
    upcoming = upcoming
)

/** A backend in memory. [failure], while set, is what every request ends with. */
internal class FakeBookings(vararg bookings: Booking) : BookingRepository {
    val all = MutableStateFlow(bookings.toList())
    var failure: Exception? = null
    var hours = BookingHours()
    var freeTimes = listOf(FUTURE_MS, FUTURE_MS + HOUR_MS, FUTURE_MS + 48 * HOUR_MS)

    /** Saving the hours takes until this completes. */
    var savePending: Job? = null
    var cancelReason: String? = null

    private fun <T> respond(block: () -> T): T {
        failure?.let { throw it }
        return block()
    }

    override suspend fun getHours() = respond { hours }

    override suspend fun saveHours(hours: BookingHours): BookingHours {
        savePending?.join()
        return respond { hours.also { this.hours = it } }
    }

    /** Closing or opening a time takes until this completes. */
    var closePending: Job? = null
    val closed = mutableSetOf<Long>()

    override suspend fun getOwnTimes() = OwnTimes(freeTimes.map { OwnTime(it, it in closed) })

    override suspend fun setTimeClosed(startsAtEpochMs: Long, closed: Boolean): OwnTimes {
        closePending?.join()
        respond { if (closed) this.closed += startsAtEpochMs else this.closed -= startsAtEpochMs }
        return getOwnTimes()
    }

    override suspend fun getFreeTimes(coachId: String) = FreeTimes(60, freeTimes)

    var suggestedTimes = emptyList<Long>()

    override suspend fun getSuggestedTimes(coachId: String) = FreeTimes(60, suggestedTimes)

    var prepaid = emptyMap<String, Int>()

    override suspend fun getPrepaidSessions() = prepaid

    val nextFree = MutableStateFlow(emptyMap<String, NextFree>())

    override fun nextFreeTimes(): Flow<Result<Map<String, NextFree>>> =
        nextFree.map { times -> failure?.let { Result.failure(it) } ?: Result.success(times) }

    var laterWeeks = emptyList<Long>()
    val requests = mutableListOf<CreateBookingRequestBody>()
    val requestIds get() = requests.map { it.requestId }

    val alerts = mutableSetOf<String>()

    override suspend fun isAlertOn(coachId: String) = respond { coachId in alerts }

    override suspend fun setAlert(coachId: String, isOn: Boolean) {
        respond { if (isOn) alerts += coachId else alerts -= coachId }
    }

    override suspend fun getLaterWeeks(coachId: String, startsAtEpochMs: Long) = laterWeeks

    override suspend fun book(request: CreateBookingRequestBody): Booking {
        requests += request
        return respond {
            val left = prepaid[request.coachId] ?: 0
            val new = (listOf(request.startsAtEpochMs) + request.laterStartsAtEpochMs).mapIndexed { index, time ->
                booking(if (index == 0) "new" else "new$index", time).copy(coachId = request.coachId, prepaid = index < left)
            }
            all.value += new
            new.first()
        }
    }

    override fun upcoming(asCoach: Boolean): Flow<Result<List<Booking>>> =
        all.map { list -> failure?.let { Result.failure(it) } ?: Result.success(list.filter { it.upcoming }) }

    /** What the phone kept from earlier. */
    var saved = emptyList<Booking>()

    override fun savedUpcoming(asCoach: Boolean) = saved

    override suspend fun getPast(asCoach: Boolean, offset: Int) = respond {
        val past = all.value.filter { !it.upcoming }
        PagedResponse(past.drop(offset).take(2), past.size)
    }

    override fun booking(id: String): Flow<Result<Booking>> =
        all.map { list -> failure?.let { Result.failure(it) } ?: Result.success(list.first { it.id == id }) }

    override suspend fun getTimesToMove(id: String) = FreeTimes(60, freeTimes)

    override suspend fun move(id: String, startsAtEpochMs: Long) = respond {
        all.value = all.value.map {
            if (it.id == id) it.copy(startsAtEpochMs = startsAtEpochMs, endsAtEpochMs = startsAtEpochMs + HOUR_MS) else it
        }
        all.value.first { it.id == id }
    }

    override suspend fun cancel(id: String, reason: String) = respond {
        cancelReason = reason
        all.value = all.value.map {
            if (it.id == id) it.copy(status = BookingStatus.CANCELLED, upcoming = false) else it
        }
        all.value.first { it.id == id }
    }

    override val edits = MutableSharedFlow<Booking>()

    /** Noting a payment takes until this completes. */
    var paidPending: Job? = null

    val daysOff = mutableListOf<LocalDate>()

    override suspend fun takeDayOff(day: LocalDate, reason: String): Int = respond {
        daysOff += day
        cancelReason = reason
        val zone = TimeZone.of(hours.timeZone ?: "UTC")
        val (off, kept) = all.value.partition { it.upcoming && it.startsAtEpochMs.dateIn(zone) == day }
        all.value = kept + off.map { it.copy(status = BookingStatus.CANCELLED, upcoming = false) }
        off.size
    }

    var noteFailure: Exception? = null

    override suspend fun setNote(id: String, note: String): Booking {
        noteFailure?.let { throw it }
        return respond { edit(id) { it.copy(note = note) } }
    }

    override suspend fun setPaid(id: String, paid: Boolean): Booking {
        paidPending?.join()
        return respond { edit(id) { it.copy(paid = paid) } }.also { edits.emit(it) }
    }

    override val loaded = MutableSharedFlow<Booking>()

    var earlierSummaries = emptyList<PastSummary>()

    override suspend fun getEarlierSummaries(id: String, offset: Int) =
        respond { PagedResponse(earlierSummaries.drop(offset).take(2), earlierSummaries.size) }

    override suspend fun setSummary(id: String, summary: String): Booking =
        respond { edit(id) { it.copy(summary = summary) } }.also { edits.emit(it) }

    private fun edit(id: String, change: (Booking) -> Booking): Booking {
        all.value = all.value.map { if (it.id == id) change(it) else it }
        return all.value.first { it.id == id }
    }

    override suspend fun getUnpaid(offset: Int) = respond {
        val unpaid = all.value.filter { it.isUnpaid }
        PagedResponse(unpaid.drop(offset).take(2), unpaid.size)
    }

    override suspend fun getEarnings() = respond {
        val unpaid = all.value.filter { it.isUnpaid }
        Earnings(unpaidSessions = unpaid.size, unpaidAmount = unpaid.sumOf { it.price.toLong() })
    }

    val progress = MutableStateFlow(Progress())

    override fun progress(asCoach: Boolean): Flow<Result<Progress>> =
        progress.map { value -> failure?.let { Result.failure(it) } ?: Result.success(value) }

    override fun refresh() {
        // A changed list makes the flows give their value again.
        all.value = all.value.map { it.copy(note = it.note + " ") }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.signedInAs(role: UserRole): SessionManager = SessionManager(
    FakeAuthClient(AuthState.SignedIn("user-1", null)),
    FakeUserRepository(listOf(role), setOf(role)),
    InMemorySessionStore(),
    backgroundScope
).also { runCurrent() }

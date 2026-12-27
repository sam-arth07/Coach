package com.example.coach.core.data

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.Earnings
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.OwnTime
import com.example.coach.core.model.OwnTimes
import com.example.coach.core.model.PartOfWeek
import com.example.coach.core.model.PastSummary
import com.example.coach.core.model.Progress
import com.example.coach.core.network.ApiException
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.time.dateIn
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

private const val HOUR_MS = 3_600_000L
private const val SESSION_MINUTES = 60

/**
 * In-memory sessions. As in [MockQueriesRepository], the signed-in learner is
 * [MockQueriesRepository.SELF_COACHEE_NAME] and everyone else is a learner of
 * the signed-in coach.
 */
class MockBookingRepository(
    private val coachRepository: CoachRepository,
    private val queriesRepository: QueriesRepository
) : BookingRepository {

    private val nextFullHour = (Clock.System.now().toEpochMilliseconds() / HOUR_MS + 1) * HOUR_MS
    private val freeTimes = (1..10).flatMap { day -> listOf(0, 1, 4).map { nextFullHour + (day * 24 + it) * HOUR_MS } }

    private var hours = BookingHours()
    private val bookings = MutableStateFlow(
        listOf(
            Booking(
                id = "b1",
                threadId = "t3",
                coachId = "self",
                coachName = "Coach",
                coacheeName = "Suchitra Prusti",
                startsAtEpochMs = freeTimes.first(),
                endsAtEpochMs = freeTimes.first() + HOUR_MS,
                deliveryMode = DeliveryMode.REMOTE,
                price = 800,
                note = "Complete beginner",
                status = BookingStatus.CONFIRMED,
                upcoming = true
            )
        )
    )

    private fun Booking.isOf(asCoach: Boolean) = (coacheeName != MockQueriesRepository.SELF_COACHEE_NAME) == asCoach

    override fun refresh() = Unit

    override suspend fun getHours(): BookingHours {
        delay(300)
        return hours
    }

    override suspend fun saveHours(hours: BookingHours): BookingHours {
        delay(300)
        this.hours = hours
        return hours
    }

    private var closedTimes = emptySet<Long>()

    override suspend fun getOwnTimes(): OwnTimes =
        OwnTimes(getFreeTimes("self").startsAtEpochMs.map { OwnTime(it, closed = it in closedTimes) })

    override suspend fun setTimeClosed(startsAtEpochMs: Long, closed: Boolean): OwnTimes {
        closedTimes = if (closed) closedTimes + startsAtEpochMs else closedTimes - startsAtEpochMs
        return getOwnTimes()
    }

    override suspend fun getFreeTimes(coachId: String): FreeTimes {
        delay(300)
        val taken = bookings.value.filter { it.coachId == coachId && it.upcoming }.map { it.startsAtEpochMs }
        return FreeTimes(SESSION_MINUTES, freeTimes - taken.toSet())
    }

    override suspend fun getSuggestedTimes(coachId: String): FreeTimes = FreeTimes()

    override suspend fun getPrepaidSessions(): Map<String, Int> = emptyMap()

    override fun nextFreeTimes(): Flow<Result<Map<String, NextFree>>> = bookings.map {
        Result.success(
            coachRepository.getAllCoaches().mapNotNull { coach ->
                val times = getFreeTimes(coach.id).startsAtEpochMs
                val parts = times.mapNotNullTo(mutableSetOf()) { PartOfWeek.of(it, TimeZone.currentSystemDefault()) }
                times.firstOrNull()?.let { coach.id to NextFree(it, parts) }
            }.toMap()
        )
    }

    private val alerts = mutableSetOf<String>()

    override suspend fun isAlertOn(coachId: String): Boolean = coachId in alerts

    override suspend fun setAlert(coachId: String, isOn: Boolean) {
        delay(300)
        if (isOn) alerts += coachId else alerts -= coachId
    }

    override suspend fun getLaterWeeks(coachId: String, startsAtEpochMs: Long): List<Long> =
        (1..4).map { startsAtEpochMs + it * 7 * 24 * HOUR_MS }

    override suspend fun book(request: CreateBookingRequestBody): Booking {
        if (request.startsAtEpochMs !in getFreeTimes(request.coachId).startsAtEpochMs) {
            throw ApiException("this time is no longer free", code = "SLOT_TAKEN", httpStatus = 409)
        }
        val coach = coachRepository.getCoachById(request.coachId) ?: throw ApiException("coach not found", httpStatus = 404)
        val thread = queriesRepository.createThread(
            coachId = request.coachId,
            coachName = coach.name,
            coacheeName = MockQueriesRepository.SELF_COACHEE_NAME,
            firstMessage = "Session booked"
        )
        val booking = Booking(
            id = "b${bookings.value.size + 1}",
            threadId = thread.id,
            coachId = request.coachId,
            coachName = coach.name,
            coachPhotoUrl = coach.photoUrl,
            coacheeName = MockQueriesRepository.SELF_COACHEE_NAME,
            startsAtEpochMs = request.startsAtEpochMs,
            endsAtEpochMs = request.startsAtEpochMs + SESSION_MINUTES * 60_000L,
            deliveryMode = request.deliveryMode,
            location = if (request.deliveryMode == DeliveryMode.IN_PERSON) coach.location else "",
            price = coach.pricePerSession,
            note = request.note,
            status = BookingStatus.CONFIRMED,
            upcoming = true
        )
        val later = request.laterStartsAtEpochMs.map {
            booking.copy(id = "${booking.id}-$it", startsAtEpochMs = it, endsAtEpochMs = it + SESSION_MINUTES * 60_000L)
        }
        bookings.update { it + booking + later }
        return booking
    }

    override fun upcoming(asCoach: Boolean): Flow<Result<List<Booking>>> = bookings.map { all ->
        Result.success(all.filter { it.isOf(asCoach) && it.upcoming }.sortedBy { it.startsAtEpochMs })
    }

    override suspend fun getPast(asCoach: Boolean, offset: Int): PagedResponse<Booking> {
        delay(300)
        val past = bookings.value.filter { it.isOf(asCoach) && !it.upcoming }.sortedByDescending { it.startsAtEpochMs }
        return PagedResponse(past.drop(offset), past.size)
    }

    override fun booking(id: String): Flow<Result<Booking>> = bookings.map { all -> Result.success(all.first { it.id == id }) }

    override suspend fun getTimesToMove(id: String): FreeTimes =
        getFreeTimes(bookings.value.first { it.id == id }.coachId)

    override suspend fun move(id: String, startsAtEpochMs: Long): Booking {
        delay(300)
        bookings.update { all ->
            all.map {
                if (it.id == id) {
                    it.copy(startsAtEpochMs = startsAtEpochMs, endsAtEpochMs = startsAtEpochMs + HOUR_MS)
                } else {
                    it
                }
            }
        }
        return bookings.value.first { it.id == id }
    }

    override suspend fun takeDayOff(day: LocalDate, reason: String): Int {
        delay(300)
        val timeZone = TimeZone.currentSystemDefault()
        val off = bookings.value.filter { it.upcoming && it.startsAtEpochMs.dateIn(timeZone) == day }
        off.forEach { cancel(it.id, reason) }
        return off.size
    }

    override suspend fun cancel(id: String, reason: String): Booking {
        delay(300)
        bookings.update { all ->
            all.map { if (it.id == id) it.copy(status = BookingStatus.CANCELLED, upcoming = false) else it }
        }
        return bookings.value.first { it.id == id }
    }

    private val _edits = MutableSharedFlow<Booking>()
    override val edits = _edits.asSharedFlow()

    override suspend fun setNote(id: String, note: String): Booking = edit(id) { it.copy(note = note) }

    override suspend fun setPaid(id: String, paid: Boolean): Booking = edit(id) { it.copy(paid = paid) }

    override suspend fun setSummary(id: String, summary: String): Booking = edit(id) { it.copy(summary = summary) }

    private suspend fun edit(id: String, change: (Booking) -> Booking): Booking {
        delay(300)
        bookings.update { all -> all.map { if (it.id == id) change(it) else it } }
        return bookings.value.first { it.id == id }.also { _edits.emit(it) }
    }

    // The lists are of the same sessions, so nothing in them is older.
    override val loaded = MutableSharedFlow<Booking>()

    override suspend fun getEarlierSummaries(id: String, offset: Int): PagedResponse<PastSummary> {
        val session = bookings.value.first { it.id == id }
        val earlier = bookings.value
            .filter { it.threadId == session.threadId && it.startsAtEpochMs < session.startsAtEpochMs && it.summary.isNotEmpty() }
            .sortedByDescending { it.startsAtEpochMs }
            .map { PastSummary(it.id, it.startsAtEpochMs, it.summary) }
        return PagedResponse(earlier.drop(offset), earlier.size)
    }

    private fun unpaid() = bookings.value.filter { it.isOf(asCoach = true) && it.isUnpaid }

    override suspend fun getUnpaid(offset: Int): PagedResponse<Booking> {
        val unpaid = unpaid().sortedByDescending { it.startsAtEpochMs }
        return PagedResponse(unpaid.drop(offset), unpaid.size)
    }

    override suspend fun getEarnings(): Earnings {
        val done = bookings.value.filter { it.isOf(asCoach = true) && !it.upcoming && it.status == BookingStatus.CONFIRMED }
        return Earnings(unpaid().size, unpaid().sumOf { it.price.toLong() }, done.size, done.sumOf { it.price.toLong() })
    }

    override fun progress(asCoach: Boolean): Flow<Result<Progress>> = bookings.map { all ->
        val done = all.filter { it.isOf(asCoach) && !it.upcoming && it.status == BookingStatus.CONFIRMED }
        Result.success(Progress(done.size, done.sumOf { it.minutes }, done.distinctBy { it.threadId }.size))
    }
}

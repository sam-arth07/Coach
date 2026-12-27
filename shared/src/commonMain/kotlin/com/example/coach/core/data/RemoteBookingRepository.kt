package com.example.coach.core.data

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.Earnings
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.OwnTimes
import com.example.coach.core.model.PastSummary
import com.example.coach.core.model.PrepaidWith
import com.example.coach.core.model.Progress
import com.example.coach.core.network.CancelBookingRequestBody
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.network.DayOffRequestBody
import com.example.coach.core.network.DayOffResponse
import com.example.coach.core.network.FreeTimeAlertBody
import com.example.coach.core.network.MoveBookingRequestBody
import com.example.coach.core.network.NextFreeResponse
import com.example.coach.core.network.NoteRequestBody
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.PaidRequestBody
import com.example.coach.core.network.SummaryRequestBody
import com.example.coach.core.network.TimeClosedRequestBody
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.session.AppVisibility
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

private const val BOOKINGS_POLL_MS = 30_000L

/** These are only a hint in the lists, and a coach's page and the booking form ask again. */
private const val NEXT_FREE_POLL_MS = 5 * 60_000L

/** It only changes when a session ends. */
private const val PROGRESS_POLL_MS = 5 * 60_000L

/**
 * 🔒 everything but the free times. Nothing is kept here between collectors, so
 * nothing carries over from one account to the next, and [SavedSessions] knows whose they are. The backend has no push,
 * so the flows poll, but only while the app is on screen ([AppVisibility]).
 */
class RemoteBookingRepository(
    private val client: HttpClient,
    private val visibility: AppVisibility,
    private val savedSessions: SavedSessions
) : BookingRepository {

    /** Goes up when a booking changed here, so the flows fetch it now and not at the next poll. */
    private val changes = MutableStateFlow(0)

    override fun refresh() = changes.update { it + 1 }

    override suspend fun getHours(): BookingHours = client.get("/me/booking-hours").bodyOrThrow()

    override suspend fun saveHours(hours: BookingHours): BookingHours =
        // The sessions have the meeting link and the address too.
        client.put("/me/booking-hours") { setBody(hours) }.bodyOrThrow<BookingHours>().also { refresh() }

    override suspend fun getOwnTimes(): OwnTimes = client.get("/me/session-times").bodyOrThrow()

    override suspend fun setTimeClosed(startsAtEpochMs: Long, closed: Boolean): OwnTimes =
        client.put("/me/session-times/$startsAtEpochMs") { setBody(TimeClosedRequestBody(closed)) }.bodyOrThrow()

    override suspend fun getFreeTimes(coachId: String): FreeTimes = client.get("/coaches/$coachId/slots").bodyOrThrow()

    override suspend fun getSuggestedTimes(coachId: String): FreeTimes =
        client.get("/coaches/$coachId/suggested-slots").bodyOrThrow()

    override suspend fun getPrepaidSessions(): Map<String, Int> =
        client.get("/me/prepaid-sessions").bodyOrThrow<List<PrepaidWith>>().associate { it.coachId to it.sessions }

    override fun nextFreeTimes(): Flow<Result<Map<String, NextFree>>> = polled(NEXT_FREE_POLL_MS) {
        client.get("/coaches/next-free") { parameter("timeZone", TimeZone.currentSystemDefault().id) }
            .bodyOrThrow<List<NextFreeResponse>>().associate { it.coachId to it.toNextFree() }
    }

    override suspend fun isAlertOn(coachId: String): Boolean =
        client.get("/coaches/$coachId/free-time-alert").bodyOrThrow<FreeTimeAlertBody>().on

    override suspend fun setAlert(coachId: String, isOn: Boolean) {
        client.put("/coaches/$coachId/free-time-alert") { setBody(FreeTimeAlertBody(isOn)) }.bodyOrThrow<FreeTimeAlertBody>()
    }

    override suspend fun getLaterWeeks(coachId: String, startsAtEpochMs: Long): List<Long> =
        client.get("/coaches/$coachId/later-slots") { parameter("startsAtEpochMs", startsAtEpochMs) }
            .bodyOrThrow<FreeTimes>().startsAtEpochMs

    override suspend fun book(request: CreateBookingRequestBody): Booking =
        client.post("/bookings") { setBody(request) }.bodyOrThrow<Booking>().also { refresh() }

    override fun upcoming(asCoach: Boolean): Flow<Result<List<Booking>>> =
        polled { savedSessions.saving(asCoach) { fetchPage(asCoach, "upcoming", offset = 0, limit = 100).items } }

    override fun savedUpcoming(asCoach: Boolean): List<Booking> = savedSessions.load(asCoach)

    override suspend fun getPast(asCoach: Boolean, offset: Int): PagedResponse<Booking> =
        fetchPage(asCoach, "past", offset, limit = 20)

    private suspend fun fetchPage(asCoach: Boolean, whenIsIt: String, offset: Int, limit: Int): PagedResponse<Booking> =
        client.get("/me/bookings") {
            parameter("as", if (asCoach) "coach" else "coachee")
            parameter("when", whenIsIt)
            parameter("limit", limit)
            parameter("offset", offset)
        }.bodyOrThrow()

    private val _loaded = MutableSharedFlow<Booking>()
    override val loaded = _loaded.asSharedFlow()

    override fun booking(id: String): Flow<Result<Booking>> = polled {
        client.get("/bookings/$id").bodyOrThrow<Booking>().also { _loaded.emit(it) }
    }

    override suspend fun getEarlierSummaries(id: String, offset: Int): PagedResponse<PastSummary> =
        client.get("/bookings/$id/earlier-summaries") { parameter("offset", offset) }.bodyOrThrow()

    override suspend fun getTimesToMove(id: String): FreeTimes = client.get("/bookings/$id/slots").bodyOrThrow()

    override suspend fun move(id: String, startsAtEpochMs: Long): Booking =
        client.post("/bookings/$id/move") { setBody(MoveBookingRequestBody(startsAtEpochMs)) }
            .bodyOrThrow<Booking>().also { refresh() }

    override suspend fun cancel(id: String, reason: String): Booking =
        client.post("/bookings/$id/cancel") { setBody(CancelBookingRequestBody(reason)) }
            .bodyOrThrow<Booking>().also { refresh() }

    private val _edits = MutableSharedFlow<Booking>()
    override val edits = _edits.asSharedFlow()

    override suspend fun takeDayOff(day: LocalDate, reason: String): Int =
        client.put("/me/days-off/$day") { setBody(DayOffRequestBody(reason)) }
            .bodyOrThrow<DayOffResponse>().cancelledSessions.also { refresh() }

    override suspend fun setNote(id: String, note: String): Booking =
        client.put("/bookings/$id/note") { setBody(NoteRequestBody(note)) }
            .bodyOrThrow<Booking>().also { refresh() }

    override suspend fun setPaid(id: String, paid: Boolean): Booking =
        client.put("/bookings/$id/paid") { setBody(PaidRequestBody(paid)) }
            .bodyOrThrow<Booking>().also { _edits.emit(it) }

    override suspend fun setSummary(id: String, summary: String): Booking =
        client.put("/bookings/$id/summary") { setBody(SummaryRequestBody(summary)) }
            .bodyOrThrow<Booking>().also { _edits.emit(it) }

    override suspend fun getUnpaid(offset: Int): PagedResponse<Booking> =
        fetchPage(asCoach = true, "unpaid", offset, limit = 20)

    override suspend fun getEarnings(): Earnings = client.get("/me/earnings").bodyOrThrow()

    override fun progress(asCoach: Boolean): Flow<Result<Progress>> = polled(PROGRESS_POLL_MS) {
        client.get("/me/progress") {
            parameter("as", if (asCoach) "coach" else "coachee")
            parameter("timeZone", TimeZone.currentSystemDefault().id)
        }.bodyOrThrow()
    }

    private fun <T> polled(everyMs: Long = BOOKINGS_POLL_MS, fetch: suspend () -> T): Flow<Result<T>> =
        visibility.polled(changes, everyMs, fetch)
}

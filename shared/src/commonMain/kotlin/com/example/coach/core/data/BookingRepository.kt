package com.example.coach.core.data

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.Earnings
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.OwnTimes
import com.example.coach.core.model.PastSummary
import com.example.coach.core.model.Progress
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.network.PagedResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.datetime.LocalDate

/**
 * Sessions between coaches and learners. A learner books a free time and has it
 * right away. Either side can cancel before it starts, and the learner can move it.
 *
 * The flows stay up to date while they are collected. They give a failure only
 * until something has loaded, and go on trying.
 */
interface BookingRepository {
    /** The signed-in coach's own hours. */
    suspend fun getHours(): BookingHours

    /** Replaces them. Sessions that are booked already stay. */
    suspend fun saveHours(hours: BookingHours): BookingHours

    /** What learners can book of the signed-in coach, and what the coach closed. */
    suspend fun getOwnTimes(): OwnTimes

    /** Closes one of [getOwnTimes] or opens it again. Repeating it does nothing. */
    suspend fun setTimeClosed(startsAtEpochMs: Long, closed: Boolean): OwnTimes

    /** The times in the next two weeks at which [coachId] can be booked. */
    suspend fun getFreeTimes(coachId: String): FreeTimes

    /**
     * The times [coachId] suggested to the signed-in learner that can still be booked. Nobody else can
     * book the ones outside the coach's hours, which [getFreeTimes] doesn't have.
     */
    suspend fun getSuggestedTimes(coachId: String): FreeTimes

    /** What the signed-in learner has paid for in advance, by the coach's id. */
    suspend fun getPrepaidSessions(): Map<String, Int>

    /** When each coach can be booked, by their id. Coaches without a free time are left out. */
    fun nextFreeTimes(): Flow<Result<Map<String, NextFree>>>

    /** Whether the learner will get a notification once [coachId] has a free time. They get one, then it is off again. */
    suspend fun isAlertOn(coachId: String): Boolean

    suspend fun setAlert(coachId: String, isOn: Boolean)

    /** The weeks after [startsAtEpochMs] in which the coach is free at the same time, to book along with it. */
    suspend fun getLaterWeeks(coachId: String, startsAtEpochMs: Long): List<Long>

    /** Gives the first session. Repeating a request id does not book again; see [RequestIds]. */
    suspend fun book(request: CreateBookingRequestBody): Booking

    /** Sessions that are still to come, soonest first. */
    fun upcoming(asCoach: Boolean): Flow<Result<List<Booking>>>

    /** What [upcoming] gave last on this phone, to show until it answers. Some may have changed or been cancelled. */
    fun savedUpcoming(asCoach: Boolean): List<Booking> = emptyList()

    /** Sessions that are over or cancelled, latest first. */
    suspend fun getPast(asCoach: Boolean, offset: Int): PagedResponse<Booking>

    fun booking(id: String): Flow<Result<Booking>>

    /** The other times a booked session can have. It keeps its length, even if the coach's sessions have another by now. */
    suspend fun getTimesToMove(id: String): FreeTimes

    /** Gives a session another free time. The coach gets a message, and repeating it does nothing. */
    suspend fun move(id: String, startsAtEpochMs: Long): Booking

    /** The other side gets the [reason], which may be empty, in the chat. */
    suspend fun cancel(id: String, reason: String): Booking

    /**
     * Makes [day] one of the coach's days off and cancels its sessions that haven't started, all with the same
     * [reason], which may be empty. The day is in the zone of the hours. Gives how many were cancelled.
     */
    suspend fun takeDayOff(day: LocalDate, reason: String): Int

    /** The learner changes what they want the coach to know, until the session starts. An empty text removes it. */
    suspend fun setNote(id: String, note: String): Booking

    /** The coach notes whether they got the money for a session. */
    suspend fun setPaid(id: String, paid: Boolean): Booking

    /** The coach writes for the learner what a session was about. An empty text removes it. */
    suspend fun setSummary(id: String, summary: String): Booking

    /** Each session as it is after [setPaid] or [setSummary], for lists that show it too. */
    val edits: SharedFlow<Booking>

    /** Each session that [booking] loads, for lists that have an older version of it. */
    val loaded: SharedFlow<Booking>

    /** The summaries of the pair's sessions before this one, latest first. */
    suspend fun getEarlierSummaries(id: String, offset: Int): PagedResponse<PastSummary>

    /** The signed-in coach's sessions that took place without being noted as paid, latest first. */
    suspend fun getUnpaid(offset: Int): PagedResponse<Booking>

    suspend fun getEarnings(): Earnings

    /** What the signed-in person achieved so far on one side of their sessions. */
    fun progress(asCoach: Boolean): Flow<Result<Progress>>

    /** Makes the flows fetch now instead of at their next turn. */
    fun refresh()
}

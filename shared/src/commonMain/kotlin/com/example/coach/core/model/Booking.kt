package com.example.coach.core.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

const val MINUTES_PER_DAY = 24 * 60

/** The session lengths the backend accepts. */
val sessionLengths = listOf(30, 45, 60, 90)

@Serializable
enum class BookingStatus {
    CONFIRMED,
    CANCELLED
}

/** One session, as both the coach and the learner see it. */
@Serializable
data class Booking(
    val id: String,
    /** The pair's conversation, where every change is announced too. */
    val threadId: String,
    val coachId: String,
    val coachName: String,
    val coachPhotoUrl: String? = null,
    val coacheeName: String,
    val coacheePhotoUrl: String? = null,
    val startsAtEpochMs: Long,
    val endsAtEpochMs: Long,
    val deliveryMode: DeliveryMode,
    /** Where the coach teaches, empty for an online session. */
    val location: String = "",
    /** What was agreed. It is paid to the coach directly, not in the app. */
    val price: Int,
    val note: String = "",
    val status: BookingStatus,
    val cancelledByCoach: Boolean? = null,
    /** False once it is over or was cancelled. */
    val upcoming: Boolean,
    /** The other person deleted their account. */
    val accountDeleted: Boolean = false,
    /** Where to join an online session that isn't over. Empty until the coach gives one. */
    val meetingLink: String = "",
    /** Where to go for a session in person that isn't over. Empty until the coach gives it. */
    val address: String = "",
    /** The coach noted that they got the money. Nothing in the app checks it. */
    val paid: Boolean = false,
    /** It used up one of the sessions the learner had paid for in advance, so it is [paid] too. */
    val prepaid: Boolean = false,
    /** What the coach wrote for the learner after the session. */
    val summary: String = ""
) {
    val minutes: Int get() = ((endsAtEpochMs - startsAtEpochMs) / 60_000).toInt()

    /** The person on the other side. */
    fun otherName(isCoachView: Boolean): String = if (isCoachView) coacheeName else coachName

    /** It took place, and the coach still waits for the money. */
    val isUnpaid: Boolean get() = status == BookingStatus.CONFIRMED && !upcoming && !paid

    /** The backend refuses to cancel a session that has started. */
    fun canCancel(nowEpochMs: Long): Boolean = status == BookingStatus.CONFIRMED && startsAtEpochMs > nowEpochMs
}

/** What the coach wrote after one of a pair's sessions. */
@Serializable
data class PastSummary(val bookingId: String, val startsAtEpochMs: Long, val summary: String)

/** What a coach's sessions that took place come to, whoever paid already. The month is the current one. */
@Serializable
data class Earnings(
    val unpaidSessions: Int = 0,
    val unpaidAmount: Long = 0,
    val monthSessions: Int = 0,
    val monthAmount: Long = 0
)

/** How many sessions a learner has paid a coach for and not booked yet. */
@Serializable
data class PrepaidWith(val coachId: String, val coachName: String, val sessions: Int)

/** What someone's sessions that took place come to, as a coach or as a learner. Weeks begin on Monday. */
@Serializable
data class Progress(
    val sessions: Int = 0,
    val minutes: Int = 0,
    /** The learners of a coach, or the coaches of a learner. */
    val people: Int = 0,
    /** Goes on until a whole week without a session is over. */
    val weeksInARow: Int = 0,
    val hadSessionThisWeek: Boolean = false
)

/** The times a coach can be booked at, soonest first. */
@Serializable
data class FreeTimes(
    /** Null when the coach has not set any hours. */
    val sessionMinutes: Int? = null,
    val startsAtEpochMs: List<Long> = emptyList()
)

/** The signed-in coach's own times of the next weeks, soonest first. Booked ones aren't among them. */
@Serializable
data class OwnTimes(val times: List<OwnTime> = emptyList())

/** @param closed The coach doesn't want to be booked at that time. */
@Serializable
data class OwnTime(val startsAtEpochMs: Long, val closed: Boolean)

/** One stretch of a weekday in which a coach can be booked, in minutes since midnight. */
@Serializable
data class HoursWindow(
    val day: @Serializable(with = DayOfWeekSerializer::class) DayOfWeek,
    val startMinute: Int,
    /** Up to [MINUTES_PER_DAY], the midnight that ends the day. */
    val endMinute: Int
)

/** When a coach can be booked, every week. Without [windows] they can't be. */
@Serializable
data class BookingHours(
    /** The zone the windows are in, like "Asia/Kolkata". Null until the coach first saves. */
    val timeZone: String? = null,
    val sessionMinutes: Int? = null,
    val windows: List<HoursWindow> = emptyList(),
    /** Dates without sessions, whatever [windows] says, in order. */
    val daysOff: List<LocalDate> = emptyList(),
    /** Where all online sessions take place, as typed until it is saved. Only people with a session see it. */
    val meetingLink: String? = null,
    /** Where all sessions in person take place. Often a home, so only people with such a session see it. */
    val address: String? = null
) {
    private fun hasUsableLink(): Boolean = meetingLinkIn(meetingLink.orEmpty()).let { it.isEmpty() || isMeetingLink(it) }

    /** Why the backend would refuse these hours, or null if it wouldn't. */
    fun problem(): String? {
        val tooShort = windows.firstOrNull { it.endMinute - it.startMinute < (sessionMinutes ?: 0) }
        val overlapping = windows.groupBy { it.day }.entries.firstOrNull { (_, sameDay) ->
            sameDay.sortedBy { it.startMinute }.zipWithNext().any { (a, b) -> b.startMinute < a.endMinute }
        }
        return when {
            tooShort != null -> "${tooShort.day.fullName()}: a $sessionMinutes minute session doesn't fit"
            overlapping != null -> "${overlapping.key.fullName()}: two times overlap"
            !hasUsableLink() -> "The meeting link doesn't look right"
            else -> null
        }
    }
}

fun DayOfWeek.fullName(): String = name.lowercase().replaceFirstChar { it.uppercase() }

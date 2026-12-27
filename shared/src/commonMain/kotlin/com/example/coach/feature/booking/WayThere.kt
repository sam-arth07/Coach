package com.example.coach.feature.booking

import com.example.coach.core.link.mapLink
import com.example.coach.core.model.Booking
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.isMeetingLink

private const val MINUTE_MS = 60_000L

/** Long enough to be there early. */
private const val NEAR_ONLINE_MS = 30 * MINUTE_MS

/** Long enough for the way across a city. */
private const val NEAR_IN_PERSON_MS = 180 * MINUTE_MS

/**
 * What takes someone to a session with one tap.
 *
 * @param name What [link] opens, for when it can't be opened.
 */
internal data class WayThere(val action: String, val name: String, val link: String)

/**
 * Null when there is nothing to go to, or no link or address yet. The coach knows the way to their own place.
 * The time counts besides [Booking.upcoming], which may be from a while ago: the coach's link is the same for
 * everyone, so after the session it can lead into someone else's.
 */
internal fun Booking.wayThere(isCoachView: Boolean, nowEpochMs: Long): WayThere? = when {
    nowEpochMs >= endsAtEpochMs || !upcoming || accountDeleted -> null
    deliveryMode == DeliveryMode.REMOTE ->
        meetingLink.takeIf(::isMeetingLink)?.let { WayThere("Join online", "the meeting link", it) }
    isCoachView || address.isBlank() -> null
    else -> WayThere("Get directions", "the map", mapLink(address))
}

/** It is time to go, or it has begun. */
internal fun Booking.isNear(nowEpochMs: Long): Boolean =
    startsAtEpochMs - nowEpochMs <= if (deliveryMode == DeliveryMode.REMOTE) NEAR_ONLINE_MS else NEAR_IN_PERSON_MS

/** It is online, and there is no way to join it yet. */
internal val Booking.lacksLink: Boolean
    get() = upcoming && !accountDeleted && deliveryMode == DeliveryMode.REMOTE && !isMeetingLink(meetingLink)

/** It is at the coach's place, and the learner can't know where that is. */
internal val Booking.lacksAddress: Boolean
    get() = upcoming && !accountDeleted && deliveryMode == DeliveryMode.IN_PERSON && address.isBlank()

/** The first session the learner couldn't get to, for the coach to do something about it. */
internal fun List<Booking>.firstWithoutPlace(): Booking? = firstOrNull { it.lacksLink || it.lacksAddress }

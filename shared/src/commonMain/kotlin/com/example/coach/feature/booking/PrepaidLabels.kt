package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.inRupees

/** What the sessions that are about to be booked cost, next to the coach's name. */
internal fun BookSessionContract.State.costLabel(price: Int): String {
    val each = price.toLong().inRupees()
    val unpaid = sessionCount - prepaidCount
    return when {
        unpaid == 0 -> "Prepaid"
        sessionCount == 1 -> each
        prepaidCount == 0 -> "$each each, ${(unpaid * price.toLong()).inRupees()} in all"
        else -> "$prepaidCount prepaid, ${(unpaid * price.toLong()).inRupees()} for the rest"
    }
}

/** Who pays whom, below the form. */
internal fun BookSessionContract.State.paymentHint(coachFirstName: String): String = when {
    prepaidCount < sessionCount -> "You pay $coachFirstName directly. Nothing is charged in the app."
    prepaid == sessionCount -> "You paid $coachFirstName in advance. You'll have no prepaid sessions left after this."
    else -> "You paid $coachFirstName in advance. You'll have ${prepaid - sessionCount} left after this."
}

/** The same once they are booked. This is the first of [sessionCount], [prepaidCount] of them are paid for, null if unknown. */
internal fun Booking.paymentLabel(sessionCount: Int, prepaidCount: Int?): String {
    val price = price.toLong().inRupees()
    return when {
        !prepaid -> "You pay $coachFirstName $price ${if (sessionCount > 1) "per session, " else ""}directly."
        sessionCount == 1 -> "You paid for it in advance."
        prepaidCount == null -> "The first one is prepaid. Open the others to see if they are too."
        prepaidCount >= sessionCount -> "You paid for them in advance."
        else -> "The first ${if (prepaidCount > 1) "$prepaidCount are" else "one is"} prepaid. " +
            "You pay $coachFirstName $price per session for the rest, directly."
    }
}

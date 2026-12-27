package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.inRupees
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import kotlinx.datetime.TimeZone

/** A message the coach can change before sending it. */
internal fun Booking.paymentReminder(timeZone: TimeZone): String {
    val greeting = coacheeName.trim().substringBefore(' ').let { if (it.isEmpty()) "Hi!" else "Hi $it!" }
    return "$greeting I haven't got the ${price.toLong().inRupees()} for our session on " +
        "${startsAtEpochMs.dateIn(timeZone).dateLabel()} yet. Could you send it when you have a moment?"
}

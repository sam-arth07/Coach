package com.example.coach.feature.booking

import com.example.coach.core.model.Booking

/** For use inside a sentence. A coach may not have given their name yet. */
internal val Booking.coachFirstName: String
    get() = coachName.trim().substringBefore(' ').ifEmpty { "your coach" }

/** For a name or its stand-in at the start of a sentence. */
internal fun String.capitalized(): String = replaceFirstChar(Char::uppercase)

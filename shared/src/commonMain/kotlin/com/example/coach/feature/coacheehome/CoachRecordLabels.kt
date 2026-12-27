package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach

/** "12 sessions with 5 people", or null before the first one. */
internal fun Coach.recordLabel(): String? = sessionsLabel()?.let { sessions ->
    if (peopleCoached == 1) "$sessions with 1 person" else "$sessions with $peopleCoached people"
}

/** "12 sessions", or null before the first one. */
internal fun Coach.sessionsLabel(): String? = when {
    sessionsDone <= 0 -> null
    sessionsDone == 1 -> "1 session"
    else -> "$sessionsDone sessions"
}

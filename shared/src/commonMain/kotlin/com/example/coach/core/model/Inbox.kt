package com.example.coach.core.model

import kotlinx.serialization.Serializable

/** An inbox as far as it is known, so that "couldn't load" never looks like "no conversations". */
sealed interface Inbox {
    data object Loading : Inbox

    /** Never loaded so far. Once it has, a lost connection only delays updates. */
    data class Failed(val message: String) : Inbox

    /**
     * @param isSaved These are the few this phone kept from earlier, so any other may be missing.
     * @param isOutOfDate And the newest couldn't be loaded.
     */
    data class Loaded(
        val threads: List<QueryThread>,
        val isSaved: Boolean = false,
        val isOutOfDate: Boolean = false
    ) : Inbox

    val hasUnread: Boolean
        get() = this is Loaded && threads.any { it.unread }
}

/** The signed-in coach's conversations in numbers. */
@Serializable
data class ThreadStats(
    val total: Int,
    val unread: Int,
    /** How many of the conversations the coach has replied in; null when there are none. */
    val replyRatePercent: Int? = null
)

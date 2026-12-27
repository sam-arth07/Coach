package com.example.coach.feature.queries

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.startLabel
import com.example.coach.core.time.timeLabel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus

/** One row of a conversation. */
internal sealed interface ChatItem {
    /** For the list, which keeps its place by it. */
    val key: String

    /** Stands above the first message of a day. */
    data class Day(val label: String, override val key: String) : ChatItem

    /** @param time Only on the last of several messages that one side sent within a minute. */
    data class Message(val message: QueryMessage, val time: String?) : ChatItem {
        override val key get() = message.id
    }
}

/** [messages], oldest first, with their days and times in this phone's zone. */
internal fun chatItems(messages: List<QueryMessage>, nowEpochMs: Long, timeZone: TimeZone): List<ChatItem> {
    val today = nowEpochMs.dateIn(timeZone)
    return messages.flatMapIndexed { index, message ->
        val date = message.sentAtEpochMs.dateIn(timeZone)
        val time = message.sentAtEpochMs.timeLabel(timeZone)
        val isNewDay = messages.getOrNull(index - 1)?.sentAtEpochMs?.dateIn(timeZone) != date
        val isFollowed = messages.getOrNull(index + 1)?.let {
            it.senderIsCoach == message.senderIsCoach && it.sentAtEpochMs.dateIn(timeZone) == date &&
                it.sentAtEpochMs.timeLabel(timeZone) == time
        } ?: false
        listOfNotNull(
            ChatItem.Day(dayLabel(date, today), key = "day-$date").takeIf { isNewDay },
            ChatItem.Message(message, time.takeUnless { isFollowed })
        )
    }.distinctBy { it.key }
}

private fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minus(1, DateTimeUnit.DAY) -> "Yesterday"
    else -> date.dateLabel()
}

/** Whether the last message is this side's and [seenUntilEpochMs] says that the other side has seen it. */
internal fun isLastMessageSeen(messages: List<QueryMessage>, isCoachView: Boolean, seenUntilEpochMs: Long?): Boolean {
    val last = messages.lastOrNull() ?: return false
    return last.senderIsCoach == isCoachView && seenUntilEpochMs != null && last.sentAtEpochMs <= seenUntilEpochMs
}

/** What became of a time that the coach suggested. */
internal enum class Suggestion { OPEN, BOOKED, TAKEN_BACK, CLOSED }

/**
 * @param index Of a message that suggests a time. Only what comes after it can take it back.
 * @param closed The messages whose time isn't open for a reason that the chat doesn't show.
 */
internal fun suggestionAt(
    index: Int,
    messages: List<QueryMessage>,
    bookedTimes: Set<Long>,
    closed: Set<String> = emptySet()
): Suggestion {
    val time = messages[index].suggestedStartsAtEpochMs
    return when {
        time in bookedTimes -> Suggestion.BOOKED
        messages.drop(index + 1).any { it.withdrawnStartsAtEpochMs == time } -> Suggestion.TAKEN_BACK
        messages[index].id in closed -> Suggestion.CLOSED
        else -> Suggestion.OPEN
    }
}

/** The text of a message. The backend words a time in the coach's time zone, this has the phone's. */
internal fun QueryMessage.shownText(timeZone: TimeZone): String = when {
    suggestedStartsAtEpochMs != null -> "How about ${suggestedStartsAtEpochMs.startLabel(timeZone)}?"
    withdrawnStartsAtEpochMs != null -> "${withdrawnStartsAtEpochMs.startLabel(timeZone)} doesn't work for me after all."
    else -> text
}

/** Answers to start from while it is this side's turn. They only fill in the text field. */
internal fun quickReplies(messages: List<QueryMessage>, isCoachView: Boolean): List<String> {
    val last = messages.lastOrNull()
    return when {
        last == null || last.senderIsCoach == isCoachView -> emptyList()
        !isCoachView -> listOf("Sounds good!", "Thank you!", "What times work for you?")
        messages.none { it.senderIsCoach } -> listOf(
            "Hi! Happy to help.",
            "What would you like to work on?",
            "Pick any free time on my page to book."
        )
        else -> listOf("Sounds good!", "See you then!", "Can we find another time?")
    }
}

package com.example.coach.feature.queries

import com.example.coach.core.model.QueryMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class ChatItemsTest {
    private val day = 24 * 60 * 60 * 1000L
    private val minute = 60 * 1000L
    private val now = 20_000 * day + 12 * 60 * minute

    private fun message(id: String, sentAt: Long, fromCoach: Boolean = false) =
        QueryMessage(id, "t1", fromCoach, "text of $id", sentAt)

    private fun items(vararg messages: QueryMessage) = chatItems(messages.toList(), now, TimeZone.UTC)

    @Test
    fun everyDayStandsAboveItsFirstMessage() {
        val items = items(
            message("m1", now - 5 * day),
            message("m2", now - day),
            message("m3", now - minute),
            message("m4", now)
        )
        assertEquals(
            listOf("day", "m1", "day", "m2", "day", "m3", "m4"),
            items.map { if (it is ChatItem.Day) "day" else it.key }
        )
        assertEquals(listOf("Yesterday", "Today"), items.filterIsInstance<ChatItem.Day>().map { it.label }.drop(1))
    }

    @Test
    fun aSuggestionIsOpenUntilItIsBookedOrTakenBack() {
        val time = now + day
        val suggestion = message("m1", now, fromCoach = true).copy(suggestedStartsAtEpochMs = time)
        val withdrawal = message("m2", now, fromCoach = true).copy(withdrawnStartsAtEpochMs = time)
        val again = suggestion.copy(id = "m3")
        val messages = listOf(suggestion, withdrawal, again)

        assertEquals(Suggestion.TAKEN_BACK, suggestionAt(0, messages, emptySet()))
        assertEquals(Suggestion.OPEN, suggestionAt(2, messages, emptySet()))
        assertEquals(Suggestion.OPEN, suggestionAt(0, listOf(suggestion, withdrawal.copy(withdrawnStartsAtEpochMs = time + 1)), emptySet()))
        assertEquals(Suggestion.BOOKED, suggestionAt(2, messages, setOf(time)))

        assertEquals(Suggestion.CLOSED, suggestionAt(2, messages, emptySet(), closed = setOf("m3")))

        assertEquals("How about Sat 5 Oct, 12:00 PM?", suggestion.shownText(TimeZone.UTC))
        assertEquals("Sat 5 Oct, 12:00 PM doesn't work for me after all.", withdrawal.shownText(TimeZone.UTC))
        assertEquals("text of m4", message("m4", now).shownText(TimeZone.UTC))
    }

    @Test
    fun ownLastMessageIsSeenUpToTheTimeTheServerSays() {
        val messages = listOf(message("m1", now), message("m2", now + 5))
        fun isSeen(until: Long?, asCoach: Boolean = false) = isLastMessageSeen(messages, asCoach, until)

        assertTrue(isSeen(until = now + 5))
        // From before the last message was sent.
        assertFalse(isSeen(until = now))
        assertFalse(isSeen(until = null))
        // The other side's message.
        assertFalse(isSeen(until = now + 5, asCoach = true))
    }

    @Test
    fun onlyTheLastOfSeveralMessagesInAMinuteShowsTheTime() {
        val items = items(
            message("m1", now),
            message("m2", now + 1),
            message("m3", now + 2, fromCoach = true),
            message("m4", now + minute, fromCoach = true)
        ).filterIsInstance<ChatItem.Message>()
        assertEquals(listOf("m2", "m3", "m4"), items.filter { it.time != null }.map { it.key })
    }

    @Test
    fun repliesAreOfferedToTheSideWhoseTurnItIs() {
        val asked = listOf(message("m1", now))
        assertEquals(emptyList(), quickReplies(asked, isCoachView = false))
        assertEquals("Hi! Happy to help.", quickReplies(asked, isCoachView = true).first())

        val answered = asked + message("m2", now, fromCoach = true)
        assertEquals(emptyList(), quickReplies(answered, isCoachView = true))
        assertEquals("Sounds good!", quickReplies(answered, isCoachView = false).first())
    }
}

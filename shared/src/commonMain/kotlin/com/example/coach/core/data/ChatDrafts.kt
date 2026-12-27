package com.example.coach.core.data

import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.serialization.Serializable

/** The last text sent in a chat, until the backend says that it has it. See [RequestIds] for the id. */
@Serializable
private data class Attempt(val text: String, val requestId: String, val atEpochMs: Long = 0)

/** Later than this, the same words are more likely a new message, like "I'm running late" for the next session. */
private const val SAME_MESSAGE_MS = 6 * 60 * 60_000L

/**
 * What the signed-in person typed in each chat but hasn't sent, kept on this phone. One per process.
 *
 * A message on its way stays in here until it is sent, so that closing the app doesn't lose it, but
 * [all] leaves it out, so that nobody who opens the chat meanwhile sends it twice.
 */
class ChatDrafts(private val cache: AccountCache, private val clock: Clock = Clock.System) {

    private val sending = mutableMapOf<String, String>()

    /** By the conversation's id. */
    fun all(): Map<String, String> = stored().filter { (threadId, text) -> sending[threadId] != text }

    /** Replaces the one of a chat, or forgets it if [text] is blank. The oldest go when there are too many. */
    fun keep(threadId: String, text: String) {
        val others = stored() - threadId
        val kept = text.ifBlank { sending[threadId].orEmpty() }
        // They gave up on it, so the same words later on are a new message.
        if (kept.isBlank() && threadId in attempts()) saveAttempts(attempts() - threadId)
        val drafts = if (kept.isBlank()) others else others + (threadId to kept)
        cache.save(KEY, drafts.entries.toList().takeLast(MAX_CACHED).associate { it.toPair() })
    }

    /**
     * Gives the id to send it with. It is the one from before if [text] was sent already and no answer
     * came, even if the app was closed since then, so that the message can't arrive twice. That holds for
     * a few hours.
     */
    @OptIn(ExperimentalUuidApi::class)
    fun startSending(threadId: String, text: String): String {
        sending[threadId] = text
        keep(threadId, text)
        val now = clock.now().toEpochMilliseconds()
        attempts()[threadId]?.takeIf { it.text == text && now - it.atEpochMs < SAME_MESSAGE_MS }?.let { return it.requestId }
        val requestId = Uuid.random().toString()
        saveAttempts(attempts() - threadId + (threadId to Attempt(text, requestId, now)))
        return requestId
    }

    /** Unless [isSent], the message is a draft again. Something typed since then stays either way. */
    fun finishSending(threadId: String, text: String, isSent: Boolean) {
        if (sending[threadId] == text) sending -= threadId
        if (!isSent) return
        if (stored()[threadId] == text) keep(threadId, "")
        if (attempts()[threadId]?.text == text) saveAttempts(attempts() - threadId)
    }

    private fun stored(): Map<String, String> = cache.load<Map<String, String>>(KEY).orEmpty()

    private fun attempts(): Map<String, Attempt> = cache.load<Map<String, Attempt>>(ATTEMPTS_KEY).orEmpty()

    private fun saveAttempts(attempts: Map<String, Attempt>) =
        cache.save(ATTEMPTS_KEY, attempts.entries.toList().takeLast(MAX_CACHED).associate { it.toPair() })

    private companion object {
        const val KEY = "drafts"
        const val ATTEMPTS_KEY = "drafts_sent"
    }
}

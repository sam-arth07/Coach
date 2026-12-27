package com.example.coach.core.data

/**
 * What the signed-in person typed in each chat but hasn't sent, kept on this phone. One per process.
 *
 * A message on its way stays in here until it is sent, so that closing the app doesn't lose it, but
 * [all] leaves it out, so that nobody who opens the chat meanwhile sends it twice.
 */
class ChatDrafts(private val cache: AccountCache) {

    private val sending = mutableMapOf<String, String>()

    /** By the conversation's id. */
    fun all(): Map<String, String> = stored().filter { (threadId, text) -> sending[threadId] != text }

    /** Replaces the one of a chat, or forgets it if [text] is blank. The oldest go when there are too many. */
    fun keep(threadId: String, text: String) {
        val others = stored() - threadId
        val kept = text.ifBlank { sending[threadId].orEmpty() }
        val drafts = if (kept.isBlank()) others else others + (threadId to kept)
        cache.save(KEY, drafts.entries.toList().takeLast(MAX_CACHED).associate { it.toPair() })
    }

    fun startSending(threadId: String, text: String) {
        sending[threadId] = text
        keep(threadId, text)
    }

    /** Unless [isSent], the message is a draft again. Something typed since then stays either way. */
    fun finishSending(threadId: String, text: String, isSent: Boolean) {
        if (sending[threadId] == text) sending -= threadId
        if (isSent && stored()[threadId] == text) keep(threadId, "")
    }

    private fun stored(): Map<String, String> = cache.load<Map<String, String>>(KEY).orEmpty()

    private companion object {
        const val KEY = "drafts"
    }
}

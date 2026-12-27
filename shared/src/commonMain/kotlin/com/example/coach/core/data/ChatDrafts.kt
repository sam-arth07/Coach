package com.example.coach.core.data

/** What the signed-in person typed in each chat but hasn't sent, kept on this phone. */
class ChatDrafts(private val cache: AccountCache) {

    /** By the conversation's id. */
    fun all(): Map<String, String> = cache.load<Map<String, String>>(KEY).orEmpty()

    /** Replaces the one of a chat, or forgets it if [text] is blank. The oldest go when there are too many. */
    fun keep(threadId: String, text: String) {
        val others = all() - threadId
        val drafts = if (text.isBlank()) others else others + (threadId to text)
        cache.save(KEY, drafts.entries.toList().takeLast(MAX_CACHED).associate { it.toPair() })
    }

    private companion object {
        const val KEY = "drafts"
    }
}

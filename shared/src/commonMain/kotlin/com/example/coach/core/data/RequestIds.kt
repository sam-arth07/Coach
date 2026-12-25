package com.example.coach.core.data

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Ids for things that must not be sent twice. When a response is lost the app
 * can't tell whether the backend got the request, so the person sends it again.
 * The backend recognises the repeated id and returns what it already stored.
 *
 * One per screen that sends something.
 */
class RequestIds {
    private var pending: Pair<Any, String>? = null

    /** The id used before if [content] was sent and not yet [confirm]ed, otherwise a new one. */
    @OptIn(ExperimentalUuidApi::class)
    fun idFor(content: Any): String {
        pending?.let { (sent, id) -> if (sent == content) return id }
        return Uuid.random().toString().also { pending = content to it }
    }

    /** The request with this id went through, so sending the same content again is on purpose. */
    fun confirm(id: String) {
        if (pending?.second == id) pending = null
    }

    /** The person gave up on what they were sending. */
    fun forget() {
        pending = null
    }
}

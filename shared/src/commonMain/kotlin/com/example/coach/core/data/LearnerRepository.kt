package com.example.coach.core.data

import com.example.coach.core.model.Learner
import com.example.coach.core.model.ListedLearner
import com.example.coach.core.network.ApiException
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.PrepaidSessionsRequestBody
import com.example.coach.core.network.SaveNoteRequestBody
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.delay

/** What the signed-in coach knows about their learners, each found by the conversation with them. */
interface LearnerRepository {
    /** Those whose name contains [query], whoever has the next session first. */
    suspend fun list(query: String, offset: Int, limit: Int): PagedResponse<ListedLearner>

    suspend fun get(threadId: String): Learner

    /** Replaces the coach's note. An empty one removes it. */
    suspend fun saveNote(threadId: String, text: String): Learner

    /**
     * Notes how many sessions the learner has paid for and not booked yet. They get a message about it, and each
     * session they book uses one up. It fails if the number is no longer [was]; see [ApiException.isPrepaidChanged].
     */
    suspend fun setPrepaidSessions(threadId: String, sessions: Int, was: Int)
}

/** 🔒. Nothing is kept here, so nothing carries over from one account to the next. */
class RemoteLearnerRepository(private val client: HttpClient) : LearnerRepository {
    override suspend fun list(query: String, offset: Int, limit: Int): PagedResponse<ListedLearner> =
        client.get("/me/learners") {
            parameter("q", query)
            parameter("offset", offset)
            parameter("limit", limit)
        }.bodyOrThrow()

    override suspend fun get(threadId: String): Learner = client.get("/me/learners/$threadId").bodyOrThrow()

    override suspend fun saveNote(threadId: String, text: String): Learner =
        client.put("/me/learners/$threadId/note") { setBody(SaveNoteRequestBody(text)) }.bodyOrThrow()

    override suspend fun setPrepaidSessions(threadId: String, sessions: Int, was: Int) =
        client.put("/me/learners/$threadId/prepaid-sessions") { setBody(PrepaidSessionsRequestBody(sessions, was)) }.bodyOrThrow<Unit>()
}

class MockLearnerRepository : LearnerRepository {
    private val notes = mutableMapOf<String, String>()
    private val prepaid = mutableMapOf<String, Int>()

    override suspend fun list(query: String, offset: Int, limit: Int): PagedResponse<ListedLearner> {
        delay(300)
        val found = listOf(ListedLearner("t3", "Suchitra Prusti", note = notes["t3"].orEmpty(), prepaidSessions = prepaid["t3"] ?: 0))
            .filter { it.name.contains(query, ignoreCase = true) }
        return PagedResponse(found.drop(offset).take(limit), found.size)
    }

    override suspend fun get(threadId: String): Learner {
        delay(300)
        return Learner(note = notes[threadId].orEmpty(), prepaidSessions = prepaid[threadId] ?: 0)
    }

    override suspend fun saveNote(threadId: String, text: String): Learner {
        notes[threadId] = text
        return get(threadId)
    }

    override suspend fun setPrepaidSessions(threadId: String, sessions: Int, was: Int) {
        delay(300)
        prepaid[threadId] = sessions
    }
}

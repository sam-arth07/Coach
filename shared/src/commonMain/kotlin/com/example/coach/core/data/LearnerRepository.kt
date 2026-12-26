package com.example.coach.core.data

import com.example.coach.core.model.Learner
import com.example.coach.core.network.SaveNoteRequestBody
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.delay

/** What the signed-in coach knows about their learners, each found by the conversation with them. */
interface LearnerRepository {
    suspend fun get(threadId: String): Learner

    /** Replaces the coach's note. An empty one removes it. */
    suspend fun saveNote(threadId: String, text: String): Learner
}

/** 🔒. Nothing is kept here, so nothing carries over from one account to the next. */
class RemoteLearnerRepository(private val client: HttpClient) : LearnerRepository {
    override suspend fun get(threadId: String): Learner = client.get("/me/learners/$threadId").bodyOrThrow()

    override suspend fun saveNote(threadId: String, text: String): Learner =
        client.put("/me/learners/$threadId/note") { setBody(SaveNoteRequestBody(text)) }.bodyOrThrow()
}

class MockLearnerRepository : LearnerRepository {
    private val notes = mutableMapOf<String, String>()

    override suspend fun get(threadId: String): Learner {
        delay(300)
        return Learner(note = notes[threadId].orEmpty())
    }

    override suspend fun saveNote(threadId: String, text: String): Learner {
        notes[threadId] = text
        return get(threadId)
    }
}

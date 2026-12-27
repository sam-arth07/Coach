package com.example.coach.core.data

import com.example.coach.core.model.OwnPracticeTask
import com.example.coach.core.model.PracticeTask
import com.example.coach.core.network.AddTaskRequestBody
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.TaskDoneRequestBody
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.network.throwOnError
import com.example.coach.core.session.AppVisibility
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** The most the backend sends at once. Up to 20 can be left to do with one coach, so the rest are the last ones done. */
private const val TASKS_SIZE = 100

/** A notification tells the learner about new ones. */
private const val OPEN_TASKS_POLL_MS = 5 * 60_000L

private const val OPEN_TASKS = "practice"

/** What coaches give their learners to do between sessions. */
interface PracticeRepository {
    /** What the signed-in learner has left to do for all their coaches, the oldest first. Begins with what the phone kept. */
    fun open(): Flow<Result<List<OwnPracticeTask>>>

    /** Makes [open] fetch again now. */
    fun refresh()

    /** The tasks of one conversation, for both sides. What is left to do comes first. */
    suspend fun tasks(threadId: String): List<PracticeTask>

    /** For the coach. Repeating a [requestId] doesn't add the task twice. */
    suspend fun add(threadId: String, text: String, requestId: String): PracticeTask

    /** For the coach. */
    suspend fun remove(taskId: String)

    /** For the learner. */
    suspend fun setDone(taskId: String, isDone: Boolean): PracticeTask
}

/** 🔒. Nothing is kept here, so nothing carries over from one account to the next, and [AccountCache] knows whose it is. */
class RemotePracticeRepository(
    private val client: HttpClient,
    private val visibility: AppVisibility,
    private val cache: AccountCache
) : PracticeRepository {

    /** Goes up when [open] should fetch again. */
    private val changes = MutableStateFlow(0)

    override fun refresh() = changes.update { it + 1 }

    override fun open(): Flow<Result<List<OwnPracticeTask>>> = visibility.polled(changes, OPEN_TASKS_POLL_MS) {
        cache.saving(OPEN_TASKS) {
            client.get("/me/practice-tasks") { parameter("limit", TASKS_SIZE) }.bodyOrThrow<PagedResponse<OwnPracticeTask>>().items
        }
    }.onStart { cache.load<List<OwnPracticeTask>>(OPEN_TASKS)?.let { emit(Result.success(it)) } }

    override suspend fun tasks(threadId: String): List<PracticeTask> =
        client.get("/threads/$threadId/practice-tasks") { parameter("limit", TASKS_SIZE) }
            .bodyOrThrow<PagedResponse<PracticeTask>>().items

    override suspend fun add(threadId: String, text: String, requestId: String): PracticeTask =
        client.post("/threads/$threadId/practice-tasks") { setBody(AddTaskRequestBody(text, requestId)) }.bodyOrThrow()

    override suspend fun remove(taskId: String) = client.delete("/practice-tasks/$taskId").throwOnError()

    override suspend fun setDone(taskId: String, isDone: Boolean): PracticeTask =
        client.put("/practice-tasks/$taskId/done") { setBody(TaskDoneRequestBody(isDone)) }
            .bodyOrThrow<PracticeTask>()
            .also { refresh() }
}

class MockPracticeRepository : PracticeRepository {
    private val all = MutableStateFlow(
        listOf(
            PracticeTask("p1", "t1", "Scales, 10 minutes a day"),
            PracticeTask("p2", "t1", "Learn the chorus by heart")
        )
    )

    override fun open(): Flow<Result<List<OwnPracticeTask>>> = all.map { tasks ->
        Result.success(tasks.filterNot { it.isDone }.map { OwnPracticeTask(it.id, it.threadId, it.text, "Your coach") })
    }

    override fun refresh() = Unit

    override suspend fun tasks(threadId: String): List<PracticeTask> =
        all.value.filter { it.threadId == threadId }.sortedBy { it.isDone }

    override suspend fun add(threadId: String, text: String, requestId: String): PracticeTask {
        val task = PracticeTask(requestId, threadId, text)
        all.update { it + task }
        return task
    }

    override suspend fun remove(taskId: String) = all.update { tasks -> tasks.filterNot { it.id == taskId } }

    override suspend fun setDone(taskId: String, isDone: Boolean): PracticeTask {
        val doneAt = if (isDone) Clock.System.now().toEpochMilliseconds() else null
        all.update { tasks -> tasks.map { if (it.id == taskId) it.copy(doneAtEpochMs = doneAt) else it } }
        return all.value.first { it.id == taskId }
    }
}

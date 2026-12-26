package com.example.coach.feature.practice

import com.example.coach.core.data.PracticeRepository
import com.example.coach.core.model.OwnPracticeTask
import com.example.coach.core.model.PracticeTask
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakePractice : PracticeRepository {
    val open = MutableStateFlow(listOf(OwnPracticeTask("1", "t1", "Scales"), OwnPracticeTask("2", "t2", "Serve")))
    var tasks = listOf(PracticeTask("1", "t1", "Scales"), PracticeTask("2", "t1", "Chords"))
    var failure: Exception? = null

    /** Requests wait for it while it is set. */
    var gate: CompletableDeferred<Unit>? = null
    val requestIds = mutableListOf<String>()

    private suspend fun respond() {
        gate?.await()
        failure?.let { throw it }
    }

    var refreshes = 0

    override fun refresh() {
        refreshes++
    }

    override fun open() = open.map { Result.success(it) }

    override suspend fun tasks(threadId: String): List<PracticeTask> {
        val now = tasks
        respond()
        return now
    }

    override suspend fun add(threadId: String, text: String, requestId: String): PracticeTask {
        requestIds += requestId
        respond()
        return PracticeTask(requestId, threadId, text).also { tasks = tasks + it }
    }

    override suspend fun remove(taskId: String) {
        respond()
        tasks = tasks.filterNot { it.id == taskId }
    }

    override suspend fun setDone(taskId: String, isDone: Boolean): PracticeTask {
        respond()
        if (isDone) open.value = open.value.filterNot { it.id == taskId }
        tasks = tasks.map { if (it.id == taskId) it.copy(doneAtEpochMs = 1L.takeIf { isDone }) else it }
        return tasks.first { it.id == taskId }
    }
}

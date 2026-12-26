package com.example.coach.feature.practice

import com.example.coach.core.data.PracticeRepository
import com.example.coach.core.model.PracticeTask
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Ticks off a task or takes that back, and tells the learner if that failed. Not with an effect,
 * because by then they may have left the screen.
 *
 * @return null if it failed
 */
internal suspend fun PracticeRepository.trySetDone(taskId: String, isDone: Boolean): PracticeTask? =
    withContext(NonCancellable) {
        try {
            setDone(taskId, isDone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CoachSnackbarManager.show(e.message ?: "Couldn't save your practice", CoachSnackbarType.Error)
            null
        }
    }

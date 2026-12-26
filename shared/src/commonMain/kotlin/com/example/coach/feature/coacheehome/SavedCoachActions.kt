package com.example.coach.feature.coacheehome

import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Saves the coach or takes them off the list, and tells the learner if that failed. Not with an
 * effect, because by then they may have left the screen.
 */
internal suspend fun SavedCoachRepository.trySetSaved(coach: Coach, isSaved: Boolean) = withContext(NonCancellable) {
    try {
        setSaved(coach, isSaved)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val message = if ((e as? ApiException)?.isSavedListFull == true) {
            "Your list is full. Remove a saved coach first"
        } else {
            "Couldn't change your saved coaches. Try again"
        }
        CoachSnackbarManager.show(message, CoachSnackbarType.Error)
    }
}

/** For screens that still work without the list. */
internal suspend fun SavedCoachRepository.tryLoad() {
    try {
        ensureLoaded()
    } catch (@Suppress("SwallowedException") e: AccountDataException) {
        // Tried again the next time one of them loads.
    }
}

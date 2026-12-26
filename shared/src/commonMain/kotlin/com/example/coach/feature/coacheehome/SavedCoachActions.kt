package com.example.coach.feature.coacheehome

import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.network.ApiException
import kotlinx.coroutines.CancellationException

/** Saves the coach or takes them off the list. Returns what to tell the learner if that failed. */
internal suspend fun SavedCoachRepository.trySetSaved(coach: Coach, isSaved: Boolean): String? = try {
    setSaved(coach, isSaved)
    null
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    if ((e as? ApiException)?.isSavedListFull == true) {
        "Your list is full. Remove a saved coach first"
    } else {
        "Couldn't change your saved coaches. Try again"
    }
}

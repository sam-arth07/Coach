package com.example.coach.feature.booking

import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Asks for a notification once [coach] can be booked, or takes that back. Tells the learner if it fails, and
 * returns whether it is on now. Whoever leaves the screen right away still expects it to be saved.
 */
internal suspend fun BookingRepository.trySetAlert(coach: Coach, isOn: Boolean): Boolean = withContext(NonCancellable) {
    runCatching { setAlert(coach.id, isOn) }.fold(
        onSuccess = { isOn },
        onFailure = {
            // Not an effect, because they may be on another screen by now.
            CoachSnackbarManager.show(
                "Couldn't change the notification about ${coach.name}. Try again.",
                CoachSnackbarType.Error
            )
            !isOn
        }
    )
}

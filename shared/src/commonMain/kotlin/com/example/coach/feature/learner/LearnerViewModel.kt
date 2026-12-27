package com.example.coach.feature.learner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.network.ApiException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_LEARNER_NOTE_LENGTH = 2000

/** What the backend accepts. */
private const val MAX_PREPAID = 100

/** ViewModel for a coach's notes about a learner, implementing MVI via [LearnerContract]. */
class LearnerViewModel(private val learnerRepository: LearnerRepository) : ViewModel() {

    private val _state = MutableStateFlow(LearnerContract.State())
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the screen while the note is
    // being saved. The result then waits until the screen is shown again.
    private val _effect = Channel<LearnerContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var threadId: String? = null
    private var loadJob: Job? = null

    fun handleIntent(intent: LearnerContract.Intent) {
        when (intent) {
            is LearnerContract.Intent.Load -> {
                val isBack = threadId == intent.threadId && _state.value.learner != null
                threadId = intent.threadId
                if (isBack) refresh(intent.threadId) else load(intent.threadId)
            }
            LearnerContract.Intent.OnRetryClicked -> threadId?.let(::load)
            // A change made during a save would be lost when the screen closes after it.
            is LearnerContract.Intent.OnNoteChanged ->
                _state.update { if (it.isSaving) it else it.copy(note = intent.text.take(MAX_LEARNER_NOTE_LENGTH)) }
            LearnerContract.Intent.OnSaveClicked -> save()
            LearnerContract.Intent.OnPracticeClicked -> threadId?.let { emit(LearnerContract.Effect.NavigateToPractice(it)) }
            is LearnerContract.Intent.PrepaidIntent -> handlePrepaidIntent(intent)
            LearnerContract.Intent.OnBackClicked -> goBack()
            LearnerContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                emit(LearnerContract.Effect.NavigateBack)
            }
            LearnerContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun handlePrepaidIntent(intent: LearnerContract.Intent.PrepaidIntent) {
        when (intent) {
            LearnerContract.Intent.OnPrepaidClicked ->
                _state.update { it.copy(prepaidEdit = it.learner?.let { l -> LearnerContract.PrepaidEdit(l.prepaidSessions) }) }
            is LearnerContract.Intent.OnPrepaidChanged -> _state.update {
                val edit = it.prepaidEdit?.takeUnless { edit -> edit.isSaving }
                if (edit == null) it else it.copy(prepaidEdit = LearnerContract.PrepaidEdit(intent.sessions.coerceIn(0, MAX_PREPAID)))
            }
            LearnerContract.Intent.OnPrepaidConfirmed -> savePrepaid()
            LearnerContract.Intent.OnPrepaidDismissed ->
                _state.update { if (it.prepaidEdit?.isSaving == true) it else it.copy(prepaidEdit = null) }
        }
    }

    private fun savePrepaid() {
        val id = threadId
        val was = _state.value.learner?.prepaidSessions
        val edit = _state.value.prepaidEdit?.takeUnless { it.isSaving }
        if (id == null || was == null || edit == null) return
        if (edit.sessions == was) _state.update { it.copy(prepaidEdit = null) } else savePrepaid(id, edit, was)
    }

    private fun savePrepaid(id: String, edit: LearnerContract.PrepaidEdit, was: Int) {
        _state.update { it.copy(prepaidEdit = edit.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            try {
                learnerRepository.setPrepaidSessions(id, edit.sessions, was)
                _state.update { it.copy(learner = it.learner?.copy(prepaidSessions = edit.sessions), prepaidEdit = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val now = if ((e as? ApiException)?.isPrepaidChanged == true) prepaidNow(id) else null
                _state.update { it.withFailedPrepaid(edit.sessions, was, now, e.message ?: "Couldn't save it") }
            }
        }
    }

    private suspend fun prepaidNow(id: String): Int? =
        try {
            learnerRepository.get(id).prepaidSessions
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("SwallowedException") e: Exception) {
            null // The coach can try again, which ends here once more.
        }

    /** @param now The number that a booking or a cancellation made of [was] meanwhile. */
    private fun LearnerContract.State.withFailedPrepaid(sessions: Int, was: Int, now: Int?, message: String) =
        if (now == null) {
            copy(prepaidEdit = LearnerContract.PrepaidEdit(sessions, error = message))
        } else {
            copy(
                learner = learner?.copy(prepaidSessions = now),
                // The coach wanted to add some or take some off, which still holds.
                prepaidEdit = LearnerContract.PrepaidEdit(
                    sessions = (now + sessions - was).coerceIn(0, MAX_PREPAID),
                    error = "A session was booked or cancelled meanwhile, so it was $now, not $was. Please check the number."
                )
            )
        }

    private fun emit(effect: LearnerContract.Effect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun goBack() {
        val s = _state.value
        when {
            // The note may be saved already, so the answer decides where to go.
            s.isSaving -> Unit
            s.hasUnsavedChanges -> _state.update { it.copy(isConfirmingDiscard = true) }
            else -> emit(LearnerContract.Effect.NavigateBack)
        }
    }

    private fun load(id: String) {
        // Coming back to the app asks again, also while the first answer is still on its way.
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val learner = learnerRepository.get(id)
                _state.update { it.copy(isLoading = false, learner = learner, note = learner.note) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load your notes") }
            }
        }
    }

    /** Back from the practice of the learner or from another app. The note stays as it is here, since only this screen changes it. */
    private fun refresh(id: String) {
        viewModelScope.launch {
            try {
                val now = learnerRepository.get(id)
                _state.update { s -> s.copy(learner = s.learner?.let { now.copy(note = it.note) }) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                // What was loaded before is still there.
            }
        }
    }

    private fun save() {
        val s = _state.value
        val id = threadId
        if (id == null || !s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val learner = learnerRepository.saveNote(id, s.note.trim())
                _state.update { it.copy(learner = learner, note = learner.note) }
                _effect.send(LearnerContract.Effect.ShowSnackbar("Notes saved", CoachSnackbarType.Success))
                _effect.send(LearnerContract.Effect.NavigateBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _effect.send(
                    LearnerContract.Effect.ShowSnackbar(e.message ?: "Couldn't save your notes", CoachSnackbarType.Error)
                )
            }
        }
    }
}

package com.example.coach.feature.learner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.LearnerRepository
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
            LearnerContract.Intent.OnBackClicked -> goBack()
            LearnerContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                emit(LearnerContract.Effect.NavigateBack)
            }
            LearnerContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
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

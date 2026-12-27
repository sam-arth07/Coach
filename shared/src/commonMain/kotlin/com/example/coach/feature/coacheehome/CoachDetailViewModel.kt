package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.data.UserRepository
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.SessionPackage
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import com.example.coach.feature.booking.askForPackage
import com.example.coach.feature.booking.trySetAlert
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SHOWN_FREE_TIMES = 4

/**
 * ViewModel for the Coach Detail Screen (Playo-style revamp) implementing MVI.
 *
 * Koin wiring note: constructor now takes [ReviewRepository] — update the
 * existing `viewModelOf(::CoachDetailViewModel)` in AppModule.kt; Koin's
 * constructor injection resolves the extra parameter automatically as long as
 * MockReviewRepository (or a real impl) is bound to ReviewRepository in the
 * single appModule.
 */
class CoachDetailViewModel(
    private val coachRepository: CoachRepository,
    private val reviewRepository: ReviewRepository,
    private val bookingRepository: BookingRepository,
    private val queriesRepository: QueriesRepository,
    private val userRepository: UserRepository,
    private val savedCoachRepository: SavedCoachRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CoachDetailContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachDetailContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var coachId: String? = null

    init {
        viewModelScope.launch {
            queriesRepository.inbox(asCoach = false).collect { showThread() }
        }
        viewModelScope.launch {
            savedCoachRepository.saved.collect { saved ->
                _state.update { it.copy(savedIds = saved.mapTo(mutableSetOf()) { coach -> coach.id }) }
            }
        }
    }

    fun handleIntent(intent: CoachDetailContract.Intent) {
        when (intent) {
            is CoachDetailContract.Intent.Load -> {
                if (coachId != intent.coachId) {
                    coachId = intent.coachId
                    load(intent.coachId)
                } else {
                    refresh(intent.coachId)
                }
            }
            is CoachDetailContract.Intent.OnBookClicked -> leaveFor("Sign in to book a session") {
                CoachDetailContract.Effect.NavigateToBookSession(it, intent.startsAtEpochMs)
            }
            is CoachDetailContract.Intent.OnMessageClicked -> write(intent.wanted)
            CoachDetailContract.Intent.OnAlertClicked ->
                asLearner("Sign in to hear when a time is free") { toggleAlert() }
            CoachDetailContract.Intent.OnSaveClicked -> asLearner("Sign in to save coaches") { toggleSaved() }
            is CoachDetailContract.Intent.OnHeroPageChanged -> {
                _state.update { it.copy(heroPage = intent.page) }
            }
            CoachDetailContract.Intent.OnAllReviewsClicked -> _state.update { it.copy(areAllReviewsShown = true) }
            is CoachDetailContract.Intent.ShareIntent -> handleShareIntent(intent)
            CoachDetailContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachDetailContract.Effect.NavigateBack)
                }
            }
            CoachDetailContract.Intent.Refresh -> {
                coachId?.let { load(it) }
            }
        }
    }

    private fun handleShareIntent(intent: CoachDetailContract.Intent.ShareIntent) {
        when (intent) {
            CoachDetailContract.Intent.OnShareClicked -> {
                _state.update { it.copy(isShareSheetOpen = true) }
            }
            // The Screen has shared it already.
            CoachDetailContract.Intent.OnShareExternalClicked,
            CoachDetailContract.Intent.OnShareSheetDismissed -> {
                _state.update { it.copy(isShareSheetOpen = false) }
            }
            CoachDetailContract.Intent.OnCopyLinkClicked -> {
                // Clipboard is already set by the Screen before firing this intent.
                _state.update { it.copy(isShareSheetOpen = false) }
                viewModelScope.launch {
                    _effect.emit(
                        CoachDetailContract.Effect.ShowSnackbar(
                            message = "Link copied",
                            type = CoachSnackbarType.Success
                        )
                    )
                }
            }
        }
    }

    /** Asks the backend whether the page is the coach's own, because the session only knows Clerk's id. */
    private suspend fun viewerOf(coachId: String): CoachDetailContract.Viewer = when {
        session.account?.role != UserRole.COACH -> CoachDetailContract.Viewer.LEARNER
        userRepository.getId() == coachId -> CoachDetailContract.Viewer.OWNER
        else -> CoachDetailContract.Viewer.OTHER_COACH
    }

    private suspend fun toggleSaved() {
        val s = _state.value
        val coach = s.coach ?: return
        savedCoachRepository.trySetSaved(coach, isSaved = !s.isSaved)
    }

    /** Without it, their review is among the others. */
    private suspend fun loadMyReview(coachId: String) {
        if (session.account == null || _state.value.viewer != CoachDetailContract.Viewer.LEARNER) return
        runCatching { reviewRepository.getMyReview(coachId) }
            .onSuccess { review -> _state.update { it.copy(myReview = review) } }
    }

    /** Without an answer it shows as off, and turning it on again does no harm. */
    private suspend fun loadAlert(coachId: String) {
        if (session.account == null) return
        if (!_state.value.canAskForAlert) {
            // The backend turns it off once it has told them.
            _state.update { it.copy(isAlertOn = false) }
            return
        }
        runCatching { bookingRepository.isAlertOn(coachId) }
            .onSuccess { isOn -> _state.update { if (it.isSavingAlert) it else it.copy(isAlertOn = isOn) } }
    }

    private suspend fun toggleAlert() {
        val s = _state.value
        val coach = s.coach
        if (coach == null || s.isSavingAlert) return
        _state.update { it.copy(isSavingAlert = true) }
        val isOn = bookingRepository.trySetAlert(coach, !s.isAlertOn)
        _state.update { it.copy(isSavingAlert = false, isAlertOn = isOn) }
    }

    private fun CoachDetailContract.State.with(free: FreeTimes) =
        copy(freeTimes = free.startsAtEpochMs.take(SHOWN_FREE_TIMES), hasHours = free.sessionMinutes != null)

    /** With [wanted] the message is typed in for them. They still send it on their own. */
    private fun write(wanted: SessionPackage?) = leaveFor("Sign in to message a coach") { coachId ->
        val draft = wanted?.let { _state.value.coach?.askForPackage(it) }.orEmpty()
        _state.value.threadId?.let { CoachDetailContract.Effect.NavigateToChat(it, draft) }
            ?: CoachDetailContract.Effect.NavigateToSendInterest(coachId, draft)
    }

    /** Opens a screen about this coach. */
    private fun leaveFor(guestMessage: String, screen: (String) -> CoachDetailContract.Effect) {
        val id = coachId ?: return
        asLearner(guestMessage) { _effect.emit(screen(id)) }
    }

    /** A guest has to sign in first, because the backend refuses them. */
    private fun asLearner(guestMessage: String, action: suspend () -> Unit) {
        viewModelScope.launch {
            if (session.account == null) {
                _effect.emit(CoachDetailContract.Effect.ShowSnackbar(guestMessage))
                _effect.emit(CoachDetailContract.Effect.NavigateToWelcome)
            } else if (_state.value.viewer != CoachDetailContract.Viewer.LEARNER) {
                _effect.emit(CoachDetailContract.Effect.ShowSnackbar("Only learners can book and write"))
            } else {
                action()
            }
        }
    }

    /** Finds the learner's conversation with this coach among the ones in their inbox. */
    private fun showThread() {
        val threads = (queriesRepository.inbox(asCoach = false).value as? Inbox.Loaded)?.threads.orEmpty()
        _state.update { it.copy(threadId = threads.firstOrNull { thread -> thread.coachId == coachId }?.id) }
    }

    /**
     * For coming back to this page, where a time it showed may just have been booked, or a tap on
     * a notification that the coach answered the learner's review.
     */
    private fun refresh(coachId: String) {
        // The rating and its count change with the reviews.
        viewModelScope.launch {
            runCatching { coachRepository.getCoachById(coachId) }
                .onSuccess { coach -> if (coach != null) _state.update { it.copy(coach = coach) } }
        }
        viewModelScope.launch {
            runCatching { reviewRepository.getReviewsForCoach(coachId) }
                .onSuccess { reviews -> _state.update { it.withReviews(reviews) } }
            loadMyReview(coachId)
        }
        viewModelScope.launch {
            runCatching { bookingRepository.getFreeTimes(coachId) }
                .onSuccess { free -> _state.update { it.with(free) } }
            loadAlert(coachId)
        }
    }

    private fun load(coachId: String) {
        showThread()
        viewModelScope.launch { savedCoachRepository.tryRefresh() }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val viewer = viewerOf(coachId)
                val coach = coachRepository.getCoachById(coachId)
                val categoryNames = if (coach != null) {
                    val categories = coachRepository.getCategories()
                    coach.categoryIds.mapNotNull { id -> categories.find { it.id == id }?.name }
                } else {
                    emptyList()
                }
                val reviews = runCatching { reviewRepository.getReviewsForCoach(coachId) }
                    .getOrDefault(emptyList())
                // Without them the page still offers a message.
                val free = runCatching { bookingRepository.getFreeTimes(coachId) }.getOrDefault(FreeTimes())
                _state.update {
                    it.copy(
                        isLoading = false,
                        viewer = viewer,
                        coach = coach,
                        categoryNames = categoryNames,
                        reviews = reviews,
                        error = if (coach == null) "Coach not found" else null
                    ).with(free)
                }
                loadMyReview(coachId)
                loadAlert(coachId)
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load this coach") }
            }
        }
    }
}

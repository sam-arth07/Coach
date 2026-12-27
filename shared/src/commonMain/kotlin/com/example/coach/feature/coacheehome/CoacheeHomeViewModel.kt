package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.model.Inbox
import com.example.coach.core.session.AccountDataException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.userIdAs
import com.example.coach.feature.booking.toRepeat
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How long typing has to pause before a search is sent. */
private const val SEARCH_DEBOUNCE_MS = 300L

/**
 * ViewModel for the Coachee Home Screen implementing MVI.
 */
class CoacheeHomeViewModel(
    private val coachRepository: CoachRepository,
    private val session: SessionManager,
    private val profileRepository: CoacheeProfileRepository,
    private val queriesRepository: QueriesRepository,
    private val bookingRepository: BookingRepository,
    private val savedCoachRepository: SavedCoachRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        CoacheeHomeContract.State(isGuest = session.activeRole == UserRole.GUEST)
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoacheeHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var searchJob: Job? = null
    private var coachesJob: Job? = null

    init {
        val savedCoaches = coachRepository.savedCoaches()
        if (savedCoaches.isNotEmpty()) showCoaches(coachRepository.savedCategories(), savedCoaches, isSaved = true)
        loadHome()
        // A guest can sign in from here and come back to this same screen.
        viewModelScope.launch {
            session.state.collect {
                _state.update { it.copy(isGuest = session.activeRole == UserRole.GUEST) }
            }
        }
        viewModelScope.launch {
            queriesRepository.inbox(asCoach = false).collect { inbox ->
                _state.update { it.copy(threads = (inbox as? Inbox.Loaded)?.threads.orEmpty()) }
            }
        }
        followSessions()
        viewModelScope.launch {
            savedCoachRepository.saved.collect { saved -> _state.update { it.copy(savedCoaches = saved).filtered() } }
        }
        // The lists work without them, so a failure isn't shown.
        viewModelScope.launch {
            bookingRepository.nextFreeTimes().collect { result ->
                result.onSuccess { times -> _state.update { it.copy(nextFree = times, isNextFreeLoaded = true).filtered() } }
            }
        }
        // Live identity for the header: real name + onboarding selfie.
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                _state.update { it.copy(userName = profile.name, photoRef = profile.photoRef) }
            }
        }
    }

    fun handleIntent(intent: CoacheeHomeContract.Intent) {
        when (intent) {
            is CoacheeHomeContract.Intent.OnSearchQueryChanged -> onSearchQueryChanged(intent.query)

            CoacheeHomeContract.Intent.OnSearchRetried -> onSearchQueryChanged(_state.value.searchQuery)

            is CoacheeHomeContract.Intent.OnCategoryClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachList(intent.categoryId))
            }

            is CoacheeHomeContract.Intent.OnCoachClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachDetail(intent.coachId))
            }

            CoacheeHomeContract.Intent.OnGalleryClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToGallery)
            }

            CoacheeHomeContract.Intent.Refresh -> loadHome()

            // Filter sheet
            is CoacheeHomeContract.Intent.OnFilterChipClicked ->
                _state.update { it.copy(openFilterSection = intent.section) }

            CoacheeHomeContract.Intent.OnFilterSheetDismissed ->
                _state.update { it.copy(openFilterSection = null) }

            is CoacheeHomeContract.Intent.OnFiltersApplied -> _state.update { s ->
                s.copy(filters = intent.filters, openFilterSection = null).filtered()
            }

            is CoacheeHomeContract.Intent.OnSaveClicked -> toggleSaved(intent.coach)

            CoacheeHomeContract.Intent.OnSavedChipClicked ->
                _state.update { it.copy(isShowingSaved = !it.isShowingSaved).filtered() }

            // Location sheet
            CoacheeHomeContract.Intent.OnLocationClicked ->
                _state.update { it.copy(isLocationSheetOpen = true) }

            is CoacheeHomeContract.Intent.OnLocationSelected -> _state.update { s ->
                s.copy(selectedLocation = intent.location, isLocationSheetOpen = false).filtered()
            }

            CoacheeHomeContract.Intent.OnLocationSheetDismissed ->
                _state.update { it.copy(isLocationSheetOpen = false) }

            is CoacheeHomeContract.Intent.OnSessionClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToSession(intent.bookingId))
            }

            is CoacheeHomeContract.Intent.OnBookAgainClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToBookSession(intent.coachId, intent.startsAtEpochMs))
            }

            CoacheeHomeContract.Intent.OnSignUpClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToWelcome)
            }

            CoacheeHomeContract.Intent.OnProfileClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoacheeProfile)
            }
        }
    }

    // Guests have no sessions to ask for. The learner who just signed in does.
    private fun followSessions() {
        viewModelScope.launch {
            session.userIdAs(UserRole.COACHEE).collectLatest { userId ->
                val saved = bookingRepository.savedUpcoming(asCoach = false).firstOrNull()
                _state.update {
                    it.copy(
                        nextSession = saved,
                        sessionsFailed = false,
                        progress = null,
                        sessionsToRepeat = emptyList(),
                        prepaid = emptyMap()
                    )
                }
                if (userId == null) return@collectLatest
                launch {
                    // Nothing depends on it, so a failure isn't shown.
                    bookingRepository.progress(asCoach = false).collect { result ->
                        result.onSuccess { progress -> _state.update { it.copy(progress = progress.takeIf { it.sessions > 0 }) } }
                    }
                }
                // Again whenever the last one that was booked is over or cancelled.
                var isLastLoaded = false
                bookingRepository.upcoming(asCoach = false).collect { result ->
                    // Without one from earlier, only the sessions tab says so, with a way to try again.
                    result
                        .onSuccess { sessions ->
                            _state.update {
                                it.copy(
                                    nextSession = sessions.firstOrNull(),
                                    sessionsFailed = false,
                                    // By the time nothing is booked again, another one is the last.
                                    sessionsToRepeat = it.sessionsToRepeat.takeIf { sessions.isEmpty() }.orEmpty()
                                )
                            }
                            if (sessions.isEmpty()) loadPrepaid()
                            isLastLoaded = sessions.isEmpty() && (isLastLoaded || loadLastSession())
                        }
                        .onFailure { _state.update { it.copy(sessionsFailed = true) } }
                }
            }
        }
    }

    /** Every time, because a coach often notes new ones right after the last session. */
    private suspend fun loadPrepaid() {
        runCatching { bookingRepository.getPrepaidSessions() }
            .onSuccess { prepaid -> _state.update { it.copy(prepaid = prepaid) } }
    }

    /** Gives whether it worked. Nothing depends on it, so a failure isn't shown. */
    private suspend fun loadLastSession(): Boolean = runCatching { bookingRepository.getPast(asCoach = false, offset = 0) }
        .onSuccess { page -> _state.update { it.copy(sessionsToRepeat = page.items.toRepeat(Clock.System.now())) } }
        .isSuccess

    private fun loadHome() {
        viewModelScope.launch { savedCoachRepository.tryRefresh() }
        // Only the greeting and photo depend on it, so a failure isn't shown here.
        viewModelScope.launch {
            try {
                profileRepository.ensureLoaded()
            } catch (@Suppress("SwallowedException") e: AccountDataException) {
                // Tried again on the next refresh or when the profile is opened.
            }
        }
        loadCoaches()
    }

    private fun loadCoaches() {
        coachesJob?.cancel()
        _state.update { it.copy(isLoading = it.allCoaches.isEmpty(), error = null) }
        coachesJob = viewModelScope.launch {
            try {
                coroutineScope {
                    val categories = async { coachRepository.getCategories() }
                    val coaches = async { coachRepository.getRankedCoaches(categoryId = null) }
                    showCoaches(categories.await(), coaches.await())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load coaches") }
            }
        }
    }

    private fun showCoaches(categories: List<Category>, coaches: List<Coach>, isSaved: Boolean = false) {
        val locations = coaches.inPersonLocations()
        _state.update { s ->
            val selected = s.selectedLocation?.takeIf { name -> locations.any { it.name.equals(name, ignoreCase = true) } }
            s.copy(
                isLoading = false,
                locations = locations,
                selectedLocation = selected,
                categories = categories,
                allCoaches = coaches,
                isSaved = isSaved
            ).filtered()
        }
    }

    private fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        val isBlank = query.isBlank()
        _state.update {
            it.copy(
                searchQuery = query,
                isSearching = !isBlank,
                searchFailed = false,
                searchResults = if (isBlank) emptyList() else it.searchResults
            )
        }
        if (isBlank) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            try {
                val results = coachRepository.searchCoaches(query.trim())
                _state.update { it.copy(searchResults = results, isSearching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                _state.update { it.copy(searchResults = emptyList(), isSearching = false, searchFailed = true) }
            }
        }
    }

    private fun toggleSaved(coach: Coach) {
        viewModelScope.launch {
            if (session.account == null) {
                _effect.emit(CoacheeHomeContract.Effect.ShowSnackbar("Sign in to save coaches"))
                _effect.emit(CoacheeHomeContract.Effect.NavigateToWelcome)
                return@launch
            }
            savedCoachRepository.trySetSaved(coach, isSaved = coach.id !in _state.value.savedIds)
        }
    }

    /** With the coaches that match the filters and the place, among all or the saved ones. */
    private fun CoacheeHomeContract.State.filtered() = copy(
        filteredCoaches = (if (isShowingSaved) savedCoaches else allCoaches)
            .reachableFrom(selectedLocation)
            .applyFilters(filters, nextFree)
    )
}

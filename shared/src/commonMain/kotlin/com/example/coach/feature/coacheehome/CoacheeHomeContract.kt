package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Booking
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.Progress
import com.example.coach.core.model.QueryThread
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Coachee Home Screen (learner-side discovery).
 */
interface CoacheeHomeContract {

    data class MyCoach(val id: String, val name: String, val photoUrl: String?) {
        val firstName: String get() = name.trim().substringBefore(' ')
    }

    data class State(
        /** Blank for a guest, and until the profile has loaded or been given a name. */
        val userName: String = "",
        val photoRef: String? = null,
        val isGuest: Boolean = false,
        // Category browsing
        val categories: List<Category> = emptyList(),
        // Search
        val searchQuery: String = "",
        val searchResults: List<Coach> = emptyList(),
        val isSearching: Boolean = false,
        val searchFailed: Boolean = false,
        /** [allCoaches] are only the few this phone kept from earlier. */
        val isSaved: Boolean = false,

        // Loading / error
        val isLoading: Boolean = false,
        /** Why the newest coaches aren't there. Ones from earlier may be. */
        val error: String? = null,
        // Discovery grid
        val allCoaches: List<Coach> = emptyList(),
        val filteredCoaches: List<Coach> = emptyList(),
        val savedCoaches: List<Coach> = emptyList(),
        /** When each coach can be booked next, by their id. Empty until it has loaded. */
        val nextFree: Map<String, NextFree> = emptyMap(),
        val isNextFreeLoaded: Boolean = false,
        /** Whether the grid has only the saved coaches, filtered like the others. */
        val isShowingSaved: Boolean = false,
        val filters: CoachFilters = CoachFilters(),
        // Sheet visibility
        /** What the sheet with the filters shows first, null while it is closed. */
        val openFilterSection: FilterSection? = null,
        val isLocationSheetOpen: Boolean = false,
        // Location picker: where the loaded coaches teach in person; null means anywhere
        val locations: List<CoachLocation> = emptyList(),
        val selectedLocation: String? = null,
        /** The learner's next session, if they have one. */
        val nextSession: Booking? = null,
        /** The newest version of it couldn't be loaded. */
        val sessionsFailed: Boolean = false,
        /** Their latest ones that weren't long ago. Only loaded while they have no next one. */
        val sessionsToRepeat: List<Booking> = emptyList(),
        /** What they have paid for in advance, by the coach's id. Loaded along with [sessionsToRepeat]. */
        val prepaid: Map<String, Int> = emptyMap(),
        /** Null until it has loaded, and before the first session. */
        val progress: Progress? = null,
        /** Everyone the learner has a conversation with, latest first. */
        val threads: List<QueryThread> = emptyList()
    ) {
        val savedIds: Set<String> get() = savedCoaches.mapTo(mutableSetOf()) { it.id }

        /** What to offer another session like, once nothing is booked: the latest one whose coach has a free time. */
        val sessionToRepeat: Booking?
            get() = sessionsToRepeat.takeIf { nextSession == null }?.firstOrNull { !isNextFreeLoaded || it.coachId in nextFree }

        /** For booking again with one tap. A chat has no photo, so it comes from the list. */
        val myCoaches: List<MyCoach>
            get() = threads
                .filterNot { it.accountDeleted }
                .distinctBy { it.coachId }
                .map { thread ->
                    MyCoach(
                        id = thread.coachId,
                        name = thread.coachName,
                        photoUrl = allCoaches.firstOrNull { it.id == thread.coachId }?.photoUrl
                    )
                }

        val greeting: String
            get() = if (userName.isBlank()) "Hey there!" else "Hey, ${userName.trim()}!"

        val headline: String
            get() {
                val firstName = userName.trim().substringBefore(' ')
                return if (firstName.isEmpty()) {
                    "What are you looking to level up on?"
                } else {
                    "$firstName, what’re you looking to level up on?"
                }
            }
    }

    sealed interface Intent {
        // Existing
        data class OnSearchQueryChanged(val query: String) : Intent
        data object OnSearchRetried : Intent
        data class OnCategoryClicked(val categoryId: String) : Intent
        data class OnCoachClicked(val coachId: String) : Intent
        data object OnGalleryClicked : Intent
        data object Refresh : Intent

        // Filter / sort
        data class OnFilterChipClicked(val section: FilterSection) : Intent
        data object OnFilterSheetDismissed : Intent
        data class OnFiltersApplied(val filters: CoachFilters) : Intent

        data class OnSaveClicked(val coach: Coach) : Intent
        data object OnSavedChipClicked : Intent

        // Location
        data object OnLocationClicked : Intent
        data class OnLocationSelected(val location: String?) : Intent
        data object OnLocationSheetDismissed : Intent

        data class OnSessionClicked(val bookingId: String) : Intent

        /** @param startsAtEpochMs The time to book, null to pick one. */
        data class OnBookAgainClicked(val coachId: String, val startsAtEpochMs: Long?) : Intent
        data object OnSignUpClicked : Intent
        data object OnProfileClicked : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(val message: String, val type: CoachSnackbarType = CoachSnackbarType.Info) : Effect
        data object NavigateToCoacheeProfile : Effect
        data class NavigateToCoachList(val categoryId: String) : Effect
        data class NavigateToCoachDetail(val coachId: String) : Effect
        data object NavigateToGallery : Effect
        data class NavigateToSession(val bookingId: String) : Effect
        data class NavigateToBookSession(val coachId: String, val startsAtEpochMs: Long?) : Effect
        data object NavigateToWelcome : Effect
    }
}

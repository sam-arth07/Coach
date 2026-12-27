package com.example.coach.feature.coacheehome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.WifiOff
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.model.NextFree
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachShimmerBox
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.NextSessionCard
import com.example.coach.feature.booking.currentMinute
import com.example.coach.feature.home.LoadFailedCard
import com.example.coach.feature.home.ProgressCard
import com.example.coach.feature.home.nudge
import com.example.coach.feature.practice.PracticeCard
import com.example.coach.feature.practice.PracticeCardContract
import kotlinx.datetime.TimeZone

@Composable
fun CoacheeHomeScreen(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit,
    afterSession: @Composable (Modifier) -> Unit = {},
    practice: PracticeCardContract.State = PracticeCardContract.State(),
    onPracticeIntent: (PracticeCardContract.Intent) -> Unit = {}
) {
    CoachBaseScreen { padding ->
        // Sheets must live inside the CoachBaseScreen content block so they
        // inherit the CoachTheme CompositionLocals provided by CoachBaseScreen.
        state.openFilterSection?.let { section ->
            FilterSortSheet(
                current = state.filters,
                openAt = section,
                categories = state.categories,
                onApply = { onIntent(CoacheeHomeContract.Intent.OnFiltersApplied(it)) },
                onDismiss = { onIntent(CoacheeHomeContract.Intent.OnFilterSheetDismissed) }
            )
        }

        if (state.isLocationSheetOpen) {
            LocationPickerSheet(
                locations = state.locations,
                selectedLocation = state.selectedLocation,
                onSelect = { onIntent(CoacheeHomeContract.Intent.OnLocationSelected(it)) },
                onDismiss = { onIntent(CoacheeHomeContract.Intent.OnLocationSheetDismissed) }
            )
        }

        // Lazy, because it ends with every coach there is.
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            item { HomeTop(state = state, onIntent = onIntent) }
            if (state.searchQuery.isNotBlank()) {
                searchResults(state = state, onIntent = onIntent)
            } else {
                item { afterSession(Modifier.padding(bottom = CoachTheme.spacing.medium)) }
                if (practice.items.isNotEmpty()) {
                    item {
                        PracticeCard(practice, onPracticeIntent, Modifier.padding(bottom = CoachTheme.spacing.large))
                    }
                }
                item { BrowseTop(state = state, onIntent = onIntent) }
                discoveryGrid(state = state, onIntent = onIntent)
            }
        }
    }
}

/** What stays above both the coaches and the search results. */
@Composable
private fun HomeTop(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Header: avatar + greeting + location
        DiscoveryHeader(
            greeting = state.greeting,
            userName = state.userName,
            photoRef = state.photoRef,
            isGuest = state.isGuest,
            selectedLocation = state.selectedLocation,
            onGalleryClick = { onIntent(CoacheeHomeContract.Intent.OnGalleryClicked) },
            onLocationClick = { onIntent(CoacheeHomeContract.Intent.OnLocationClicked) },
            onProfileClick = { onIntent(CoacheeHomeContract.Intent.OnProfileClicked) }
        )

        Spacer(Modifier.height(CoachTheme.spacing.medium))

        if (state.searchQuery.isBlank()) {
            TopCard(state = state, onIntent = onIntent)
        }

        // Search bar
        CoachTextField(
            value = state.searchQuery,
            onValueChange = { onIntent(CoacheeHomeContract.Intent.OnSearchQueryChanged(it)) },
            placeholder = "What do you want to learn?",
            leadingIcon = {
                Icon(
                    imageVector = Lucide.Search,
                    contentDescription = "Search",
                    tint = CoachTheme.colors.textSecondary
                )
            }
        )

        Spacer(Modifier.height(CoachTheme.spacing.large))
    }
}

// ---------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------

@Composable
private fun DiscoveryHeader(
    greeting: String,
    userName: String,
    photoRef: String?,
    isGuest: Boolean,
    selectedLocation: String?,
    onGalleryClick: () -> Unit,
    onLocationClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Guests have no profile to open, so the avatar is inert for them.
        CoachProfileAvatar(
            photoRef = photoRef,
            name = if (isGuest) "G" else userName.ifBlank { "?" },
            size = 40.dp,
            modifier = if (isGuest) Modifier else Modifier.clickable(onClick = onProfileClick)
        )

        Spacer(Modifier.width(CoachTheme.spacing.medium))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Row(
                modifier = Modifier.clickable(onClick = onLocationClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Lucide.MapPin,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
                Text(
                    text = selectedLocation ?: ANYWHERE,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = "Change location",
                    modifier = Modifier.size(14.dp),
                    tint = CoachTheme.colors.textSecondary
                )
            }
        }

        if (BuildInfo.isDebug) {
            IconButton(onClick = onGalleryClick) {
                Icon(
                    imageVector = Lucide.Wrench,
                    contentDescription = "Component gallery",
                    tint = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Search results
// ---------------------------------------------------------------------------

private fun LazyListScope.searchResults(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    if (state.isSearching || state.searchFailed || state.searchResults.isEmpty()) {
        item { NoSearchResults(state = state, onIntent = onIntent) }
        return
    }
    val savedIds = state.savedIds
    items(state.searchResults, key = { it.id }) { coach ->
        CoachListItem(
            coach = coach,
            isSaved = coach.id in savedIds,
            nextFreeEpochMs = state.nextFree[coach.id]?.startsAtEpochMs,
            onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(coach.id)) },
            onSaveClick = { onIntent(CoacheeHomeContract.Intent.OnSaveClicked(coach)) },
            modifier = Modifier.padding(bottom = CoachTheme.spacing.small)
        )
    }
}

/** While searching, and when that failed or found no one. */
@Composable
private fun NoSearchResults(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        if (state.isSearching) {
            repeat(3) {
                CoachShimmerBox(
                    isLoading = true,
                    modifier = Modifier.fillMaxWidth().height(80.dp)
                ) {}
            }
        } else if (state.searchFailed) {
            CoachEmptyState(
                icon = Lucide.WifiOff,
                title = "Couldn't search for coaches",
                message = "Check your connection and try again.",
                modifier = Modifier.fillMaxWidth(),
                actionLabel = "Try again",
                onAction = { onIntent(CoacheeHomeContract.Intent.OnSearchRetried) }
            )
        } else {
            Spacer(Modifier.height(CoachTheme.spacing.large))
            Text(
                text = "No coaches found for \"${state.searchQuery}\"",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Browse content
// ---------------------------------------------------------------------------

/** Everything between the search bar and the coaches. */
@Composable
private fun BrowseTop(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        state.progress?.let { progress ->
            val now by currentMinute()
            ProgressCard(
                progress = progress,
                isCoachView = false,
                nudge = progress.nudge(state.nextSession?.startsAtEpochMs, now, TimeZone.currentSystemDefault())
            )
            Spacer(Modifier.height(CoachTheme.spacing.large))
        }

        if (state.myCoaches.isNotEmpty()) {
            MyCoaches(
                coaches = state.myCoaches,
                onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(it)) }
            )
            Spacer(Modifier.height(CoachTheme.spacing.large))
        }

        // Personalised section headline
        Text(
            text = state.headline,
            style = CoachTheme.typography.headlineMedium,
            color = CoachTheme.colors.textPrimary
        )

        Spacer(Modifier.height(CoachTheme.spacing.medium))

        // Categories
        if (state.isLoading) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                items(4) {
                    CoachShimmerBox(
                        isLoading = true,
                        modifier = Modifier.size(88.dp)
                    ) {}
                }
            }
        } else {
            CategoryRow(categories = state.categories, onIntent = onIntent)
        }

        Spacer(Modifier.height(CoachTheme.spacing.large))

        // "All coaches · N" section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.isShowingSaved) "Saved coaches" else "All coaches",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            // Until they have loaded, how many there are isn't known.
            if (state.isShowingSaved || (state.allCoaches.isNotEmpty() && !state.isSaved)) {
                Text(
                    text = "${state.filteredCoaches.size}",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(CoachTheme.spacing.small))

        // Filter chip row
        FilterChipRow(state = state, onIntent = onIntent)

        Spacer(Modifier.height(CoachTheme.spacing.medium))
    }
}

@Composable
private fun NoCoaches(state: CoacheeHomeContract.State, modifier: Modifier = Modifier) {
    val (title, message) = when {
        state.isShowingSaved && state.savedCoaches.isEmpty() ->
            "No saved coaches" to "Tap the heart on a coach to keep them here."
        // With no coaches at all, changing the filters can't help.
        !state.isShowingSaved && state.allCoaches.isEmpty() -> "No coaches yet" to "Check back soon!"
        !state.isShowingSaved && state.isSaved ->
            "No match so far" to "Not all coaches have loaded yet. Your filters stay until they have."
        else -> "No coaches match your filters" to "Try adjusting your location or filters"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = CoachTheme.spacing.extraLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        Text(text = title, style = CoachTheme.typography.titleMedium, color = CoachTheme.colors.textPrimary)
        Text(text = message, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
    }
}

// ---------------------------------------------------------------------------
// What matters now
// ---------------------------------------------------------------------------

/** The learner's next session, a way to book it, or what a guest gets by signing up. */
@Composable
private fun TopCard(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    val nextSession = state.nextSession
    val sessionToRepeat = state.sessionToRepeat
    if (nextSession != null) {
        NextSessionCard(
            booking = nextSession,
            isCoachView = false,
            onClick = { onIntent(CoacheeHomeContract.Intent.OnSessionClicked(nextSession.id)) },
            modifier = Modifier.padding(bottom = CoachTheme.spacing.medium),
            isOutOfDate = state.sessionsFailed
        )
    } else if (sessionToRepeat != null) {
        BookAgainCard(
            last = sessionToRepeat,
            onBook = { time -> onIntent(CoacheeHomeContract.Intent.OnBookAgainClicked(sessionToRepeat.coachId, time)) },
            modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
        )
    } else if (state.isGuest) {
        SignUpCard(
            onClick = { onIntent(CoacheeHomeContract.Intent.OnSignUpClicked) },
            modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
        )
    }
}

@Composable
private fun SignUpCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Text(
                text = "Found someone you like?",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "Sign up with your phone number to message coaches and book sessions.",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            CoachButton(text = "Sign up", onClick = onClick, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MyCoaches(
    coaches: List<CoacheeHomeContract.MyCoach>,
    onClick: (coachId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        Text(
            text = "Your coaches",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            items(coaches, key = { it.id }) { coach ->
                Column(
                    modifier = Modifier
                        .width(72.dp)
                        .clip(CoachTheme.shapes.medium)
                        .clickable { onClick(coach.id) }
                        .padding(vertical = CoachTheme.spacing.extraSmall),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
                ) {
                    CoachProfileAvatar(photoRef = coach.photoUrl, name = coach.name, size = 56.dp)
                    Text(
                        text = coach.firstName,
                        style = CoachTheme.typography.labelSmall,
                        color = CoachTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Categories (horizontal row)
// ---------------------------------------------------------------------------

@Composable
private fun CategoryRow(
    categories: List<Category>,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        items(categories, key = { it.id }) { category ->
            CoachCard(variant = CoachCardVariant.Filled) {
                Column(
                    modifier = Modifier
                        .clickable { onIntent(CoacheeHomeContract.Intent.OnCategoryClicked(category.id)) }
                        .padding(
                            horizontal = CoachTheme.spacing.medium,
                            vertical = CoachTheme.spacing.small
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
                ) {
                    Icon(
                        imageVector = categoryIcon(category.id),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = CoachTheme.colors.brandPrimary
                    )
                    Text(
                        text = category.name,
                        style = CoachTheme.typography.labelMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Filter chip row
// ---------------------------------------------------------------------------

@Composable
private fun FilterChipRow(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    val open = { section: FilterSection -> onIntent(CoacheeHomeContract.Intent.OnFilterChipClicked(section)) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        item {
            CoachFilterChip(
                label = if (state.filters.activeCount > 0) {
                    "Filter & Sort · ${state.filters.activeCount}"
                } else {
                    "Filter & Sort"
                },
                selected = state.filters.activeCount > 0,
                onClick = { open(FilterSection.SORT_BY) },
                leadingIcon = Lucide.SlidersHorizontal
            )
        }
        if (state.nextFree.isNotEmpty()) {
            item {
                CoachFilterChip(
                    label = "Free soonest",
                    selected = state.filters.sort == SortOption.SOONEST_FREE,
                    onClick = { onIntent(CoacheeHomeContract.Intent.OnFiltersApplied(state.filters.toggleSoonestFree())) },
                    leadingIcon = Lucide.CalendarClock
                )
            }
        }
        if (state.savedCoaches.isNotEmpty() || state.isShowingSaved) {
            item {
                CoachFilterChip(
                    label = "Saved · ${state.savedCoaches.size}",
                    selected = state.isShowingSaved,
                    onClick = { onIntent(CoacheeHomeContract.Intent.OnSavedChipClicked) },
                    leadingIcon = Lucide.Heart
                )
            }
        }
        item {
            CoachFilterChip(
                label = "Category",
                selected = state.filters.categoryIds.isNotEmpty(),
                onClick = { open(FilterSection.CATEGORY) }
            )
        }
        item {
            CoachFilterChip(
                label = "When",
                selected = state.filters.freeAt.isNotEmpty(),
                onClick = { open(FilterSection.WHEN) }
            )
        }
        item {
            CoachFilterChip(
                label = "Delivery",
                selected = state.filters.deliveryModes.isNotEmpty(),
                onClick = { open(FilterSection.DELIVERY) }
            )
        }
        item {
            CoachFilterChip(
                label = "Audience",
                selected = state.filters.audienceTypes.isNotEmpty(),
                onClick = { open(FilterSection.AUDIENCE) }
            )
        }
        item {
            CoachFilterChip(
                label = "Batch",
                selected = state.filters.batchTypes.isNotEmpty(),
                onClick = { open(FilterSection.BATCH) }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Discovery grid
// ---------------------------------------------------------------------------

private fun LazyListScope.discoveryGrid(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    if (state.error != null) {
        // Only the coaches need it, so the rest of the screen stays.
        item {
            LoadFailedCard(
                title = "Couldn't load the latest coaches",
                message = state.error,
                onRetry = { onIntent(CoacheeHomeContract.Intent.Refresh) },
                modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
            )
        }
    }
    when {
        state.isLoading -> items(2) { LoadingRow(Modifier.padding(bottom = CoachTheme.spacing.medium)) }

        // The error above says why there are none.
        state.error != null && state.allCoaches.isEmpty() && !state.isShowingSaved -> Unit

        state.filteredCoaches.isEmpty() -> item { NoCoaches(state) }

        else -> {
            val savedIds = state.savedIds
            items(state.filteredCoaches.chunked(2)) { coaches ->
                CoachRow(
                    coaches = coaches,
                    savedIds = savedIds,
                    nextFree = state.nextFree,
                    onIntent = onIntent,
                    modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
                )
            }
        }
    }
}

@Composable
private fun LoadingRow(modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
        repeat(2) {
            CoachShimmerBox(
                isLoading = true,
                modifier = Modifier.weight(1f).height(220.dp)
            ) {}
        }
    }
}

@Composable
private fun CoachRow(
    coaches: List<Coach>,
    savedIds: Set<String>,
    nextFree: Map<String, NextFree>,
    onIntent: (CoacheeHomeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
        coaches.forEach { coach ->
            DiscoveryCoachCard(
                coach = coach,
                isSaved = coach.id in savedIds,
                nextFreeEpochMs = nextFree[coach.id]?.startsAtEpochMs,
                onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(coach.id)) },
                onSaveClick = { onIntent(CoacheeHomeContract.Intent.OnSaveClicked(coach)) },
                modifier = Modifier.weight(1f)
            )
        }
        // Fill the empty slot when the last row has one coach
        if (coaches.size == 1) {
            Spacer(Modifier.weight(1f))
        }
    }
}

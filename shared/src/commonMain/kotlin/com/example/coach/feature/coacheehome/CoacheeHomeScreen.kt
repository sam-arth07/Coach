package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.WifiOff
import com.composables.icons.lucide.Wrench
import com.composables.icons.lucide.X
import com.example.coach.BuildInfo
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachBadge
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachShimmerBox
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoacheeHomeScreen(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    CoachBaseScreen(
        error = state.error,
        onRetry = { onIntent(CoacheeHomeContract.Intent.Refresh) }
    ) { padding ->
        // Sheets must live inside the CoachBaseScreen content block so they
        // inherit the CoachTheme CompositionLocals provided by CoachBaseScreen.
        if (state.isFilterSheetOpen) {
            FilterSortSheet(
                current = state.filters,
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
        ) {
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

            if (state.searchQuery.isNotBlank()) {
                SearchResults(state = state, onIntent = onIntent)
            } else {
                BrowseContent(state = state, onIntent = onIntent)
            }
        }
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

@Composable
private fun SearchResults(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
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
        } else if (state.searchResults.isEmpty()) {
            Spacer(Modifier.height(CoachTheme.spacing.large))
            Text(
                text = "No coaches found for \"${state.searchQuery}\"",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            state.searchResults.forEach { coach ->
                CoachListItem(
                    coach = coach,
                    onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(coach.id)) }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Browse content
// ---------------------------------------------------------------------------

@Composable
private fun BrowseContent(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    // Quick actions: "Become a Coach" + "Queries"
    QuickActionsRow(state = state, onIntent = onIntent)

    Spacer(Modifier.height(CoachTheme.spacing.medium))

    // Dismissible promo banner
    if (!state.promoBannerDismissed) {
        PromoBanner(onDismiss = { onIntent(CoacheeHomeContract.Intent.OnPromoBannerDismissed) })
        Spacer(Modifier.height(CoachTheme.spacing.medium))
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
            text = "All coaches",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${state.filteredCoaches.size}",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }

    Spacer(Modifier.height(CoachTheme.spacing.small))

    // Filter chip row
    FilterChipRow(state = state, onIntent = onIntent)

    Spacer(Modifier.height(CoachTheme.spacing.medium))

    // Discovery grid (chunked rows to avoid nested scroll conflict)
    if (state.isLoading) {
        Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
                    repeat(2) {
                        CoachShimmerBox(
                            isLoading = true,
                            modifier = Modifier.weight(1f).height(220.dp)
                        ) {}
                    }
                }
            }
        }
    } else if (state.filteredCoaches.isEmpty()) {
        // With no coaches at all, changing the filters can't help.
        val noCoachesAtAll = state.allCoaches.isEmpty()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = CoachTheme.spacing.extraLarge),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (noCoachesAtAll) "No coaches yet" else "No coaches match your filters",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Spacer(Modifier.height(CoachTheme.spacing.small))
            Text(
                text = if (noCoachesAtAll) "Check back soon!" else "Try adjusting your location or filters",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
    } else {
        CoachDiscoveryGrid(coaches = state.filteredCoaches, onIntent = onIntent)
    }

    Spacer(Modifier.height(CoachTheme.spacing.large))
}

// ---------------------------------------------------------------------------
// Quick actions
// ---------------------------------------------------------------------------

@Composable
private fun QuickActionsRow(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        QuickActionCard(
            label = "Become a Coach",
            icon = {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = CoachTheme.colors.brandPrimary
                )
            },
            badge = null,
            onClick = { onIntent(CoacheeHomeContract.Intent.OnBecomeCoachClicked) },
            modifier = Modifier.weight(1f)
        )
        QuickActionCard(
            label = "Queries",
            icon = {
                Box {
                    Icon(
                        imageVector = Lucide.MessageCircle,
                        contentDescription = if (state.unreadQueries) "Unread messages" else null,
                        modifier = Modifier.size(20.dp),
                        tint = CoachTheme.colors.brandPrimary
                    )
                    if (state.unreadQueries) {
                        CoachBadge(
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
            },
            badge = null,
            onClick = { onIntent(CoacheeHomeContract.Intent.OnQueriesClicked) },
            modifier = Modifier.weight(1f)
        )
        if (!state.isGuest) {
            QuickActionCard(
                label = "Sessions",
                icon = {
                    Icon(
                        imageVector = Lucide.CalendarClock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = CoachTheme.colors.brandPrimary
                    )
                },
                badge = null,
                onClick = { onIntent(CoacheeHomeContract.Intent.OnSessionsClicked) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: @Composable () -> Unit,
    badge: @Composable (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCard(
        modifier = modifier,
        variant = CoachCardVariant.Outlined
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .fillMaxWidth()
                .padding(CoachTheme.spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            icon()
            Text(
                text = label,
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Promo banner
// ---------------------------------------------------------------------------

@Composable
private fun PromoBanner(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = CoachTheme.colors.brandPrimary,
                shape = CoachTheme.shapes.extraLarge
            )
            .padding(CoachTheme.spacing.medium)
    ) {
        Column {
            Text(
                text = "LEVEL UP YOUR GAME SKILLS",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textOnPrimary
            )
            Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
            Text(
                text = "Find your coach today",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textOnPrimary.copy(alpha = 0.75f)
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Icon(
                imageVector = Lucide.X,
                contentDescription = "Dismiss",
                tint = CoachTheme.colors.textOnPrimary,
                modifier = Modifier.size(18.dp)
            )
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
    val openSheet = { onIntent(CoacheeHomeContract.Intent.OnFilterChipClicked) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        item {
            CoachFilterChip(
                label = if (state.filters.activeCount > 0) {
                    "Filter & Sort · ${state.filters.activeCount}"
                } else {
                    "Filter & Sort"
                },
                selected = state.filters.activeCount > 0,
                onClick = openSheet,
                leadingIcon = Lucide.SlidersHorizontal
            )
        }
        item {
            CoachFilterChip(
                label = "Category",
                selected = state.filters.categoryIds.isNotEmpty(),
                onClick = openSheet
            )
        }
        item {
            CoachFilterChip(
                label = "Delivery",
                selected = state.filters.deliveryModes.isNotEmpty(),
                onClick = openSheet
            )
        }
        item {
            CoachFilterChip(
                label = "Audience",
                selected = state.filters.audienceTypes.isNotEmpty(),
                onClick = openSheet
            )
        }
        item {
            CoachFilterChip(
                label = "Batch",
                selected = state.filters.batchTypes.isNotEmpty(),
                onClick = openSheet
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Discovery grid
// ---------------------------------------------------------------------------

@Composable
private fun CoachDiscoveryGrid(
    coaches: List<Coach>,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    // Chunked rows (2 per row) to avoid LazyVerticalGrid nested-scroll conflict.
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
        coaches.chunked(2).forEach { rowCoaches ->
            Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
                rowCoaches.forEach { coach ->
                    DiscoveryCoachCard(
                        coach = coach,
                        onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(coach.id)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill empty slot when last row has one coach
                if (rowCoaches.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

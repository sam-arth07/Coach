package com.example.coach.feature.coacheehome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SearchX
import com.composables.icons.lucide.SlidersHorizontal
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachShimmerBox
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachListScreen(
    state: CoachListContract.State,
    onIntent: (CoachListContract.Intent) -> Unit
) {
    CoachBaseScreen(
        error = state.error,
        onRetry = { onIntent(CoachListContract.Intent.Refresh) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = CoachTheme.spacing.small,
                        vertical = CoachTheme.spacing.small
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(CoachListContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                Text(
                    text = state.categoryName.ifBlank { "Coaches" },
                    style = CoachTheme.typography.titleLarge,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                // Results count
                Text(
                    text = "${state.filteredCoaches.size} results",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Filter chip row (replaces delivery tabs)
            ListFilterChipRow(
                state = state,
                onIntent = onIntent
            )

            Spacer(Modifier.height(CoachTheme.spacing.medium))

            when {
                state.isLoading -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                    ) {
                        repeat(4) {
                            CoachShimmerBox(
                                isLoading = true,
                                modifier = Modifier.fillMaxWidth().height(88.dp)
                            ) {}
                        }
                    }
                }

                state.filteredCoaches.isEmpty() -> {
                    if (state.filters.activeCount > 0) {
                        // Filters are active — give the user a way to clear them
                        CoachEmptyState(
                            icon = Lucide.SearchX,
                            title = "No coaches match your filters",
                            message = "Try removing some filters to see more coaches.",
                            actionLabel = "Clear filters",
                            onAction = {
                                onIntent(
                                    CoachListContract.Intent.OnFiltersApplied(CoachFilters())
                                )
                            }
                        )
                    } else {
                        DefaultEmptyState(categoryName = state.categoryName)
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                    ) {
                        items(state.filteredCoaches, key = { it.id }) { coach ->
                            CoachListItem(
                                coach = coach,
                                onClick = {
                                    onIntent(CoachListContract.Intent.OnCoachClicked(coach.id))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter sheet overlay
    if (state.isFilterSheetOpen) {
        FilterSortSheet(
            current = state.filters,
            categories = emptyList(), // category filter not applicable in list context
            onApply = { onIntent(CoachListContract.Intent.OnFiltersApplied(it)) },
            onDismiss = { onIntent(CoachListContract.Intent.OnFilterSheetDismissed) }
        )
    }
}

@Composable
private fun ListFilterChipRow(
    state: CoachListContract.State,
    onIntent: (CoachListContract.Intent) -> Unit
) {
    val openSheet = { onIntent(CoachListContract.Intent.OnFilterChipClicked) }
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

@Composable
private fun DefaultEmptyState(categoryName: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(CoachTheme.spacing.large),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Lucide.SearchX,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.height(CoachTheme.spacing.medium))
        Text(
            text = "No coaches here yet",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        Text(
            text = if (categoryName.isBlank()) {
                "Check back soon — new coaches join every week."
            } else {
                "No $categoryName coaches here yet. Check back soon!"
            },
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }
}

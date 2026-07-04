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
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachCardVariant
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
        ) {
            Header(
                greetingName = state.greetingName,
                isGuest = state.isGuest,
                onGalleryClick = { onIntent(CoacheeHomeContract.Intent.OnGalleryClicked) }
            )

            Spacer(Modifier.height(CoachTheme.spacing.medium))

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

@Composable
private fun Header(
    greetingName: String,
    isGuest: Boolean,
    onGalleryClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isGuest) "Hi there 👋" else "Hi, $greetingName 👋",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "What will you learn today?",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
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
        InitialsAvatar(name = if (isGuest) "G" else greetingName, size = 40.dp)
    }
}

@Composable
private fun SearchResults(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        if (state.isSearching) {
            repeat(3) {
                CoachShimmerBox(isLoading = true, modifier = Modifier.fillMaxWidth().height(80.dp)) {}
            }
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

@Composable
private fun BrowseContent(
    state: CoacheeHomeContract.State,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    Text(
        text = "Categories",
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary
    )
    Spacer(Modifier.height(CoachTheme.spacing.small))

    if (state.isLoading) {
        Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                    CoachShimmerBox(isLoading = true, modifier = Modifier.weight(1f).height(88.dp)) {}
                    CoachShimmerBox(isLoading = true, modifier = Modifier.weight(1f).height(88.dp)) {}
                }
            }
        }
    } else {
        CategoryGrid(categories = state.categories, onIntent = onIntent)
    }

    Spacer(Modifier.height(CoachTheme.spacing.large))

    Text(
        text = "Featured coaches",
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary
    )
    Spacer(Modifier.height(CoachTheme.spacing.small))

    if (state.isLoading) {
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            repeat(2) {
                CoachShimmerBox(isLoading = true, modifier = Modifier.width(200.dp).height(120.dp)) {}
            }
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            items(state.featuredCoaches, key = { it.id }) { coach ->
                FeaturedCoachCard(
                    coach = coach,
                    onClick = { onIntent(CoacheeHomeContract.Intent.OnCoachClicked(coach.id)) }
                )
            }
        }
    }

    Spacer(Modifier.height(CoachTheme.spacing.large))
}

@Composable
private fun CategoryGrid(
    categories: List<Category>,
    onIntent: (CoacheeHomeContract.Intent) -> Unit
) {
    // Two cards per row; plain Column because the whole screen already scrolls.
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        categories.chunked(2).forEach { rowCategories ->
            Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                rowCategories.forEach { category ->
                    CategoryCard(
                        category = category,
                        modifier = Modifier.weight(1f),
                        onClick = { onIntent(CoacheeHomeContract.Intent.OnCategoryClicked(category.id)) }
                    )
                }
                if (rowCategories.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCard(modifier = modifier, variant = CoachCardVariant.Filled) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .fillMaxWidth()
                .padding(CoachTheme.spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = categoryIcon(category.id),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = CoachTheme.colors.brandPrimary
            )
            Spacer(Modifier.height(CoachTheme.spacing.small))
            Text(
                text = category.name,
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textPrimary
            )
        }
    }
}

@Composable
private fun FeaturedCoachCard(
    coach: Coach,
    onClick: () -> Unit
) {
    CoachCard(variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .width(200.dp)
                .padding(CoachTheme.spacing.medium)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = coach.name, size = 40.dp)
                Spacer(Modifier.width(CoachTheme.spacing.small))
                Column {
                    Text(
                        text = coach.name,
                        style = CoachTheme.typography.labelMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                    coach.subcategory?.let {
                        Text(
                            text = it,
                            style = CoachTheme.typography.labelSmall,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(CoachTheme.spacing.small))
            Text(
                text = "${coach.experienceYears} yrs · ₹${coach.pricePerSession}/session",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

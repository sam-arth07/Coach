package com.example.coach.feature.learner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Users
import com.example.coach.core.model.ListedLearner
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSearchField
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.SecondaryText
import com.example.coach.feature.booking.currentMinute
import kotlinx.datetime.TimeZone

@Composable
fun LearnersScreen(
    state: LearnersContract.State,
    onIntent: (LearnersContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(LearnersContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(title = "My coachees", onBack = { onIntent(LearnersContract.Intent.OnBackClicked) })
        }
    ) { padding ->
        val learners = state.learners ?: return@CoachBaseScreen
        if (learners.isEmpty() && !state.canSearch) {
            CoachEmptyState(
                modifier = Modifier.fillMaxSize(),
                icon = Lucide.Users,
                title = "No coachees yet",
                message = "Everyone who books a session with you will appear here."
            )
            return@CoachBaseScreen
        }
        val now by currentMinute()
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.canSearch) {
                CoachSearchField(
                    query = state.query,
                    onQueryChange = { onIntent(LearnersContract.Intent.OnQueryChanged(it)) },
                    placeholder = "Search by name",
                    modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
                )
            }
            if (learners.isEmpty()) SecondaryText("Nobody with that name")
            LazyColumn(
                modifier = Modifier.weight(1f).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
            ) {
                items(learners, key = { it.threadId }) { learner -> LearnerCard(learner, now, onIntent) }
                if (state.hasMore) {
                    item {
                        CoachButton(
                            text = "Show more",
                            onClick = { onIntent(LearnersContract.Intent.OnShowMoreClicked) },
                            variant = CoachButtonVariant.Text,
                            loading = state.isLoadingMore,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnerCard(learner: ListedLearner, nowEpochMs: Long, onIntent: (LearnersContract.Intent) -> Unit) {
    val name = learner.name.ifBlank { "Coachee" }
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open your notes") { onIntent(LearnersContract.Intent.OnLearnerClicked(learner)) }
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            CoachProfileAvatar(photoRef = learner.photoRef, name = name, size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = CoachTheme.typography.titleMedium, color = CoachTheme.colors.textPrimary)
                SecondaryText(learner.sessionLabel(nowEpochMs, TimeZone.currentSystemDefault()))
                learner.unpaidLabel()?.let { SecondaryText(it) }
                if (learner.prepaidSessions > 0) SecondaryText(prepaidLabel(learner.prepaidSessions))
                practiceLabel(learner.tasksToDo, learner.tasksDone)?.let { SecondaryText(it) }
                val about = learner.note.ifBlank { learner.goalLabel().orEmpty() }
                if (about.isNotEmpty()) {
                    Text(
                        text = about,
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (learner.isAway(nowEpochMs)) {
                    CoachInlineButton(
                        text = "Ask them back",
                        onClick = { onIntent(LearnersContract.Intent.OnAskBackClicked(learner)) }
                    )
                }
            }
            if (!learner.accountDeleted) {
                IconButton(onClick = { onIntent(LearnersContract.Intent.OnChatClicked(learner)) }) {
                    Icon(
                        imageVector = Lucide.MessageSquare,
                        contentDescription = "Chat with $name",
                        tint = CoachTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

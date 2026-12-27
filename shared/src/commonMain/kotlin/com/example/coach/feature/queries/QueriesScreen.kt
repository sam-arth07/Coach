package com.example.coach.feature.queries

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.otherName
import com.example.coach.core.push.NotificationsOffCard
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachErrorScreen
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSearchField
import com.example.coach.designsystem.components.CoachShimmerBox
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.OutOfDateText
import com.example.coach.feature.booking.currentMinute
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

// ── Public screen ────────────────────────────────────────────────────────────

@Composable
fun QueriesScreen(
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent) -> Unit,
    isTab: Boolean
) {
    // Kept here, so that closing a chat leads back to the same place in the list.
    val listState = rememberLazyListState()
    val thread = state.selectedThread
    if (thread == null) {
        ThreadList(state = state, onIntent = onIntent, isTab = isTab, listState = listState)
    } else {
        ChatScreen(thread = thread, state = state, onIntent = onIntent)
    }
}

@Composable
private fun ThreadList(
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent) -> Unit,
    isTab: Boolean,
    listState: LazyListState
) {
    val nowMs by currentMinute()

    CoachBaseScreen(
        topBar = {
            CoachTopBar(
                title = "Chats",
                onBack = { onIntent(QueriesContract.Intent.OnBackClicked) }.takeUnless { isTab }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            NotificationsOffCard(Modifier.padding(bottom = CoachTheme.spacing.small))
            if (state.canSearch) {
                CoachSearchField(
                    query = state.query,
                    onQueryChange = { onIntent(QueriesContract.Intent.OnQueryChanged(it)) },
                    placeholder = "Search by name",
                    modifier = Modifier.padding(bottom = CoachTheme.spacing.medium)
                )
            }
            // Not in the list, which keeps its first chat on top when something is added above it.
            if (state.isOutOfDate) OutOfDateText(Modifier.padding(bottom = CoachTheme.spacing.small))
            // Thread list / loading / empty state
            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading -> ThreadShimmerList()
                    state.error != null -> CoachErrorScreen(
                        message = state.error,
                        onRetry = { onIntent(QueriesContract.Intent.OnRetryClicked) }
                    )
                    state.threads.isEmpty() && !state.canSearch -> CoachEmptyState(
                        modifier = Modifier.fillMaxSize(),
                        icon = Lucide.MessageSquare,
                        title = "No chats yet",
                        message = if (state.isCoachView) {
                            "Coachees who write to you will appear here."
                        } else {
                            "Write to a coach, and your conversation will appear here."
                        },
                        actionLabel = "Find a coach".takeUnless { state.isCoachView },
                        onAction = { onIntent(QueriesContract.Intent.OnFindCoachClicked) }
                    )
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                        ) {
                            items(state.shownThreads, key = { it.id }) { thread ->
                                ThreadCard(
                                    thread = thread,
                                    counterpartName = thread.otherName(state.isCoachView),
                                    nowMs = nowMs,
                                    onClick = { onIntent(QueriesContract.Intent.OnThreadClicked(thread)) },
                                    // What is new comes first.
                                    draft = state.drafts[thread.id].takeUnless { thread.unread || thread.accountDeleted }
                                )
                            }
                            if (state.isSearching || state.isSearchFailed || state.shownThreads.isEmpty()) {
                                item {
                                    Text(
                                        text = when {
                                            state.isSearching -> "Looking through your older chats"
                                            state.isSearchFailed -> "Couldn't look through your older chats"
                                            else -> "No chat with that name"
                                        },
                                        style = CoachTheme.typography.bodyMedium,
                                        color = CoachTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Timestamp utility ─────────────────────────────────────────────────────────

/**
 * Formats an epoch-millisecond timestamp relative to a reference "now" value.
 *
 * Output contract:
 * - Same calendar day  → "Today, H:MM AM/PM" (no leading zero on hour)
 * - Previous day       → "Yesterday"
 * - Older             → "D Mon" (e.g. "12 Jun")
 *
 * The [timeZone] parameter is exposed so unit tests can pass [TimeZone.UTC]
 * for deterministic results regardless of the device locale.
 */
internal fun formatTimestamp(
    epochMs: Long,
    nowEpochMs: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): String {
    val instant = Instant.fromEpochMilliseconds(epochMs)
    val nowInstant = Instant.fromEpochMilliseconds(nowEpochMs)
    val ldt = instant.toLocalDateTime(timeZone)
    val date = ldt.date
    val nowDate = nowInstant.toLocalDateTime(timeZone).date

    return when {
        date == nowDate -> {
            val hour = ldt.hour
            val minute = ldt.minute
            val amPm = if (hour < 12) "AM" else "PM"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            "Today, $h12:${minute.toString().padStart(2, '0')} $amPm"
        }
        date == nowDate.minus(1, DateTimeUnit.DAY) -> "Yesterday"
        else -> {
            val day = ldt.dayOfMonth
            val monthName = ldt.month.name // e.g. "JUNE"
            val month = monthName[0].uppercaseChar() +
                monthName.substring(1, 3).lowercase() // "Jun"
            "$day $month"
        }
    }
}

// ── Private composables ───────────────────────────────────────────────────────

/** One conversation in a list. A [draft] shows in place of the last message. */
@Composable
internal fun ThreadCard(
    thread: QueryThread,
    counterpartName: String,
    nowMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    draft: String? = null
) {
    CoachCard(
        modifier = modifier.fillMaxWidth(),
        variant = CoachCardVariant.Outlined
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with optional unread dot
            Box {
                CoachProfileAvatar(photoRef = thread.photoRef, name = counterpartName, size = 48.dp)
                if (thread.unread) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(CoachTheme.colors.brandPrimary)
                            .align(Alignment.TopEnd)
                    )
                }
            }

            Spacer(Modifier.width(CoachTheme.spacing.medium))

            // Name + preview
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = counterpartName,
                    style = if (thread.unread) {
                        CoachTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    } else {
                        CoachTheme.typography.labelMedium
                    },
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = draft?.let { "Draft: $it" } ?: thread.lastMessagePreview,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(CoachTheme.spacing.small))

            // Timestamp top-right
            Text(
                text = formatTimestamp(thread.lastMessageAtEpochMs, nowMs),
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun ThreadShimmerList() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        repeat(5) {
            CoachShimmerBox(
                isLoading = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            ) {}
        }
    }
}

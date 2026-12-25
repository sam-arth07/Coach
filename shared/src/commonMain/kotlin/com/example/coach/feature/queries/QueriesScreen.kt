package com.example.coach.feature.queries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Star
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachErrorScreen
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.components.CoachShimmerBox
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.InitialsAvatar
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

// ── Public screen ────────────────────────────────────────────────────────────

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QueriesScreen(
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent) -> Unit
) {
    val nowMs = remember { Clock.System.now().toEpochMilliseconds() }

    CoachBaseScreen { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Back arrow + large title
            ScreenHeader(onBack = { onIntent(QueriesContract.Intent.OnBackClicked) })

            Spacer(Modifier.height(CoachTheme.spacing.medium))

            // Thread list / loading / empty state
            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading -> ThreadShimmerList()
                    state.error != null -> CoachErrorScreen(
                        message = state.error,
                        onRetry = { onIntent(QueriesContract.Intent.OnRetryClicked) }
                    )
                    state.threads.isEmpty() -> CoachEmptyState(
                        modifier = Modifier.fillMaxSize(),
                        icon = Lucide.MessageSquare,
                        title = "No queries yet",
                        message = if (state.isCoachView) {
                            "Queries from coachees will appear here."
                        } else {
                            "Find a coach and send your first interest!"
                        }
                    )
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                        ) {
                            items(state.threads, key = { it.id }) { thread ->
                                val counterpartName =
                                    if (state.isCoachView) thread.coacheeName else thread.coachName
                                ThreadCard(
                                    thread = thread,
                                    counterpartName = counterpartName,
                                    nowMs = nowMs,
                                    onClick = { onIntent(QueriesContract.Intent.OnThreadClicked(thread)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Chat bottom sheet (window-level overlay) ──────────────────────
        if (state.selectedThread != null) {
            val thread = state.selectedThread
            val counterpartName =
                if (state.isCoachView) thread.coacheeName else thread.coachName

            CoachModalBottomSheet(
                onDismissRequest = { onIntent(QueriesContract.Intent.OnChatDismissed) }
            ) {
                // Header row: avatar + name + optional Rate Now button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CoachTheme.spacing.medium,
                            vertical = CoachTheme.spacing.small
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialsAvatar(name = counterpartName, size = 40.dp)
                    Spacer(Modifier.width(CoachTheme.spacing.medium))
                    Text(
                        text = counterpartName,
                        style = CoachTheme.typography.titleMedium,
                        color = CoachTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (!state.isCoachView && !thread.accountDeleted) {
                        CoachButton(
                            text = "RATE NOW",
                            onClick = { onIntent(QueriesContract.Intent.OnRateNowClicked) },
                            variant = CoachButtonVariant.Text
                        )
                    }
                }

                CoachDivider()

                // Messages area — weight(fill=false) yields space to the input row
                // when the keyboard shrinks the window, instead of a fixed height
                // that would push the input below the visible area.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 200.dp, max = 450.dp)
                ) {
                    if (state.isChatLoading) {
                        CoachCircularProgress(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        ChatMessages(messages = state.messages, isCoachView = state.isCoachView)
                    }
                }

                CoachDivider()

                if (thread.accountDeleted) {
                    Text(
                        text = "This account was deleted, so you can't send messages here.",
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary,
                        modifier = Modifier.padding(CoachTheme.spacing.medium)
                    )
                } else {
                    MessageInput(state.draftMessage, state.isSending, onIntent)
                }

                Spacer(Modifier.navigationBarsPadding())
            }
        }

        // ── Rating dialog (window-level overlay) ──────────────────────────
        if (state.isRatingDialogOpen) {
            val coachName = state.selectedThread?.coachName.orEmpty()
            RatingDialog(
                coachName = coachName,
                isLoading = state.isRatingLoading,
                isEditing = state.isEditingReview,
                ratingValue = state.ratingValue,
                ratingComment = state.ratingComment,
                isSubmitting = state.isSubmittingRating,
                onRatingChanged = { onIntent(QueriesContract.Intent.OnRatingChanged(it)) },
                onCommentChanged = { onIntent(QueriesContract.Intent.OnRatingCommentChanged(it)) },
                onSubmit = { onIntent(QueriesContract.Intent.OnRatingSubmitted) },
                onDismiss = { onIntent(QueriesContract.Intent.OnRatingDialogDismissed) }
            )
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

@Composable
private fun ScreenHeader(onBack: () -> Unit) {
    Column {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Lucide.ArrowLeft,
                contentDescription = "Back",
                tint = CoachTheme.colors.textPrimary
            )
        }
        Text(
            text = "Queries",
            style = CoachTheme.typography.displayLarge,
            color = CoachTheme.colors.textPrimary
        )
    }
}

@Composable
private fun ThreadCard(
    thread: QueryThread,
    counterpartName: String,
    nowMs: Long,
    onClick: () -> Unit
) {
    CoachCard(
        modifier = Modifier.fillMaxWidth(),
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
                InitialsAvatar(name = counterpartName)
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
                    text = thread.lastMessagePreview,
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
private fun ChatMessages(
    messages: List<QueryMessage>,
    isCoachView: Boolean
) {
    val listState = rememberLazyListState()
    var shownCount by remember { mutableIntStateOf(0) }

    // Follow the conversation, but don't pull someone who scrolled up to read
    // older messages back down when a reply comes in.
    LaunchedEffect(messages.size) {
        val lastMessage = messages.lastOrNull() ?: return@LaunchedEffect
        // The list keeps its place when messages are added, which moves the
        // previous end up by as many items.
        val wasAtEnd = listState.firstVisibleItemIndex <= messages.size - shownCount
        val isOwnMessage = lastMessage.senderIsCoach == isCoachView
        if (wasAtEnd || isOwnMessage) listState.animateScrollToItem(0)
        shownCount = messages.size
    }

    // Laid out from the bottom, so the newest message (item 0) stays in view
    // when the keyboard makes the list shorter.
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        reverseLayout = true,
        contentPadding = PaddingValues(
            horizontal = CoachTheme.spacing.medium,
            vertical = CoachTheme.spacing.small
        ),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        items(messages.asReversed(), key = { it.id }) { message ->
            MessageBubble(
                message = message,
                isOwnMessage = message.senderIsCoach == isCoachView
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: QueryMessage,
    isOwnMessage: Boolean
) {
    val bubbleColor =
        if (isOwnMessage) CoachTheme.colors.brandPrimary else CoachTheme.colors.surfaceSecondary
    val textColor =
        if (isOwnMessage) CoachTheme.colors.textOnPrimary else CoachTheme.colors.textPrimary
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isOwnMessage) 16.dp else 4.dp,
        bottomEnd = if (isOwnMessage) 4.dp else 16.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(bubbleShape)
                .background(bubbleColor)
                .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small)
        ) {
            Text(
                text = message.text,
                style = CoachTheme.typography.bodyMedium,
                color = textColor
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

@Composable
private fun RatingDialog(
    coachName: String,
    isLoading: Boolean,
    isEditing: Boolean,
    ratingValue: Int,
    ratingComment: String,
    isSubmitting: Boolean,
    onRatingChanged: (Int) -> Unit,
    onCommentChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoachTheme.colors.surfacePrimary,
        shape = CoachTheme.shapes.large,
        title = {
            Text(
                text = if (isEditing) "Update your review of $coachName" else "Rate $coachName",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
        },
        text = {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CoachCircularProgress()
                }
                return@AlertDialog
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                QueriesRatingStars(
                    rating = if (ratingValue > 0) ratingValue.toDouble() else null,
                    interactive = true,
                    onRatingChanged = onRatingChanged
                )
                CoachTextField(
                    value = ratingComment,
                    onValueChange = onCommentChanged,
                    placeholder = "Leave a comment (optional)",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            CoachButton(
                text = if (isEditing) "Update" else "Submit",
                onClick = onSubmit,
                enabled = ratingValue >= 1 && !isSubmitting && !isLoading,
                loading = isSubmitting
            )
        },
        dismissButton = {
            CoachButton(
                text = "Cancel",
                onClick = onDismiss,
                enabled = !isSubmitting,
                variant = CoachButtonVariant.Text
            )
        }
    )
}

// ── Local stand-in for a design-system component built in parallel ────────────
// Kept because the public CoachRatingStars takes a non-null rating; this variant
// needs `rating: Double?` for the "no rating yet" dialog state.

/**
 * Displays 1-5 star icons. In interactive mode tapping a star calls [onRatingChanged].
 * Mirrors the public API of the CoachRatingStars component built in parallel.
 */
@Composable
private fun QueriesRatingStars(
    rating: Double?,
    modifier: Modifier = Modifier,
    ratingCount: Int = 0,
    interactive: Boolean = false,
    onRatingChanged: (Int) -> Unit = {}
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (position in 1..5) {
            val filled = rating != null && position <= rating
            Icon(
                imageVector = Lucide.Star,
                contentDescription = "Star $position",
                tint = if (filled) {
                    CoachTheme.colors.feedbackWarning
                } else {
                    CoachTheme.colors.inputBorder
                },
                modifier = Modifier
                    .size(28.dp)
                    .let { m -> if (interactive) m.clickable { onRatingChanged(position) } else m }
            )
        }
        if (ratingCount > 0) {
            Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
            Text(
                text = "($ratingCount)",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

/** Text field with a circular send button. */
@Composable
private fun MessageInput(draft: String, isSending: Boolean, onIntent: (QueriesContract.Intent) -> Unit) {
    // imePadding keeps the field above the keyboard when typing.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoachTextField(
            value = draft,
            onValueChange = { onIntent(QueriesContract.Intent.OnDraftChanged(it)) },
            placeholder = "Type a message",
            modifier = Modifier.weight(1f),
            singleLine = false
        )
        Spacer(Modifier.width(CoachTheme.spacing.small))
        val sendEnabled = draft.isNotBlank() && !isSending
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (sendEnabled) {
                        CoachTheme.colors.brandPrimary
                    } else {
                        CoachTheme.colors.surfaceSecondary
                    }
                )
                .clickable(enabled = sendEnabled) {
                    onIntent(QueriesContract.Intent.OnSendClicked)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Send,
                contentDescription = "Send message",
                tint = if (sendEnabled) {
                    CoachTheme.colors.textOnPrimary
                } else {
                    CoachTheme.colors.textDisabled
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

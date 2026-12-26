package com.example.coach.feature.queries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Star
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.time.dateIn
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.InitialsAvatar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.currentMinute
import kotlinx.datetime.TimeZone

/** A whole conversation. Learners can book and rate from here. */
@Composable
internal fun ChatScreen(
    thread: QueryThread,
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = { onIntent(QueriesContract.Intent.OnChatDismissed) }
    )

    CoachBaseScreen(
        modifier = modifier,
        topBar = { ChatTopBar(thread = thread, isCoachView = state.isCoachView, onIntent = onIntent) }
    ) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.isChatLoading) {
                    CoachCircularProgress(modifier = Modifier.align(Alignment.Center))
                } else {
                    ChatMessages(messages = state.messages, isCoachView = state.isCoachView)
                }
            }
            if (thread.accountDeleted) {
                Text(
                    text = "This account was deleted, so you can't send messages here.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary,
                    modifier = Modifier.padding(CoachTheme.spacing.medium)
                )
            } else {
                if (state.draftMessage.isEmpty()) {
                    QuickReplies(
                        replies = quickReplies(state.messages, state.isCoachView),
                        onPick = { onIntent(QueriesContract.Intent.OnDraftChanged(it)) }
                    )
                }
                CoachDivider(color = CoachTheme.colors.divider)
                MessageInput(state.draftMessage, state.isSending, onIntent)
            }
        }

        if (state.isRatingDialogOpen) {
            RatingDialog(coachName = thread.coachName, state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun ChatTopBar(
    thread: QueryThread,
    isCoachView: Boolean,
    onIntent: (QueriesContract.Intent) -> Unit
) {
    val name = (if (isCoachView) thread.coacheeName else thread.coachName).ifBlank { "Coachee" }
    Column(modifier = Modifier.background(CoachTheme.colors.surfacePrimary)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(CoachTheme.spacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onIntent(QueriesContract.Intent.OnChatDismissed) }) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = CoachTheme.colors.textPrimary
                )
            }
            InitialsAvatar(name = name, size = 36.dp)
            Text(
                text = name,
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = CoachTheme.spacing.small)
            )
            if (isCoachView && !thread.accountDeleted) {
                CoachButton(
                    text = "Notes",
                    onClick = { onIntent(QueriesContract.Intent.OnNotesClicked) },
                    variant = CoachButtonVariant.Outlined
                )
            }
            if (!isCoachView && !thread.accountDeleted) {
                IconButton(onClick = { onIntent(QueriesContract.Intent.OnRateNowClicked) }) {
                    Icon(
                        imageVector = Lucide.Star,
                        contentDescription = "Rate $name",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                CoachButton(
                    text = "Book",
                    onClick = { onIntent(QueriesContract.Intent.OnBookClicked) },
                    variant = CoachButtonVariant.Outlined
                )
            }
        }
        CoachDivider(color = CoachTheme.colors.divider)
    }
}

/** Fill in the text field instead of sending, so that they can still be changed. */
@Composable
private fun QuickReplies(replies: List<String>, onPick: (String) -> Unit) {
    if (replies.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small),
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        replies.forEach { CoachFilterChip(label = it, selected = false, onClick = { onPick(it) }) }
    }
}

@Composable
private fun ChatMessages(
    messages: List<QueryMessage>,
    isCoachView: Boolean
) {
    val now by currentMinute()
    val timeZone = TimeZone.currentSystemDefault()
    val today = now.dateIn(timeZone)
    val items = remember(messages, today) { chatItems(messages, now, timeZone) }
    val listState = rememberLazyListState()
    var shownCount by remember { mutableIntStateOf(0) }

    // Follow the conversation, but don't pull someone who scrolled up to read
    // older messages back down when a reply comes in.
    LaunchedEffect(messages.size) {
        val lastMessage = messages.lastOrNull() ?: return@LaunchedEffect
        // The list keeps its place when messages are added, which moves the
        // previous end up by as many items.
        val wasAtEnd = listState.firstVisibleItemIndex <= items.size - shownCount
        val isOwnMessage = lastMessage.senderIsCoach == isCoachView
        if (wasAtEnd || isOwnMessage) listState.animateScrollToItem(0)
        shownCount = items.size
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
        items(items.asReversed(), key = { it.key }) { item ->
            when (item) {
                is ChatItem.Day -> DayLabel(item.label)
                is ChatItem.Message -> MessageBubble(
                    message = item.message,
                    time = item.time,
                    isOwnMessage = item.message.senderIsCoach == isCoachView
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: QueryMessage,
    time: String?,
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOwnMessage) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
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
        if (time != null) {
            Text(
                text = time,
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun DayLabel(label: String) {
    Text(
        text = label,
        style = CoachTheme.typography.labelSmall,
        color = CoachTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = CoachTheme.spacing.small)
    )
}

/** Text field with a circular send button. */
@Composable
private fun MessageInput(draft: String, isSending: Boolean, onIntent: (QueriesContract.Intent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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

package com.example.coach.feature.queries

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StickyNote
import com.composables.icons.lucide.X
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachPhotoViewer
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.rememberPhoto
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.currentMinute
import com.example.coach.readablePhotoSize
import com.preat.peekaboo.image.picker.ResizeOptions
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import kotlinx.datetime.TimeZone

/** A whole conversation. Learners can book and rate from here. */
@Composable
internal fun ChatScreen(
    thread: QueryThread,
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    var openPhoto by remember { mutableStateOf<String?>(null) }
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
                    ChatMessages(
                        state = state,
                        onPhotoClick = { openPhoto = it },
                        onSuggestionClick = { time, messageId ->
                            onIntent(
                                if (state.isCoachView) {
                                    QueriesContract.Intent.OnTakeBackClicked(time, messageId)
                                } else {
                                    QueriesContract.Intent.OnBookClicked(time)
                                }
                            )
                        }
                    )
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
                if (state.draftMessage.isEmpty() && state.photoDraft == null) {
                    QuickReplies(
                        replies = quickReplies(state.messages, state.isCoachView),
                        onPick = { onIntent(QueriesContract.Intent.OnDraftChanged(it)) }
                    )
                }
                CoachDivider(color = CoachTheme.colors.divider)
                state.photoDraft?.let {
                    PhotoToSend(it, state.isSending, onRemove = { onIntent(QueriesContract.Intent.OnPhotoPicked(null)) })
                }
                MessageInput(state, onIntent)
            }
        }

        openPhoto?.let {
            CoachPhotoViewer(photoRef = it, contentDescription = "Photo", onDismiss = { openPhoto = null })
        }
        state.takingBack?.let { TakeBackDialog(it, thread.coacheeName, onIntent) }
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
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CoachTheme.shapes.medium)
                    .clickable(
                        enabled = !thread.accountDeleted,
                        onClickLabel = if (isCoachView) "Open your notes" else "Open their page"
                    ) { onIntent(QueriesContract.Intent.OnPersonClicked) }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoachProfileAvatar(photoRef = thread.photoRef, name = name, size = 36.dp)
                Text(
                    text = name,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = CoachTheme.spacing.small)
                )
            }
            if (isCoachView && !thread.accountDeleted) {
                IconButton(onClick = { onIntent(QueriesContract.Intent.OnNotesClicked) }) {
                    Icon(
                        imageVector = Lucide.StickyNote,
                        contentDescription = "Your notes on $name",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                CoachButton(
                    text = "Suggest time",
                    onClick = { onIntent(QueriesContract.Intent.OnSuggestTimeClicked) },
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
                    onClick = { onIntent(QueriesContract.Intent.OnBookClicked()) },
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
    state: QueriesContract.State,
    onPhotoClick: (String) -> Unit,
    onSuggestionClick: (startsAtEpochMs: Long, messageId: String) -> Unit
) {
    val messages = state.messages
    val now by currentMinute()
    val timeZone = TimeZone.currentSystemDefault()
    val today = now.dateIn(timeZone)
    val items = remember(messages, today) { chatItems(messages, now, timeZone) }
    val listState = rememberLazyListState()
    val isLastSeen = isLastMessageSeen(messages, state.isCoachView, state.selectedThread?.seenUntilEpochMs)
    val canBook = state.selectedThread?.accountDeleted != true
    var shownCount by remember { mutableIntStateOf(0) }

    // Follow the conversation, but don't pull someone who scrolled up to read
    // older messages back down when a reply comes in.
    LaunchedEffect(messages.size) {
        val lastMessage = messages.lastOrNull() ?: return@LaunchedEffect
        // The list keeps its place when messages are added, which moves the
        // previous end up by as many items.
        val wasAtEnd = listState.firstVisibleItemIndex <= items.size - shownCount
        val isOwnMessage = lastMessage.senderIsCoach == state.isCoachView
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
                    // The last message always has its time.
                    time = if (isLastSeen && item.message.id == messages.last().id) "${item.time} · Seen" else item.time,
                    isOwnMessage = item.message.senderIsCoach == state.isCoachView,
                    onPhotoClick = onPhotoClick
                ) {
                    val suggested = item.message.suggestedStartsAtEpochMs
                    if (suggested != null && suggested > now && canBook) {
                        val suggestion = suggestionAt(messages.indexOf(item.message), messages, state.bookedTimes, state.closedSuggestions)
                        SuggestionAction(suggestion, state.isCoachView, onClick = { onSuggestionClick(suggested, item.message.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: QueryMessage,
    time: String?,
    isOwnMessage: Boolean,
    onPhotoClick: (String) -> Unit,
    action: @Composable () -> Unit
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
        if (message.photoRef != null) {
            CoachPhoto(
                photoRef = message.photoRef,
                contentDescription = if (isOwnMessage) "Photo you sent" else "Photo you received",
                modifier = Modifier
                    .size(220.dp)
                    .clip(bubbleShape)
                    .background(CoachTheme.colors.surfaceSecondary)
                    .clickable(onClickLabel = "Open photo") { onPhotoClick(message.photoRef) }
            ) {
                Icon(imageVector = Lucide.Image, contentDescription = "Photo", tint = CoachTheme.colors.textSecondary)
            }
        } else {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(bubbleShape)
                    .background(bubbleColor)
                    .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small)
            ) {
                Text(
                    text = message.shownText(TimeZone.currentSystemDefault()),
                    style = CoachTheme.typography.bodyMedium,
                    color = textColor
                )
            }
        }
        action()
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
private fun SuggestionAction(suggestion: Suggestion, isCoachView: Boolean, onClick: () -> Unit) {
    when (suggestion) {
        Suggestion.OPEN -> if (isCoachView) {
            CoachButton(text = "Take back", onClick = onClick, variant = CoachButtonVariant.Text)
        } else {
            CoachButton(text = "Book this time", onClick = onClick)
        }
        Suggestion.BOOKED -> SuggestionNote(if (isCoachView) "Booked" else "You booked this time")
        Suggestion.TAKEN_BACK -> SuggestionNote(if (isCoachView) "You took this back" else "Not offered any more")
        Suggestion.CLOSED -> SuggestionNote("Not offered any more")
    }
}

@Composable
private fun SuggestionNote(text: String) {
    Text(text = text, style = CoachTheme.typography.labelMedium, color = CoachTheme.colors.textSecondary)
}

@Composable
private fun TakeBackDialog(
    takingBack: QueriesContract.TakingBack,
    name: String,
    onIntent: (QueriesContract.Intent) -> Unit
) {
    CoachConfirmDialog(
        title = "Take this time back?",
        message = "${name.substringBefore(' ').ifBlank { "Your coachee" }} gets a message that " +
            "${takingBack.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault())} doesn't work for you after all.",
        confirmText = "Take it back",
        dismissText = "Keep it",
        onConfirm = { onIntent(QueriesContract.Intent.OnTakeBackConfirmed) },
        onDismiss = { onIntent(QueriesContract.Intent.OnTakeBackDismissed) },
        isConfirming = takingBack.isSending
    )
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

/** The picked photo, until it was sent. */
@Composable
private fun PhotoToSend(photo: QueriesContract.PhotoDraft, isSending: Boolean, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        rememberPhoto(photo.jpeg)?.let {
            Image(
                bitmap = it,
                contentDescription = "Photo to send",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(CoachTheme.shapes.medium)
            )
        }
        Text(
            text = if (isSending) "Sending…" else "Tap send to share this photo",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        if (isSending) {
            CoachCircularProgress(modifier = Modifier.size(24.dp))
        } else {
            IconButton(onClick = onRemove) {
                Icon(imageVector = Lucide.X, contentDescription = "Remove photo", tint = CoachTheme.colors.textPrimary)
            }
        }
    }
}

/** Text field with a button for a photo and a circular send button. */
@Composable
private fun MessageInput(state: QueriesContract.State, onIntent: (QueriesContract.Intent) -> Unit) {
    val photoPicker = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Single,
        scope = rememberCoroutineScope(),
        resizeOptions = ResizeOptions(readablePhotoSize, readablePhotoSize, compressionQuality = 0.85),
        onResult = { images -> images.firstOrNull()?.let { onIntent(QueriesContract.Intent.OnPhotoPicked(it)) } }
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { photoPicker.launch() }, enabled = !state.isSending) {
            Icon(
                imageVector = Lucide.Image,
                contentDescription = "Add a photo",
                tint = if (state.isSending) CoachTheme.colors.textDisabled else CoachTheme.colors.textPrimary
            )
        }
        CoachTextField(
            value = state.draftMessage,
            onValueChange = { onIntent(QueriesContract.Intent.OnDraftChanged(it)) },
            placeholder = "Type a message",
            modifier = Modifier.weight(1f),
            singleLine = false
        )
        Spacer(Modifier.width(CoachTheme.spacing.small))
        val sendEnabled = state.canSend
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

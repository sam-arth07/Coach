package com.example.coach.feature.booking

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.coach.core.model.HoursWindow
import com.example.coach.core.model.fullName
import com.example.coach.core.model.sessionLengths
import com.example.coach.core.time.minuteLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek

/** The longest address the backend accepts. */
private const val MAX_ADDRESS_LENGTH = 300

@Composable
fun SessionHoursScreen(
    state: SessionHoursContract.State,
    onIntent: (SessionHoursContract.Intent) -> Unit,
    modifier: Modifier = Modifier,
    atPlace: Boolean = false
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges,
        onBackCompleted = { onIntent(SessionHoursContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SessionHoursContract.Intent.OnRetryClicked) },
        topBar = { CoachTopBar("Session hours", onBack = { onIntent(SessionHoursContract.Intent.OnBackClicked) }) }
    ) { padding ->
        if (state.saved == null) return@CoachBaseScreen
        val scroll = rememberScrollState()
        if (atPlace) ScrollToPlace(scroll)
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scroll)
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                SecondaryText("Coachees book a free time in these hours right away. You get a message, and can cancel.")
                LengthPicker(state.hours.sessionMinutes, onIntent)
                BookingSectionTitle("When you're free")
                state.days.forEach { (day, windows) ->
                    DayCard(day, windows, canAddMore = state.hours.nextWindow(day) != null, onIntent = onIntent)
                }
                if (state.freeDays.isNotEmpty()) FreeDays(state.freeDays, onIntent)
                TimeZoneNote(state, onIntent)
                DaysOff(state.hours.daysOff, onIntent)
                MeetingLink(state.hours.meetingLink.orEmpty(), onIntent)
                Address(state.hours.address.orEmpty(), onIntent)
                // Of the saved hours, so not while there are others on screen.
                if (state.saved.windows.isNotEmpty() && !state.hasUnsavedChanges) {
                    CoachButton(
                        text = "Close a single time",
                        onClick = { onIntent(SessionHoursContract.Intent.OnCloseTimeClicked) },
                        variant = CoachButtonVariant.Text
                    )
                }
            }
            CoachStickyBottomBar {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    state.problem?.let {
                        Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textError)
                    }
                    CoachButton(
                        text = "Save",
                        onClick = { onIntent(SessionHoursContract.Intent.OnSaveClicked) },
                        enabled = state.canSave,
                        loading = state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (state.picking != null) TimePickerSheet(state, onIntent)
    if (state.isPickingDayOff) {
        DayOffPicker(
            timeZone = state.hours.timeZone,
            onPick = { onIntent(SessionHoursContract.Intent.OnDayOffPicked(it)) },
            onDismiss = { onIntent(SessionHoursContract.Intent.OnPickerDismissed) }
        )
    }

    if (state.isConfirmingDiscard) {
        CoachConfirmDialog(
            title = "Discard changes?",
            message = "What you changed here hasn't been saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onIntent(SessionHoursContract.Intent.OnDiscardConfirmed) },
            onDismiss = { onIntent(SessionHoursContract.Intent.OnDiscardDismissed) }
        )
    }
}

/** The meeting link and the address are the last things on the screen. Goes there once, not again after a rotation. */
@Composable
private fun ScrollToPlace(scroll: ScrollState) {
    var isDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (isDone) return@LaunchedEffect
        // Int.MAX_VALUE until the content has been measured.
        val end = snapshotFlow { scroll.maxValue }.first { it != Int.MAX_VALUE }
        isDone = true
        scroll.animateScrollTo(end)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LengthPicker(selected: Int?, onIntent: (SessionHoursContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        BookingSectionTitle("Session length")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            sessionLengths.forEach { minutes ->
                CoachFilterChip(
                    label = "$minutes min",
                    selected = minutes == selected,
                    onClick = { onIntent(SessionHoursContract.Intent.OnLengthSelected(minutes)) }
                )
            }
        }
    }
}

@Composable
private fun DayCard(
    day: DayOfWeek,
    windows: List<IndexedValue<HoursWindow>>,
    canAddMore: Boolean,
    onIntent: (SessionHoursContract.Intent) -> Unit
) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = day.fullName(),
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textPrimary
            )
            windows.forEach { (index, window) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    TimeChip(window.startMinute, SessionHoursContract.Picking(index, isStart = true), onIntent)
                    SecondaryText("to")
                    TimeChip(window.endMinute, SessionHoursContract.Picking(index, isStart = false), onIntent)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onIntent(SessionHoursContract.Intent.OnWindowRemoved(index)) }) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = "Remove ${day.fullName()} ${minuteLabel(window.startMinute)}",
                            tint = CoachTheme.colors.textSecondary
                        )
                    }
                }
            }
            if (canAddMore) {
                CoachInlineButton(
                    text = "Add more hours",
                    onClick = { onIntent(SessionHoursContract.Intent.OnMoreHoursClicked(day)) }
                )
            }
        }
    }
}

@Composable
private fun TimeChip(
    minute: Int,
    picking: SessionHoursContract.Picking,
    onIntent: (SessionHoursContract.Intent) -> Unit
) {
    CoachFilterChip(
        label = minuteLabel(minute),
        selected = false,
        onClick = { onIntent(SessionHoursContract.Intent.OnTimeClicked(picking)) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreeDays(days: List<DayOfWeek>, onIntent: (SessionHoursContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        SecondaryText("Add a day")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            days.forEach { day ->
                CoachFilterChip(
                    label = day.fullName(),
                    selected = false,
                    onClick = { onIntent(SessionHoursContract.Intent.OnDayAdded(day)) }
                )
            }
        }
    }
}

@Composable
private fun MeetingLink(link: String, onIntent: (SessionHoursContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        BookingSectionTitle("Online sessions")
        SecondaryText("Paste the link to your Google Meet or Zoom room. Only coachees with an online session see it.")
        CoachTextField(
            value = link,
            onValueChange = { onIntent(SessionHoursContract.Intent.OnMeetingLinkChanged(it)) },
            label = "Meeting link",
            placeholder = "https://meet.google.com/...",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Address(address: String, onIntent: (SessionHoursContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        BookingSectionTitle("Sessions in person")
        SecondaryText("Where coachees should come to. Only those with a session in person see it, your page just has the area.")
        CoachCounterTextField(
            value = address,
            onValueChange = { onIntent(SessionHoursContract.Intent.OnAddressChanged(it)) },
            maxLength = MAX_ADDRESS_LENGTH,
            label = "Address",
            placeholder = "House or building, floor, street, city",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TimeZoneNote(state: SessionHoursContract.State, onIntent: (SessionHoursContract.Intent) -> Unit) {
    Column {
        SecondaryText("Hours are in the ${state.hours.timeZone} time zone.")
        if (state.hours.timeZone != state.phoneTimeZone) {
            CoachInlineButton(
                text = "Use ${state.phoneTimeZone} instead",
                onClick = { onIntent(SessionHoursContract.Intent.OnUsePhoneTimeZoneClicked) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerSheet(
    state: SessionHoursContract.State,
    onIntent: (SessionHoursContract.Intent) -> Unit
) {
    val picking = state.picking ?: return
    val window = state.hours.windows.getOrNull(picking.index) ?: return
    val current = if (picking.isStart) window.startMinute else window.endMinute
    val minutes = state.pickableMinutes
    CoachModalBottomSheet(onDismissRequest = { onIntent(SessionHoursContract.Intent.OnPickerDismissed) }) {
        Text(
            text = "${window.day.fullName()}, ${if (picking.isStart) "from" else "until"}",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = CoachTheme.spacing.large, vertical = CoachTheme.spacing.small)
        )
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(minutes.indexOf(current) - 2, 0)),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
        ) {
            items(minutes) { minute ->
                Text(
                    text = minuteLabel(minute),
                    style = if (minute == current) CoachTheme.typography.titleMedium else CoachTheme.typography.bodyLarge,
                    color = if (minute == current) CoachTheme.colors.brandPrimary else CoachTheme.colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onIntent(SessionHoursContract.Intent.OnTimePicked(minute)) }
                        .padding(horizontal = CoachTheme.spacing.large, vertical = CoachTheme.spacing.medium)
                )
            }
        }
    }
}

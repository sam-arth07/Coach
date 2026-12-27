package com.example.coach.feature.coachhome

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CirclePause
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.Booking
import com.example.coach.core.model.ChecklistItem
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.ListingStatus
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import com.example.coach.core.model.VerificationStatus
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.nearStartLabel
import com.example.coach.core.time.timeRangeLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.NextSessionCard
import com.example.coach.feature.booking.currentMinute
import com.example.coach.feature.booking.firstWithoutPlace
import com.example.coach.feature.booking.lacksLink
import com.example.coach.feature.booking.placeLabel
import com.example.coach.feature.home.LoadFailedCard
import com.example.coach.feature.home.ProgressCard
import com.example.coach.feature.queries.ThreadCard
import kotlinx.datetime.TimeZone

private const val MAX_NEW_MESSAGES = 3

@Composable
fun CoachHomeScreen(
    state: CoachHomeContract.State,
    onIntent: (CoachHomeContract.Intent) -> Unit,
    afterSession: @Composable (Modifier) -> Unit = {}
) {
    val next = state.sessions?.firstOrNull()
    CoachBaseScreen(
        isLoading = state.isLoading,
        // With a profile from earlier the screen stays, and only says that it may be old.
        error = state.error.takeIf { state.profile == null },
        onRetry = { onIntent(CoachHomeContract.Intent.Refresh) },
        errorActions = {
            // Keeps sign-out within reach when the profile won't load.
            CoachButton(
                text = "My profile",
                onClick = { onIntent(CoachHomeContract.Intent.OnProfileClicked) },
                variant = CoachButtonVariant.Text
            )
        },
        topBar = {
            // It is what people open the app for, so it doesn't wait for the rest.
            if (next != null && state.profile == null) {
                NextSessionCard(
                    booking = next,
                    isCoachView = true,
                    onClick = { onIntent(CoachHomeContract.Intent.OnSessionClicked(next.id)) },
                    modifier = Modifier.padding(CoachTheme.spacing.medium),
                    isOutOfDate = state.sessionsFailed
                )
            }
        }
    ) { padding ->
        val profile = state.profile ?: return@CoachBaseScreen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            IdentityHeader(
                name = profile.name,
                photoRef = profile.photoRef,
                sessionsToday = state.sessions?.let { sessionsToday(it) },
                verified = profile.verificationStatus == VerificationStatus.VERIFIED,
                onProfileClick = { onIntent(CoachHomeContract.Intent.OnProfileClicked) },
                onGalleryClick = { onIntent(CoachHomeContract.Intent.OnGalleryClicked) }
            )

            NextSession(state = state, onIntent = onIntent)

            LaterToday(
                sessions = state.sessions.orEmpty(),
                onClick = { onIntent(CoachHomeContract.Intent.OnSessionClicked(it)) }
            )

            state.sessions?.firstWithoutPlace()?.let { booking ->
                PlaceMissingCard(
                    booking = booking,
                    onClick = { onIntent(CoachHomeContract.Intent.OnAddPlaceClicked) }
                )
            }

            afterSession(Modifier)

            if (state.unreadThreads.isNotEmpty()) {
                NewMessages(threads = state.unreadThreads, onIntent = onIntent)
            }

            state.error?.let {
                LoadFailedCard(
                    title = "Couldn't load your latest profile",
                    message = "What you see may have changed. Check your connection and try again.",
                    onRetry = { onIntent(CoachHomeContract.Intent.Refresh) }
                )
            }

            NextStepCard(
                profile = profile,
                onSectionClick = { onIntent(CoachHomeContract.Intent.OnChecklistItemClicked(it)) }
            )

            ListingCard(
                profile = profile,
                onSectionClick = { onIntent(CoachHomeContract.Intent.OnChecklistItemClicked(it)) },
                onToggle = { onIntent(CoachHomeContract.Intent.OnAvailabilityToggled) }
            )

            state.progress?.let { ProgressCard(progress = it, isCoachView = true) }

            StatsRow(
                stats = state.stats,
                onRequestsClick = { onIntent(CoachHomeContract.Intent.OnChatsClicked) }
            )

            CoachButton(
                text = "My coachees",
                onClick = { onIntent(CoachHomeContract.Intent.OnLearnersClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )

            CoachButton(
                text = "Read and answer my reviews",
                onClick = { onIntent(CoachHomeContract.Intent.OnReviewsClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Greets the coach and says what the day looks like. Opens their profile.
 */
@Composable
private fun IdentityHeader(
    name: String,
    photoRef: String?,
    sessionsToday: Int?,
    verified: Boolean,
    onProfileClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "My profile", onClick = onProfileClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoachProfileAvatar(
                photoRef = photoRef,
                name = name,
                size = 48.dp
            )
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Hey, ${name.trim().substringBefore(' ')}!",
                        style = CoachTheme.typography.titleLarge,
                        color = CoachTheme.colors.textPrimary
                    )
                    if (verified) {
                        Spacer(Modifier.width(CoachTheme.spacing.small))
                        VerifiedBadge()
                    }
                }
                Text(
                    text = when (sessionsToday) {
                        null -> "View my profile"
                        // Those that are over don't count.
                        0 -> "No more sessions today"
                        1 -> "1 session today"
                        else -> "$sessionsToday sessions today"
                    },
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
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

/** Small badge next to the coach's name — shown only once admin-verified. */
@Composable
private fun VerifiedBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Lucide.CircleCheck,
            // Adjacent "Verified" Text already conveys this to screen readers —
            // a second contentDescription would announce it twice.
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = CoachTheme.colors.feedbackSuccess
        )
        Spacer(Modifier.width(CoachTheme.spacing.small / 2))
        Text(
            text = "Verified",
            style = CoachTheme.typography.labelSmall,
            color = CoachTheme.colors.feedbackSuccess
        )
    }
}

@Composable
private fun sessionsToday(sessions: List<Booking>): Int {
    val now by currentMinute()
    val timeZone = TimeZone.currentSystemDefault()
    return sessions.count { it.startsAtEpochMs.dateIn(timeZone) == now.dateIn(timeZone) }
}

/** One thing to do for the profile at a time, with the rest a tap away. Gone once it is complete. */
@Composable
private fun NextStepCard(
    profile: CoachProfile,
    onSectionClick: (ProfileSection) -> Unit
) {
    val nextStep = profile.nextStep ?: return
    val steps = profile.checklist()
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Next: ${nextStep.label.replaceFirstChar { it.lowercase() }}",
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${steps.count { it.done }} of ${steps.size}",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            StepsBar(done = steps.count { it.done }, total = steps.size)
            if (isExpanded) {
                steps.forEach { item ->
                    ChecklistRow(
                        item = item,
                        onClick = item.section?.takeUnless { item.done }?.let { section -> { onSectionClick(section) } }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                CoachButton(
                    text = if (isExpanded) "Hide steps" else "All steps",
                    onClick = { isExpanded = !isExpanded },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )
                CoachButton(
                    text = "Do it now",
                    onClick = { nextStep.section?.let(onSectionClick) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun StepsBar(done: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CoachTheme.shapes.pill)
                    .background(if (index < done) CoachTheme.colors.feedbackSuccess else CoachTheme.colors.divider)
            )
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.done) Lucide.CircleCheck else Lucide.Circle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (item.done) CoachTheme.colors.feedbackSuccess else CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.width(CoachTheme.spacing.medium))
        Text(
            text = item.label,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (onClick != null) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = CoachTheme.colors.textSecondary
            )
        }
    }
}

/** Whether new coachees can find this coach right now, and the switch for it once the profile allows it. */
@Composable
private fun ListingCard(
    profile: CoachProfile,
    onSectionClick: (ProfileSection) -> Unit,
    onToggle: () -> Unit
) {
    val missing = profile.missingForListing
    val icon: ImageVector
    val tint: Color
    val title: String
    val message: String
    when (profile.listingStatus) {
        ListingStatus.LISTED -> {
            icon = Lucide.CircleCheck
            tint = CoachTheme.colors.feedbackSuccess
            title = "You're listed"
            message = "New coachees can find you and write to you. Turn off to take a break."
        }
        ListingStatus.PAUSED -> {
            icon = Lucide.CirclePause
            tint = CoachTheme.colors.textSecondary
            title = "You're paused"
            message = "New coachees can't find you. Turn on when you have time for them."
        }
        ListingStatus.INCOMPLETE -> {
            icon = Lucide.CircleAlert
            tint = CoachTheme.colors.feedbackWarning
            title = "You're not listed yet"
            message = "Coachees can't find you until you add " +
                missing.joinToString(" and ") { it.listingLabel() } + "."
        }
    }
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { m -> missing.firstOrNull()?.let { m.clickable { onSectionClick(it) } } ?: m }
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = tint
            )
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = message,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            if (profile.listingStatus != ListingStatus.INCOMPLETE) {
                Spacer(Modifier.width(CoachTheme.spacing.medium))
                CoachSwitch(checked = profile.availabilitySet, onCheckedChange = { onToggle() })
            }
        }
    }
}

private fun ProfileSection.listingLabel(): String = when (this) {
    ProfileSection.PRICING -> "your price per session"
    ProfileSection.DELIVERY_MODE -> "how you deliver sessions"
    else -> name.lowercase()
}

/** The next session, or how to get one. */
@Composable
private fun NextSession(
    state: CoachHomeContract.State,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    val next = state.sessions?.firstOrNull()
    val hasHours = state.profile?.sessionDays.orEmpty().isNotEmpty()
    // The page that the shared message leads to offers no booking otherwise.
    val canShare = hasHours && state.profile?.listingStatus == ListingStatus.LISTED
    if (next != null) {
        NextSessionCard(
            booking = next,
            isCoachView = true,
            onClick = { onIntent(CoachHomeContract.Intent.OnSessionClicked(next.id)) },
            isOutOfDate = state.sessionsFailed
        )
    } else {
        NoSessionCard(
            message = when {
                state.sessions == null && state.sessionsFailed -> "Couldn't load your sessions. Trying again."
                state.sessions == null -> "Loading your sessions"
                canShare -> "Nothing booked. Send people your free times, for example on WhatsApp, and they can book one."
                hasHours -> "No sessions booked yet."
                else -> "Set the hours you teach, and coachees can book you right away."
            },
            action = when {
                canShare -> "Share my free times"
                hasHours -> "Change my hours"
                else -> "Set my hours"
            },
            onClick = {
                onIntent(
                    if (canShare) {
                        CoachHomeContract.Intent.OnFreeTimesClicked
                    } else {
                        CoachHomeContract.Intent.OnSessionHoursClicked
                    }
                )
            }
        )
    }
}

/** Better now than when the learner looks for the way to a session that is about to start. */
@Composable
private fun PlaceMissingCard(booking: Booking, onClick: () -> Unit) {
    val now by currentMinute()
    val who = booking.coacheeName.trim().substringBefore(' ').ifBlank { "Your coachee" }
    val day = booking.startsAtEpochMs.nearStartLabel(now, TimeZone.currentSystemDefault())
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Text(
                text = if (booking.lacksLink) "$who can't join yet" else "$who doesn't know where to come",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "Session: $day. " + if (booking.lacksLink) {
                    "Add your meeting link once, and it shows on all your online sessions."
                } else {
                    "Add your address once, and it shows on all your sessions in person."
                },
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            CoachButton(
                text = if (booking.lacksLink) "Add my meeting link" else "Add my address",
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** The rest of a coach's day at a glance, after the next session. */
@Composable
private fun LaterToday(sessions: List<Booking>, onClick: (String) -> Unit) {
    val now by currentMinute()
    val timeZone = TimeZone.currentSystemDefault()
    val later = sessions.drop(1).filter { it.startsAtEpochMs.dateIn(timeZone) == now.dateIn(timeZone) }
    if (later.isEmpty()) return
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(modifier = Modifier.padding(vertical = CoachTheme.spacing.small)) {
            Text(
                text = "Later today",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary,
                modifier = Modifier.padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small)
            )
            later.forEach { booking ->
                LaterSession(
                    time = timeRangeLabel(booking.startsAtEpochMs, booking.endsAtEpochMs, timeZone),
                    who = "${booking.coacheeName.ifBlank { "A coachee" }} · ${booking.placeLabel()}",
                    onClick = { onClick(booking.id) }
                )
            }
        }
    }
}

@Composable
private fun LaterSession(time: String, who: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = time, style = CoachTheme.typography.bodyLarge, color = CoachTheme.colors.textPrimary)
            Text(text = who, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
        }
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = CoachTheme.colors.textSecondary
        )
    }
}

@Composable
private fun NoSessionCard(message: String, action: String, onClick: () -> Unit) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            Icon(
                imageVector = Lucide.CalendarClock,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = CoachTheme.colors.textSecondary
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
            ) {
                Text(
                    text = message,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                Text(
                    text = action,
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    }
}

/** Who is waiting to be read. Answering fast is what brings a coach up in the lists. */
@Composable
private fun NewMessages(
    threads: List<QueryThread>,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    val now by currentMinute()
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "New messages",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (threads.size > MAX_NEW_MESSAGES) {
                CoachButton(
                    text = "See all ${threads.size}",
                    onClick = { onIntent(CoachHomeContract.Intent.OnChatsClicked) },
                    variant = CoachButtonVariant.Text
                )
            }
        }
        threads.take(MAX_NEW_MESSAGES).forEach { thread ->
            ThreadCard(
                thread = thread,
                counterpartName = thread.coacheeName,
                nowMs = now,
                onClick = { onIntent(CoachHomeContract.Intent.OnChatClicked(thread.id)) }
            )
        }
    }
}

/** The coach's conversations in numbers, "—" for one not known yet. Each opens the chats. */
@Composable
private fun StatsRow(
    stats: ThreadStats?,
    onRequestsClick: () -> Unit
) {
    Column {
        Text(
            text = "Your conversations",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            StatCard(
                label = "Total",
                value = stats?.total?.toString() ?: "—",
                modifier = Modifier.weight(1f),
                onClick = onRequestsClick
            )
            StatCard(
                label = "Unread",
                value = stats?.unread?.toString() ?: "—",
                modifier = Modifier.weight(1f),
                onClick = onRequestsClick
            )
            StatCard(
                label = "Reply rate",
                value = stats?.replyRatePercent?.let { "$it%" } ?: "—",
                modifier = Modifier.weight(1f),
                onClick = onRequestsClick
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    CoachCard(modifier = modifier, variant = CoachCardVariant.Filled) {
        Column(
            modifier = Modifier
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .fillMaxWidth()
                .padding(CoachTheme.spacing.medium)
        ) {
            Text(
                text = value,
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = label,
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

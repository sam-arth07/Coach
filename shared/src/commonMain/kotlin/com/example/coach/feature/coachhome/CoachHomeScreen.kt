package com.example.coach.feature.coachhome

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CirclePause
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.ChecklistItem
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.ListingStatus
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.ThreadStats
import com.example.coach.core.model.VerificationStatus
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.BookingCard

@Composable
fun CoachHomeScreen(
    state: CoachHomeContract.State,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(CoachHomeContract.Intent.Refresh) },
        errorActions = {
            // Keeps sign-out within reach when the profile won't load.
            CoachButton(
                text = "My profile",
                onClick = { onIntent(CoachHomeContract.Intent.OnProfileClicked) },
                variant = CoachButtonVariant.Text
            )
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
                verified = profile.verificationStatus == VerificationStatus.VERIFIED,
                onProfileClick = { onIntent(CoachHomeContract.Intent.OnProfileClicked) },
                onGalleryClick = { onIntent(CoachHomeContract.Intent.OnGalleryClicked) }
            )

            ListingCard(
                profile = profile,
                onSectionClick = { onIntent(CoachHomeContract.Intent.OnChecklistItemClicked(it)) }
            )

            UpcomingSessions(state = state, onIntent = onIntent)

            if (!profile.isComplete) {
                CompletionCard(profile = profile, onIntent = onIntent)
            }

            if (profile.certifications.isEmpty()) {
                CertificationsNudge()
            }

            AvailabilityRow(
                accepting = profile.availabilitySet,
                onToggle = { onIntent(CoachHomeContract.Intent.OnAvailabilityToggled) }
            )

            StatsRow(
                stats = state.stats,
                onRequestsClick = { onIntent(CoachHomeContract.Intent.OnQueriesClicked) }
            )
        }
    }
}

/**
 * Identity header — the coach's photo and name, tappable to open My Profile.
 * Doubles as the only profile entry point once the completion card is gone.
 */
@Composable
private fun IdentityHeader(
    name: String,
    photoRef: String?,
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
                .clickable(onClick = onProfileClick),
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
                        text = name,
                        style = CoachTheme.typography.titleLarge,
                        color = CoachTheme.colors.textPrimary
                    )
                    if (verified) {
                        Spacer(Modifier.width(CoachTheme.spacing.small))
                        VerifiedBadge()
                    }
                }
                Text(
                    text = "View my profile",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "My profile",
                modifier = Modifier.size(20.dp),
                tint = CoachTheme.colors.textSecondary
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

/** One-tap control for the profile's "accepting new coachees" flag. */
@Composable
private fun AvailabilityRow(
    accepting: Boolean,
    onToggle: () -> Unit
) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CoachTheme.spacing.medium,
                    vertical = CoachTheme.spacing.small
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Accepting new coachees",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = if (accepting) {
                        "Turn off to pause new requests"
                    } else {
                        "Turn on to receive new requests"
                    },
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            CoachSwitch(
                checked = accepting,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun CompletionCard(
    profile: CoachProfile,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Elevated) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CoachCircularProgress(
                        progress = profile.completionPercent / 100f,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "${profile.completionPercent}%",
                        style = CoachTheme.typography.labelMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                }
                Spacer(Modifier.width(CoachTheme.spacing.medium))
                Column {
                    Text(
                        text = "Complete your profile",
                        style = CoachTheme.typography.titleMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                    Text(
                        text = "Complete profiles reach far more coachees",
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(CoachTheme.spacing.medium))
            CoachDivider()
            Spacer(Modifier.height(CoachTheme.spacing.small))

            profile.checklist().forEach { item ->
                ChecklistRow(
                    item = item,
                    onClick = if (item.section != null && !item.done) {
                        { onIntent(CoachHomeContract.Intent.OnChecklistItemClicked(item.section)) }
                    } else {
                        null
                    }
                )
            }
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

/** Whether coachees can find this coach right now, and if not, what to do about it. */
@Composable
private fun ListingCard(
    profile: CoachProfile,
    onSectionClick: (ProfileSection) -> Unit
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
            message = "Coachees can find you in lists and search."
        }
        ListingStatus.PAUSED -> {
            icon = Lucide.CirclePause
            tint = CoachTheme.colors.textSecondary
            title = "You're paused"
            message = "You're not in lists or search. Your existing conversations carry on."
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
        }
    }
}

private fun ProfileSection.listingLabel(): String = when (this) {
    ProfileSection.PRICING -> "your price per session"
    ProfileSection.DELIVERY_MODE -> "how you deliver sessions"
    else -> name.lowercase()
}

/** Informational nudge shown only while the coach has no certifications on file. */
@Composable
private fun CertificationsNudge() {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Row(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Lucide.Award,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = CoachTheme.colors.textSecondary
            )
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Text(
                text = "Add certifications to boost your ranking",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

/** The next few sessions, and the way to the coach's hours. */
@Composable
private fun UpcomingSessions(
    state: CoachHomeContract.State,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        Text(
            text = "Upcoming sessions",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        val sessions = state.sessions
        if (sessions.isNullOrEmpty()) {
            NoSessionsCard(
                when {
                    sessions != null -> "No sessions booked"
                    state.sessionsFailed -> "Couldn't load your sessions. Trying again."
                    else -> "Loading your sessions"
                }
            )
        } else {
            sessions.take(3).forEach { booking ->
                BookingCard(
                    booking = booking,
                    isCoachView = true,
                    onClick = { onIntent(CoachHomeContract.Intent.OnSessionClicked(booking.id)) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            CoachButton(
                text = "Session hours",
                onClick = { onIntent(CoachHomeContract.Intent.OnSessionHoursClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.weight(1f)
            )
            CoachButton(
                text = "All sessions",
                onClick = { onIntent(CoachHomeContract.Intent.OnAllSessionsClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NoSessionsCard(message: String) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Lucide.CalendarClock,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = CoachTheme.colors.textSecondary
            )
            Spacer(Modifier.height(CoachTheme.spacing.small))
            Text(
                text = message,
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

/** The coach's conversations in numbers, "—" for one not known yet. Each opens the Queries screen. */
@Composable
private fun StatsRow(
    stats: ThreadStats?,
    onRequestsClick: () -> Unit
) {
    Column {
        Text(
            text = "Your requests",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            StatCard(
                label = "Total requests",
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

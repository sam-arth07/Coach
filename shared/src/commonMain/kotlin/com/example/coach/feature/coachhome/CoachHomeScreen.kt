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
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.ChecklistItem
import com.example.coach.core.model.CoachProfile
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
                photoBytes = state.photoBytes,
                verified = profile.verificationStatus == VerificationStatus.VERIFIED,
                onProfileClick = { onIntent(CoachHomeContract.Intent.OnProfileClicked) },
                onGalleryClick = { onIntent(CoachHomeContract.Intent.OnGalleryClicked) }
            )

            if (profile.isComplete) {
                ProfileCompleteBadge()
            } else {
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
                requestCount = state.requestCount,
                unreadCount = state.unreadCount,
                replyRatePercent = state.replyRatePercent,
                onRequestsClick = { onIntent(CoachHomeContract.Intent.OnQueriesClicked) }
            )

            UpcomingSessionsCard()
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
    photoBytes: ByteArray?,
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
                photoBytes = photoBytes,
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
                    text = if (accepting) "You're open for requests" else "You're hidden from new requests",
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

@Composable
private fun ProfileCompleteBadge() {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Row(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Lucide.CircleCheck,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = CoachTheme.colors.feedbackSuccess
            )
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Text(
                text = "Profile complete — you're visible to coachees",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textPrimary
            )
        }
    }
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

@Composable
private fun UpcomingSessionsCard() {
    Column {
        Text(
            text = "Upcoming sessions",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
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
                    text = "No sessions yet",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}

/**
 * Live inbox numbers plus the coach's coarse reply rate — all three cards
 * open the Queries screen. Reply rate is computed once per screen load (not
 * a live ticker), so it renders "—" until the ViewModel's batch scan lands.
 */
@Composable
private fun StatsRow(
    requestCount: Int,
    unreadCount: Int,
    replyRatePercent: Int?,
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
                value = requestCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = onRequestsClick
            )
            StatCard(
                label = "Unread",
                value = unreadCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = onRequestsClick
            )
            StatCard(
                label = "Reply rate",
                value = replyRatePercent?.let { "$it%" } ?: "—",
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

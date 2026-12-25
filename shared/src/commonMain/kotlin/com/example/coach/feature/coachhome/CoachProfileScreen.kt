package com.example.coach.feature.coachhome

import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Users
import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSignOutAction
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.DayOfWeek

private fun DayOfWeek.displayName(): String =
    name.lowercase().replaceFirstChar { it.uppercase() }

private fun AudienceType.displayName(): String = when (this) {
    AudienceType.ADULTS -> "Adults"
    AudienceType.KIDS -> "Kids"
}

private fun BatchType.displayName(): String = when (this) {
    BatchType.ONE_ON_ONE -> "1-on-1 Classes"
    BatchType.GROUP -> "Group Classes"
    BatchType.ONLINE -> "Online Classes"
}

@Composable
fun CoachProfileScreen(
    state: CoachProfileContract.State,
    onIntent: (CoachProfileContract.Intent) -> Unit
) {
    val accountActions = @Composable {
        CoachSignOutAction(
            isConfirming = state.isSignOutDialogOpen,
            isSigningOut = state.isSigningOut,
            onClick = { onIntent(CoachProfileContract.Intent.OnSignOutClicked) },
            onConfirm = { onIntent(CoachProfileContract.Intent.OnSignOutConfirmed) },
            onDismiss = { onIntent(CoachProfileContract.Intent.OnSignOutDismissed) }
        )
        CoachButton(
            text = "Delete account",
            onClick = { onIntent(CoachProfileContract.Intent.OnDeleteAccountClicked) },
            enabled = !state.isSigningOut,
            variant = CoachButtonVariant.Text,
            modifier = Modifier.fillMaxWidth()
        )
    }

    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(CoachProfileContract.Intent.Retry) },
        errorActions = { accountActions() },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CoachTheme.spacing.small, vertical = CoachTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(CoachProfileContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                Text(
                    text = "My profile",
                    style = CoachTheme.typography.titleLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Identity block
                CoachProfileAvatar(
                    photoRef = state.photoRef,
                    name = state.name,
                    size = 96.dp
                )
                Spacer(Modifier.height(CoachTheme.spacing.medium))
                Text(
                    text = state.name,
                    style = CoachTheme.typography.headlineMedium,
                    color = CoachTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                state.phone?.let { phone ->
                    Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Lucide.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = CoachTheme.colors.textSecondary
                        )
                        Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
                        Text(
                            // phone is already a full E.164 string (+<country><number>).
                            text = "$phone · verified",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                }
                if (state.categoryNames.isNotEmpty()) {
                    Spacer(Modifier.height(CoachTheme.spacing.small))
                    Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)) {
                        state.categoryNames.forEach { CategoryPill(label = it) }
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))

                // Portfolio photos — what coachees see as the hero carousel.
                if (state.galleryRefs.isNotEmpty()) {
                    ProfileSectionCard(title = "Portfolio photos") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                            items(state.galleryRefs) { ref ->
                                CoachPhoto(
                                    photoRef = ref,
                                    contentDescription = "Portfolio photo",
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CoachTheme.shapes.medium)
                                        .background(CoachTheme.colors.surfaceSecondary)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(CoachTheme.spacing.medium))
                }

                // About
                if (state.bio.isNotBlank()) {
                    ProfileSectionCard(title = "About") {
                        Text(
                            text = state.bio,
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(CoachTheme.spacing.medium))
                }

                // Coaching details
                ProfileSectionCard(title = "Coaching details") {
                    val rows = buildList<Pair<ImageVector, String>> {
                        state.experienceYears?.let { add(Lucide.BookOpen to "$it years of experience") }
                        state.pricePerSession?.let { add(Lucide.IndianRupee to "₹$it per session") }
                        if (state.sessionDays.isNotEmpty()) {
                            add(Lucide.Calendar to state.sessionDays.joinToString(", ") { it.displayName() })
                        }
                        if (state.audienceTypes.isNotEmpty()) {
                            add(Lucide.Users to state.audienceTypes.joinToString(", ") { it.displayName() })
                        }
                        if (state.batchTypes.isNotEmpty()) {
                            add(Lucide.BookOpen to state.batchTypes.joinToString(", ") { it.displayName() })
                        }
                    }
                    if (rows.isEmpty()) {
                        Text(
                            text = "Nothing here yet — finish your profile so coachees know how you work.",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    } else {
                        rows.forEachIndexed { index, (icon, value) ->
                            if (index > 0) {
                                CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.small))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = CoachTheme.colors.brandPrimary
                                )
                                Spacer(Modifier.width(CoachTheme.spacing.medium))
                                Text(
                                    text = value,
                                    style = CoachTheme.typography.bodyMedium,
                                    color = CoachTheme.colors.textPrimary
                                )
                            }
                        }
                    }
                }

                // Packages
                if (state.packages.isNotEmpty()) {
                    Spacer(Modifier.height(CoachTheme.spacing.medium))
                    ProfileSectionCard(title = "Packages") {
                        state.packages.forEachIndexed { index, pkg ->
                            if (index > 0) {
                                CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.small))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)) {
                                Text(
                                    text = pkg.name,
                                    style = CoachTheme.typography.titleMedium,
                                    color = CoachTheme.colors.textPrimary
                                )
                                Text(
                                    text = "₹${pkg.hourlyPrice} Per Hour  ·  ₹${pkg.monthlyPrice} Monthly",
                                    style = CoachTheme.typography.bodyMedium,
                                    color = CoachTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // Availability
                Spacer(Modifier.height(CoachTheme.spacing.medium))
                ProfileSectionCard(title = "Availability") {
                    Text(
                        text = if (state.availabilitySet) {
                            "Accepting new coachees"
                        } else {
                            "Not accepting new coachees right now"
                        },
                        style = CoachTheme.typography.bodyMedium,
                        color = if (state.availabilitySet) {
                            CoachTheme.colors.feedbackSuccess
                        } else {
                            CoachTheme.colors.textSecondary
                        }
                    )
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))
                CoachButton(
                    text = "Find a coach for yourself",
                    onClick = { onIntent(CoachProfileContract.Intent.OnSwitchToLearningClicked) },
                    variant = CoachButtonVariant.Outlined,
                    loading = state.isSwitchingRole,
                    modifier = Modifier.fillMaxWidth()
                )
                // The error screen has its own, and two would open two dialogs.
                if (state.error == null) accountActions()
            }

            CoachButton(
                text = "Edit profile",
                onClick = { onIntent(CoachProfileContract.Intent.OnEditClicked) },
                // Edits started now would be lost when the switch completes.
                enabled = !state.isSwitchingRole,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = CoachTheme.spacing.small)
            )
        }
    }
}

/** Brand-tinted pill naming a category the coach teaches. */
@Composable
private fun CategoryPill(label: String) {
    Surface(
        shape = CoachTheme.shapes.pill,
        color = CoachTheme.colors.brandPrimary.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            style = CoachTheme.typography.labelSmall,
            color = CoachTheme.colors.brandPrimary,
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.medium,
                vertical = CoachTheme.spacing.extraSmall
            )
        )
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    CoachCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CoachCardVariant.Outlined
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Text(
                text = title,
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            content()
        }
    }
}

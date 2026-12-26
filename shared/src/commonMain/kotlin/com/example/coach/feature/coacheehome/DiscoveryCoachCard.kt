package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ResponsiveTier
import com.example.coach.core.model.VerificationStatus
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.components.InitialsAvatar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.placeLabel

/**
 * Playo-inspired 2-column grid card for coach discovery.
 *
 * Layout:
 *   ┌─────────────────────┐
 *   │  [photo area 4:3]   │  ← coach photo, or initials on a colored surface
 *   │ [cat icon]    ₹500  │  ← overlays bottom-left and top-right
 *   ├─────────────────────┤
 *   │ Name    [✓][NEW]    │  ← verified check icon, then NEW badge
 *   │ Subject             │  ← or the location, until there is one
 *   │ Online              │  ← where the sessions are
 *   │ Free tomorrow, 5 PM │  ← empty without a free time
 *   │ ★ ★ ★ ★ ☆  (N)     │
 *   │ [RESPONSIVE]        │  ← only if responsiveTier == RESPONSIVE
 *   └─────────────────────┘
 *
 * [CoachRatingStars] is always rendered; the parallel-agent component shows
 * "--" when [Coach.rating] is null.
 */
@Composable
fun DiscoveryCoachCard(
    coach: Coach,
    isSaved: Boolean,
    nextFreeEpochMs: Long?,
    onClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCard(modifier = modifier, variant = CoachCardVariant.Elevated) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .fillMaxWidth()
        ) {
            // Photo area — 4:3 aspect ratio; colored surface + initials until there is a photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(CoachTheme.colors.surfaceSecondary)
            ) {
                CoachPhoto(
                    photoRef = coach.photoUrl,
                    contentDescription = null, // the name is right below
                    modifier = Modifier.fillMaxSize()
                ) {
                    InitialsAvatar(name = coach.name, size = 52.dp)
                }

                SaveCoachButton(
                    coachName = coach.name,
                    isSaved = isSaved,
                    onClick = onSaveClick,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                // Top-right: the price
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(CoachTheme.spacing.small)
                        .background(
                            color = CoachTheme.colors.brandPrimary,
                            shape = CoachTheme.shapes.pill
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "₹${coach.pricePerSession}",
                        style = CoachTheme.typography.labelSmall,
                        color = CoachTheme.colors.textOnPrimary
                    )
                }

                // Bottom-left: primary category icon + "+N" if multi-category
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(CoachTheme.spacing.small)
                        .background(
                            color = CoachTheme.colors.surfacePrimary,
                            shape = CoachTheme.shapes.pill
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = categoryIcon(coach.categoryIds.firstOrNull() ?: ""),
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = CoachTheme.colors.brandPrimary
                        )
                        if (coach.categoryIds.size > 1) {
                            Text(
                                text = "+${coach.categoryIds.size - 1}",
                                style = CoachTheme.typography.labelSmall,
                                color = CoachTheme.colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Text details
            Column(modifier = Modifier.padding(CoachTheme.spacing.small)) {
                // Name row with optional verified check + NEW badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = coach.name,
                        style = CoachTheme.typography.titleMedium,
                        color = CoachTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (coach.verificationStatus == VerificationStatus.VERIFIED) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Lucide.CircleCheck,
                            contentDescription = "Verified coach",
                            modifier = Modifier.size(16.dp),
                            tint = CoachTheme.colors.brandPrimary
                        )
                    }
                    if (coach.isNew) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = CoachTheme.colors.feedbackSuccess,
                                    shape = CoachTheme.shapes.pill
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "NEW",
                                style = CoachTheme.typography.labelSmall,
                                color = CoachTheme.colors.textOnPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                coach.descriptionLines().forEach { line ->
                    Text(
                        text = line,
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                }

                NextFreeText(nextFreeEpochMs, isLineKept = true)

                Spacer(Modifier.height(CoachTheme.spacing.small))

                // Rating stars — always rendered; shows "--" placeholder when null
                CoachRatingStars(
                    rating = coach.rating,
                    ratingCount = coach.ratingCount
                )

                // Responsive tier badge — same pill language as NEW above
                if (coach.responsiveTier == ResponsiveTier.RESPONSIVE) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .background(
                                color = CoachTheme.colors.feedbackInfo,
                                shape = CoachTheme.shapes.pill
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.MessageCircle,
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = CoachTheme.colors.textOnPrimary
                        )
                        Text(
                            text = "RESPONSIVE",
                            style = CoachTheme.typography.labelSmall,
                            color = CoachTheme.colors.textOnPrimary
                        )
                    }
                }
            }
        }
    }
}

/** What they teach and where, or that they take no one new. Always two lines so that the cards in a row are equally tall. */
private fun Coach.descriptionLines(): List<String> {
    val place = location.takeIf { deliveryMode == DeliveryMode.IN_PERSON && it.isNotBlank() } ?: deliveryMode.placeLabel()
    val subject = subcategory?.takeIf { it.isNotBlank() } ?: location.takeIf { it != place }
    return listOf(subject.orEmpty(), if (acceptingRequests) place else "Not taking new learners")
}

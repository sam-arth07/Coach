package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Zap
import com.example.coach.core.camera.rememberOpenAppSettings
import com.example.coach.core.link.coachPageUrl
import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Coach
import com.example.coach.core.model.ResponsiveTier
import com.example.coach.core.model.VerificationStatus
import com.example.coach.core.push.rememberNotificationsBlocked
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.startLabel
import com.example.coach.core.time.timeLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachErrorScreen
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.components.CoachPagerDots
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachPhotoViewer
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.components.CoachSnackbar
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.placeLabel
import com.example.coach.feature.reviews.ReviewItem
import com.example.coach.rememberShareText
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone

// ── Display helpers ──────────────────────────────────────────────────────────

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

// Gradient pairs for hero pages (no image-loading library in project).
// Indexed by (pageIndex % heroGradients.size) to cycle without crashing.
private val heroGradients: List<Pair<Color, Color>> = listOf(
    Pair(Color(0xFF667EEA), Color(0xFF764BA2)),
    Pair(Color(0xFFF093FB), Color(0xFFF5576C)),
    Pair(Color(0xFF4FACFE), Color(0xFF00F2FE)),
    Pair(Color(0xFF43E97B), Color(0xFF38F9D7)),
    Pair(Color(0xFFFA709A), Color(0xFFFEE140))
)

// ── Public screen entry-point ─────────────────────────────────────────────────

@Composable
fun CoachDetailScreen(
    state: CoachDetailContract.State,
    onIntent: (CoachDetailContract.Intent) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CoachTheme.colors.backgroundMain)
    ) {
        when {
            state.isLoading && state.coach == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CoachTheme.colors.brandPrimary)
                }
            }
            state.error != null && state.coach == null -> {
                CoachErrorScreen(
                    message = state.error,
                    onRetry = { onIntent(CoachDetailContract.Intent.Refresh) }
                )
            }
            state.coach != null -> {
                CoachDetailContent(
                    state = state,
                    coach = state.coach!!, // null-checked by the when branch above
                    onIntent = onIntent
                )
            }
        }

        // Global snackbar — always on top, matches CoachBaseScreen placement.
        CoachSnackbar(
            hostState = CoachSnackbarManager.hostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = CoachTheme.spacing.medium)
        )
    }
}

// ── Main content (only rendered when coach is non-null) ───────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachDetailContent(
    state: CoachDetailContract.State,
    coach: Coach,
    onIntent: (CoachDetailContract.Intent) -> Unit
) {
    val pagerPageCount = maxOf(1, coach.photoGallery.size)
    val pagerState = rememberPagerState(initialPage = state.heroPage) { pagerPageCount }
    val shareText = rememberShareText()
    val clipboardManager = LocalClipboardManager.current

    // Report pager page changes → VM so state stays the source of truth.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onIntent(CoachDetailContract.Intent.OnHeroPageChanged(page))
        }
    }
    // Sync VM heroPage → pager (guards against external programmatic navigation).
    LaunchedEffect(state.heroPage) {
        if (pagerState.currentPage != state.heroPage) {
            pagerState.animateScrollToPage(state.heroPage)
        }
    }

    var openPhoto by remember { mutableStateOf<String?>(null) }
    openPhoto?.let {
        CoachPhotoViewer(
            photoRef = it,
            contentDescription = "${coach.name}'s portfolio photo",
            onDismiss = { openPhoto = null }
        )
    }

    val sp = CoachTheme.spacing

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Scrollable body ──────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 96.dp) // reserve height for sticky bar
        ) {
            // ① Hero: HorizontalPager — the coach's portfolio photos when they
            //    have posted any; otherwise a low gradient, as the coach's
            //    own photo is on the card right below.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (coach.photoGallery.isEmpty()) 180.dp else 300.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val photoRef = coach.photoGallery.getOrNull(page)
                    CoachPhoto(
                        photoRef = photoRef,
                        contentDescription = "${coach.name}'s portfolio photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(enabled = photoRef != null, onClickLabel = "Open") { openPhoto = photoRef }
                    ) {
                        val (startColor, endColor) = heroGradients[page % heroGradients.size]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(startColor, endColor)))
                        )
                    }
                }

                // Keeps the pager dots and interest pill readable over bright photos.
                if (coach.photoGallery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.6f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.45f)
                                )
                            )
                    )
                }

                // Circular overlay buttons — back (top-left) and share (top-right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = sp.medium, vertical = sp.small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularOverlayIconButton(
                        icon = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        onClick = { onIntent(CoachDetailContract.Intent.OnBackClicked) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(sp.small)) {
                        if (state.viewer == CoachDetailContract.Viewer.LEARNER) {
                            CircularOverlayIconButton(
                                icon = Lucide.Heart,
                                contentDescription = if (state.isSaved) "Remove from saved coaches" else "Save this coach",
                                onClick = { onIntent(CoachDetailContract.Intent.OnSaveClicked) },
                                isOn = state.isSaved
                            )
                        }
                        CircularOverlayIconButton(
                            icon = Lucide.Share2,
                            contentDescription = "Share",
                            onClick = { onIntent(CoachDetailContract.Intent.OnShareClicked) }
                        )
                    }
                }

                // Page dots — only rendered when there are multiple pages
                if (pagerPageCount > 1) {
                    CoachPagerDots(
                        pageCount = pagerPageCount,
                        currentPage = pagerState.currentPage,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = sp.medium)
                    )
                }
            }

            // ② Profile card — visually overlaps the hero's bottom by 32dp.
            //   The Box with offset(y = -32.dp) shifts the card up visually while
            //   leaving its layout footprint below the hero. The 32dp visual gap between
            //   card bottom and the first section card is intentional Playo-style spacing.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-32).dp)
                    .padding(horizontal = sp.medium)
            ) {
                // padding(top=20.dp) leaves vertical room above the card surface for the pill.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    shape = CoachTheme.shapes.extraLarge,
                    color = CoachTheme.colors.surfacePrimary,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(sp.large),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sp.small)
                    ) {
                        CoachProfileAvatar(photoRef = coach.photoUrl, name = coach.name, size = 72.dp)
                        Text(
                            text = coach.name,
                            style = CoachTheme.typography.titleLarge,
                            color = CoachTheme.colors.textPrimary
                        )
                        // Credibility/responsiveness badges — only rendered when applicable.
                        if (coach.verificationStatus == VerificationStatus.VERIFIED ||
                            coach.responsiveTier == ResponsiveTier.RESPONSIVE
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(sp.extraSmall),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (coach.verificationStatus == VerificationStatus.VERIFIED) {
                                    VerifiedBadge()
                                }
                                if (coach.responsiveTier == ResponsiveTier.RESPONSIVE) {
                                    ResponsiveBadge()
                                }
                            }
                        }
                        // Rating stars — always visible; CoachRatingStars renders "--" for null itself.
                        CoachRatingStars(
                            rating = coach.rating,
                            ratingCount = coach.ratingCount,
                            interactive = false,
                            onRatingChanged = {}
                        )
                        Text(
                            text = coach.subcategory
                                ?: state.categoryNames.firstOrNull()
                                ?: "Coach",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                        CoachDivider(modifier = Modifier.padding(vertical = sp.extraSmall))
                        KeyFacts(coach)
                    }
                }

                // Social-proof pill floats above the card's top edge.
                if (coach.interestedCount > 0) {
                    InterestPill(
                        count = coach.interestedCount,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }

            if (state.canBook) {
                SectionCard(
                    title = "Next free times",
                    modifier = Modifier.padding(horizontal = sp.medium)
                ) {
                    FreeTimes(state.freeTimes, onIntent)
                }
                Spacer(Modifier.height(sp.medium))
            }
            if (state.canAskForAlert) {
                FreeTimeAlert(state, coach, onIntent, Modifier.padding(horizontal = sp.medium))
                Spacer(Modifier.height(sp.medium))
            }

            // ③ About {name}
            SectionCard(
                title = "About ${coach.name}",
                modifier = Modifier.padding(horizontal = sp.medium)
            ) {
                Text(
                    text = coach.bio,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }

            Spacer(Modifier.height(sp.medium))

            // ④ About the Sessions
            val sessionRows: List<Pair<ImageVector, String>> = buildList {
                if (coach.sessionDays.isNotEmpty()) {
                    add(
                        Lucide.Calendar to
                            coach.sessionDays.joinToString(", ") { it.displayName() }
                    )
                }
                if (coach.audienceTypes.isNotEmpty()) {
                    add(
                        Lucide.Users to
                            coach.audienceTypes.joinToString(", ") { it.displayName() }
                    )
                }
                if (coach.batchTypes.isNotEmpty()) {
                    add(
                        Lucide.BookOpen to
                            coach.batchTypes.joinToString(", ") { it.displayName() }
                    )
                }
                add(Lucide.MapPin to coach.location)
            }

            SectionCard(
                title = "About the Sessions",
                modifier = Modifier.padding(horizontal = sp.medium)
            ) {
                sessionRows.forEachIndexed { index, (icon, value) ->
                    if (index > 0) {
                        CoachDivider(modifier = Modifier.padding(vertical = sp.small))
                    }
                    DetailInfoRow(icon = icon, value = value)
                }
            }

            Spacer(Modifier.height(sp.medium))

            // ⑤ Certifications (only when the coach has listed any)
            if (coach.certifications.isNotEmpty()) {
                SectionCard(
                    title = "Certifications",
                    modifier = Modifier.padding(horizontal = sp.medium)
                ) {
                    coach.certifications.forEachIndexed { index, certification ->
                        if (index > 0) {
                            CoachDivider(modifier = Modifier.padding(vertical = sp.small))
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sp.extraSmall)
                        ) {
                            Text(
                                text = certification.name,
                                style = CoachTheme.typography.titleMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                            Text(
                                text = certification.issuer,
                                style = CoachTheme.typography.bodyMedium,
                                color = CoachTheme.colors.textSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(sp.medium))
            }

            // ⑥ Fee & Packages
            SectionCard(
                title = "Fee & Packages",
                modifier = Modifier.padding(horizontal = sp.medium)
            ) {
                if (coach.packages.isEmpty()) {
                    DetailInfoRow(
                        icon = Lucide.IndianRupee,
                        value = "₹${coach.pricePerSession} per session"
                    )
                } else {
                    coach.packages.forEachIndexed { index, pkg ->
                        if (index > 0) {
                            CoachDivider(modifier = Modifier.padding(vertical = sp.small))
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sp.extraSmall)
                        ) {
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
                            pkg.note?.let { note ->
                                Text(
                                    text = note,
                                    style = CoachTheme.typography.labelSmall,
                                    color = CoachTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(sp.medium))

            // ⑦ Reviews (only when non-empty)
            if (state.reviews.isNotEmpty()) {
                SectionCard(
                    title = "Reviews",
                    modifier = Modifier.padding(horizontal = sp.medium)
                ) {
                    state.reviews.forEachIndexed { index, review ->
                        if (index > 0) {
                            CoachDivider(modifier = Modifier.padding(vertical = sp.small))
                        }
                        ReviewItem(review, replyTitle = "${coach.name}'s answer")
                    }
                }
                Spacer(Modifier.height(sp.medium))
            }
        }

        // ── ⑧ Sticky bottom bar — always visible, content scrolls behind it ──
        CoachStickyBottomBar(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            when (state.viewer) {
                CoachDetailContract.Viewer.LEARNER -> ContactActions(state, coach, onIntent)
                CoachDetailContract.Viewer.OWNER -> CoachButton(
                    text = "Share my page",
                    onClick = { onIntent(CoachDetailContract.Intent.OnShareClicked) },
                    modifier = Modifier.weight(1f)
                )
                CoachDetailContract.Viewer.OTHER_COACH -> Text(
                    text = "To book or write, switch to learning on your profile",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── ⑨ Share sheet ────────────────────────────────────────────────────
        if (state.isShareSheetOpen) {
            CoachModalBottomSheet(
                onDismissRequest = { onIntent(CoachDetailContract.Intent.OnShareSheetDismissed) }
            ) {
                // ColumnScope — direct children form a vertical list inside the sheet.
                Text(
                    text = "Share",
                    style = CoachTheme.typography.titleLarge,
                    color = CoachTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = sp.small)
                )
                Spacer(Modifier.height(sp.large))
                // Visual-only branded preview — the same "preview card" mental model as
                // District's booking share card. This is NOT rendered to an image; the
                // actual Copy Link / Share buttons below send the address of the coach's web page.
                SharePreviewCard(
                    coach = coach,
                    categoryName = coach.subcategory ?: state.categoryNames.firstOrNull(),
                    modifier = Modifier.padding(horizontal = sp.large)
                )
                Spacer(Modifier.height(sp.large))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sp.large),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ShareOptionButton(
                        icon = Lucide.Copy,
                        label = "Copy Link",
                        onClick = {
                            clipboardManager.setText(
                                AnnotatedString(coachPageUrl(coach.id))
                            )
                            onIntent(CoachDetailContract.Intent.OnCopyLinkClicked)
                        }
                    )
                    ShareOptionButton(
                        icon = Lucide.Share2,
                        label = "Share",
                        onClick = {
                            shareText("${coach.name} on Coach: ${coachPageUrl(coach.id)}")
                            onIntent(CoachDetailContract.Intent.OnShareExternalClicked)
                        }
                    )
                }
                Spacer(Modifier.height(sp.extraLarge))
            }
        }
    }
}

// ── Private composable helpers ────────────────────────────────────────────────

/** What people compare coaches by. */
@Composable
private fun KeyFacts(coach: Coach) {
    Row(modifier = Modifier.fillMaxWidth()) {
        val years = coach.experienceYears
        KeyFact("₹${coach.pricePerSession}", "per session", Modifier.weight(1f))
        // Zero also stands for a coach who hasn't filled it in.
        if (years > 0) KeyFact(if (years == 1) "1 year" else "$years years", "experience", Modifier.weight(1f))
        KeyFact(coach.deliveryMode.placeLabel(), "sessions", Modifier.weight(1f))
    }
}

@Composable
private fun KeyFact(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = CoachTheme.typography.labelSmall,
            color = CoachTheme.colors.textSecondary
        )
    }
}

/** A tap on a time goes straight to the last step of booking it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreeTimes(times: List<Long>, onIntent: (CoachDetailContract.Intent) -> Unit) {
    val timeZone = TimeZone.currentSystemDefault()
    times.groupBy { it.dateIn(timeZone) }.forEach { (date, timesOfDay) ->
        Text(
            text = date.dateLabel(),
            style = CoachTheme.typography.labelMedium,
            color = CoachTheme.colors.textSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            modifier = Modifier.padding(bottom = CoachTheme.spacing.small)
        ) {
            timesOfDay.forEach { time ->
                CoachFilterChip(
                    label = time.timeLabel(timeZone),
                    selected = false,
                    onClick = { onIntent(CoachDetailContract.Intent.OnBookClicked(time)) },
                    // The day is only in the line above, which a screen reader may have passed long ago.
                    modifier = Modifier.semantics { contentDescription = time.startLabel(timeZone) }
                )
            }
        }
    }
    CoachInlineButton(
        text = "See all times",
        onClick = { onIntent(CoachDetailContract.Intent.OnBookClicked()) }
    )
}

/** For a coach who can't be booked right now, so that the learner doesn't have to keep looking. */
@Composable
private fun FreeTimeAlert(
    state: CoachDetailContract.State,
    coach: Coach,
    onIntent: (CoachDetailContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = coach.name.substringBefore(' ')
    val isBlocked = rememberNotificationsBlocked()
    val openSettings = rememberOpenAppSettings()
    SectionCard(
        title = if (coach.acceptingRequests) "Fully booked right now" else "Taking a break",
        modifier = modifier
    ) {
        Text(
            text = when {
                state.isAlertOn && isBlocked -> "Notifications are off on this phone. Turn them on to hear when you can book $firstName."
                state.isAlertOn -> "You'll get a notification once you can book $firstName."
                else -> "Times become free when others cancel or $firstName adds new ones."
            },
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        if (state.isAlertOn && isBlocked) {
            CoachButton(text = "Open settings", onClick = openSettings, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(CoachTheme.spacing.small))
        }
        CoachButton(
            text = if (state.isAlertOn) "Don't tell me any more" else "Tell me when a time is free",
            onClick = { onIntent(CoachDetailContract.Intent.OnAlertClicked) },
            loading = state.isSavingAlert,
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Booking and writing. A conversation that exists stays open to both, also when the coach takes nobody new. */
@Composable
private fun RowScope.ContactActions(
    state: CoachDetailContract.State,
    coach: Coach,
    onIntent: (CoachDetailContract.Intent) -> Unit
) {
    val canBook = state.canBook
    val canWrite = coach.acceptingRequests || state.threadId != null
    if (!coach.acceptingRequests) {
        Text(
            text = "Not accepting new coachees right now",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary,
            textAlign = if (canWrite) TextAlign.Start else TextAlign.Center,
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically)
        )
    }
    if (canWrite) {
        CoachButton(
            text = if (state.threadId != null) "Open chat" else "Message",
            onClick = { onIntent(CoachDetailContract.Intent.OnMessageClicked) },
            modifier = Modifier.weight(1f),
            variant = if (canBook) CoachButtonVariant.Outlined else CoachButtonVariant.Filled
        )
    }
    if (canBook) {
        Spacer(Modifier.width(CoachTheme.spacing.small))
        CoachButton(
            text = "Book a session",
            onClick = { onIntent(CoachDetailContract.Intent.OnBookClicked()) },
            modifier = Modifier.weight(1.4f)
        )
    }
}

/** Semi-transparent circular icon button overlaid on the hero image. */
@Composable
private fun CircularOverlayIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    isOn: Boolean = false
) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = if (isOn) CoachTheme.colors.brandPrimary else Color.Black.copy(alpha = 0.35f)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isOn) CoachTheme.colors.textOnPrimary else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Pill showing social proof ("N people interested"). Solid, because it sits on the coach's photo. */
@Composable
private fun InterestPill(count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CoachTheme.shapes.pill,
        color = CoachTheme.colors.feedbackSuccess
    ) {
        Text(
            text = if (count == 1) "1 person interested" else "$count people interested",
            style = CoachTheme.typography.labelSmall,
            color = CoachTheme.colors.textOnPrimary,
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.medium,
                vertical = CoachTheme.spacing.extraSmall
            )
        )
    }
}

/**
 * Small checkmark chip shown next to the coach's name when
 * [VerificationStatus.VERIFIED] — mirrors [InterestPill]'s pill/tint pattern.
 */
@Composable
private fun VerifiedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CoachTheme.shapes.pill,
        color = CoachTheme.colors.feedbackSuccess.copy(alpha = 0.12f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall),
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.small,
                vertical = CoachTheme.spacing.extraSmall
            )
        ) {
            Icon(
                imageVector = Lucide.BadgeCheck,
                contentDescription = null,
                tint = CoachTheme.colors.feedbackSuccess,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Verified",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.feedbackSuccess
            )
        }
    }
}

/**
 * "Responsive Coach" chip shown when [ResponsiveTier.RESPONSIVE] — a coarse,
 * periodically recomputed tier (Airbnb Superhost / Etsy Star Seller pattern,
 * see docs/prd-coach-visibility.md §3/§6). Deliberately no numeric time claim.
 */
@Composable
private fun ResponsiveBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CoachTheme.shapes.pill,
        color = CoachTheme.colors.feedbackInfo.copy(alpha = 0.12f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall),
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.small,
                vertical = CoachTheme.spacing.extraSmall
            )
        ) {
            Icon(
                imageVector = Lucide.Zap,
                contentDescription = null,
                tint = CoachTheme.colors.feedbackInfo,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Responsive Coach",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.feedbackInfo
            )
        }
    }
}

/**
 * Branded summary card shown inside the share sheet, above the Copy Link /
 * Share actions — the same "preview card" mental model as District-by-Zomato's
 * booking share card (see docs/prd-coach-visibility.md §6 Phase 1.4). This is
 * purely an in-app visual preview: it is NOT rendered to an image and is not
 * what gets sent by Copy Link / Share — those still send the plain deep-link
 * text exactly as before. Rendering this to a shareable PNG would need new
 * platform `expect`/`actual` code and is explicitly out of scope for this pass.
 */
@Composable
private fun SharePreviewCard(
    coach: Coach,
    categoryName: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CoachTheme.shapes.extraLarge,
        color = CoachTheme.colors.surfaceSecondary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            CoachProfileAvatar(photoRef = coach.photoUrl, name = coach.name, size = 56.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
            ) {
                Text(
                    text = coach.name,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                if (coach.verificationStatus == VerificationStatus.VERIFIED) {
                    VerifiedBadge()
                }
            }
            Text(
                text = categoryName ?: "Coach",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            CoachRatingStars(
                rating = coach.rating,
                ratingCount = coach.ratingCount,
                interactive = false,
                onRatingChanged = {}
            )
            Text(
                text = "₹${coach.pricePerSession} per session",
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.brandPrimary
            )
            CoachDivider(modifier = Modifier.padding(top = CoachTheme.spacing.extraSmall))
            Text(
                text = "Shared via Coach",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

/**
 * Rounded-extraLarge card with a [CoachTheme.typography.titleLarge] section title
 * and a generic content slot.
 */
@Composable
private fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CoachTheme.shapes.extraLarge,
        color = CoachTheme.colors.surfacePrimary,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CoachTheme.spacing.large),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            Text(
                text = title,
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            content()
        }
    }
}

/** Icon + text row used inside session/fee section cards. */
@Composable
private fun DetailInfoRow(icon: ImageVector, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = CoachTheme.colors.brandPrimary
        )
        Text(
            text = value,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Circular icon button + label used in the share sheet. */
@Composable
private fun ShareOptionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        Surface(
            modifier = Modifier
                .size(56.dp)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = CoachTheme.colors.surfaceSecondary
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = CoachTheme.colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = CoachTheme.typography.labelSmall,
            color = CoachTheme.colors.textSecondary
        )
    }
}

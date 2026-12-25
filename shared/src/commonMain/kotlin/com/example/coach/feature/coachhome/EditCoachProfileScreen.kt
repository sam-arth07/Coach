package com.example.coach.feature.coachhome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Certification
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.SessionPackage
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachProfilePhotoPicker
import com.example.coach.designsystem.components.CoachSlider
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import kotlinx.datetime.DayOfWeek

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditCoachProfileScreen(
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit
) {
    // The system's back button or gesture asks as well, but keeps its animation
    // when there is nothing to lose.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges,
        onBackCompleted = { onIntent(EditCoachProfileContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(EditCoachProfileContract.Intent.Retry) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CoachTheme.spacing.small, vertical = CoachTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(EditCoachProfileContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                Text(
                    text = "Edit profile",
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
                    .verticalScroll(rememberScrollState())
            ) {
                CoachProfilePhotoPicker(
                    photoRef = state.photoRef,
                    name = state.name,
                    isUploading = state.isUploadingProfilePhoto,
                    onPick = { onIntent(EditCoachProfileContract.Intent.OnProfilePhotoPicked(it)) },
                    modifier = Modifier.fillMaxWidth()
                )

                SectionTitle("Full name")
                CoachTextField(
                    value = state.name,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNameChanged(it)) },
                    placeholder = "Your name as coachees will see it"
                )

                SectionDivider()

                SectionTitle("Portfolio photos")
                Text(
                    text = "Shown as the photo carousel coachees see on your page.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                if (state.galleryRefs.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                        itemsIndexed(state.galleryRefs) { index, ref ->
                            GalleryThumbnail(
                                photoRef = ref,
                                onRemove = {
                                    onIntent(EditCoachProfileContract.Intent.OnRemovePhotoClicked(index))
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(CoachTheme.spacing.small))
                }
                PhotoPickerButton(
                    isUploading = state.isUploadingPhotos,
                    onPicked = { onIntent(EditCoachProfileContract.Intent.OnPhotosPicked(it)) }
                )

                SectionDivider()

                SectionTitle("Bio")
                CoachTextField(
                    value = state.bio,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnBioChanged(it)) },
                    placeholder = "Tell coachees who you are, what you teach, and how you teach it",
                    singleLine = false
                )

                SectionDivider()

                SectionTitle("What do you teach?")
                state.allCategories.forEach { category ->
                    CoachCheckbox(
                        checked = category.id in state.selectedCategoryIds,
                        onCheckedChange = {
                            onIntent(EditCoachProfileContract.Intent.OnCategoryToggled(category.id))
                        },
                        label = category.name,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SectionDivider()

                SectionTitle("Experience")
                Text(
                    text = if (state.experienceYears > 0) {
                        "${state.experienceYears} year${if (state.experienceYears == 1) "" else "s"}"
                    } else {
                        "Slide to set your years of experience"
                    },
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                CoachSlider(
                    value = state.experienceYears.toFloat(),
                    onValueChange = {
                        onIntent(EditCoachProfileContract.Intent.OnExperienceChanged(it.toInt()))
                    },
                    valueRange = 0f..30f
                )

                SectionDivider()

                SectionTitle("Price per session")
                CoachTextField(
                    value = state.priceText,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnPriceChanged(it)) },
                    placeholder = "e.g. 500",
                    label = "₹ per session",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                SectionDivider()

                SectionTitle("How you deliver sessions")
                Text(
                    text = "Required to appear in coachee search — coachees filter by this.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    DeliveryMode.entries.forEach { mode ->
                        CoachFilterChip(
                            label = mode.displayLabel(),
                            selected = mode == state.deliveryMode,
                            onClick = { onIntent(EditCoachProfileContract.Intent.OnDeliveryModeChanged(mode)) }
                        )
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.medium))

                CoachTextField(
                    value = state.subcategory,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnSubcategoryChanged(it)) },
                    placeholder = "e.g. Hatha Yoga",
                    label = "Subcategory (optional)"
                )

                Spacer(Modifier.height(CoachTheme.spacing.medium))

                CoachTextField(
                    value = state.location,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnLocationChanged(it)) },
                    placeholder = "e.g. Koramangala, Bengaluru",
                    label = "Location"
                )

                SectionDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionTitle("Availability")
                        Text(
                            text = "I'm currently accepting new coachees",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                    CoachSwitch(
                        checked = state.availabilityEnabled,
                        onCheckedChange = {
                            onIntent(EditCoachProfileContract.Intent.OnAvailabilityToggled)
                        }
                    )
                }

                SectionDivider()

                // ── Packages ────────────────────────────────────────────────
                SectionTitle("Packages")
                state.packages.forEachIndexed { index, pkg ->
                    PackageCard(
                        pkg = pkg,
                        onRemove = { onIntent(EditCoachProfileContract.Intent.OnRemovePackageClicked(index)) }
                    )
                    Spacer(Modifier.height(CoachTheme.spacing.small))
                }

                // Add-package form
                CoachTextField(
                    value = state.newPackageName,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewPackageNameChanged(it)) },
                    label = "Package name",
                    placeholder = "e.g. Yoga for beginners"
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    CoachTextField(
                        value = state.newPackageHourly,
                        onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewPackageHourlyChanged(it)) },
                        label = "₹/hr",
                        placeholder = "e.g. 499",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    CoachTextField(
                        value = state.newPackageMonthly,
                        onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewPackageMonthlyChanged(it)) },
                        label = "₹/month",
                        placeholder = "e.g. 9000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(CoachTheme.spacing.small))
                CoachTextField(
                    value = state.newPackageNote,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewPackageNoteChanged(it)) },
                    label = "Note (optional)",
                    placeholder = "e.g. Includes equipment"
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                CoachButton(
                    text = "Add package",
                    onClick = { onIntent(EditCoachProfileContract.Intent.OnAddPackageClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionDivider()

                // ── Certifications ───────────────────────────────────────────
                SectionTitle("Certifications")
                Text(
                    text = "Credential badges coachees see as trust signals on your public profile.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                state.certifications.forEachIndexed { index, certification ->
                    CertificationCard(
                        certification = certification,
                        onRemove = { onIntent(EditCoachProfileContract.Intent.OnRemoveCertificationClicked(index)) }
                    )
                    Spacer(Modifier.height(CoachTheme.spacing.small))
                }

                // Add-certification form
                CoachTextField(
                    value = state.newCertificationName,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewCertificationNameChanged(it)) },
                    label = "Certification name",
                    placeholder = "e.g. Certified Personal Trainer"
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                CoachTextField(
                    value = state.newCertificationIssuer,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNewCertificationIssuerChanged(it)) },
                    label = "Issuing body",
                    placeholder = "e.g. ACE"
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                CoachButton(
                    text = "Add certification",
                    onClick = { onIntent(EditCoachProfileContract.Intent.OnAddCertificationClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionDivider()

                // ── Session days ─────────────────────────────────────────────
                SectionTitle("Session days")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        CoachFilterChip(
                            label = day.shortLabel(),
                            selected = day in state.selectedSessionDays,
                            onClick = { onIntent(EditCoachProfileContract.Intent.OnSessionDayToggled(day)) }
                        )
                    }
                }

                SectionDivider()

                // ── Who you teach ────────────────────────────────────────────
                SectionTitle("Who you teach")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    AudienceType.entries.forEach { audience ->
                        CoachFilterChip(
                            label = audience.displayLabel(),
                            selected = audience in state.selectedAudienceTypes,
                            onClick = { onIntent(EditCoachProfileContract.Intent.OnAudienceToggled(audience)) }
                        )
                    }
                }

                SectionDivider()

                // ── Class formats ─────────────────────────────────────────────
                SectionTitle("Class formats")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                ) {
                    BatchType.entries.forEach { batchType ->
                        CoachFilterChip(
                            label = batchType.displayLabel(),
                            selected = batchType in state.selectedBatchTypes,
                            onClick = { onIntent(EditCoachProfileContract.Intent.OnBatchTypeToggled(batchType)) }
                        )
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))
            }

            CoachButton(
                text = "Save profile",
                onClick = { onIntent(EditCoachProfileContract.Intent.OnSaveClicked) },
                enabled = state.canSave,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.isConfirmingDiscard) {
            CoachConfirmDialog(
                title = "Discard changes?",
                message = "What you changed here hasn't been saved.",
                confirmText = "Discard",
                dismissText = "Keep editing",
                onConfirm = { onIntent(EditCoachProfileContract.Intent.OnDiscardConfirmed) },
                onDismiss = { onIntent(EditCoachProfileContract.Intent.OnDiscardDismissed) }
            )
        }
    }
}

// ── Private helpers ──────────────────────────────────────────────────────────

@Composable
private fun PackageCard(
    pkg: SessionPackage,
    onRemove: () -> Unit
) {
    CoachCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CoachCardVariant.Outlined
    ) {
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
                    text = pkg.name,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = "₹${pkg.hourlyPrice}/hr · ₹${pkg.monthlyPrice}/mo",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                if (!pkg.note.isNullOrBlank()) {
                    Text(
                        text = pkg.note,
                        style = CoachTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Lucide.Trash2,
                    contentDescription = "Remove package",
                    modifier = Modifier.size(20.dp),
                    tint = CoachTheme.colors.feedbackError
                )
            }
        }
    }
}

@Composable
private fun CertificationCard(
    certification: Certification,
    onRemove: () -> Unit
) {
    CoachCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CoachCardVariant.Outlined
    ) {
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
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Lucide.Trash2,
                    contentDescription = "Remove certification",
                    modifier = Modifier.size(20.dp),
                    tint = CoachTheme.colors.feedbackError
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary,
        modifier = Modifier.padding(bottom = CoachTheme.spacing.small)
    )
}

@Composable
private fun SectionDivider() {
    CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.medium))
}

// ── Portfolio photo pieces ────────────────────────────────────────────────────

/** 96dp rounded thumbnail with a remove button in the top-right corner. */
@Composable
private fun GalleryThumbnail(
    photoRef: String,
    onRemove: () -> Unit
) {
    Box {
        CoachPhoto(
            photoRef = photoRef,
            contentDescription = "Portfolio photo",
            modifier = Modifier
                .size(96.dp)
                .clip(CoachTheme.shapes.medium)
                .background(CoachTheme.colors.surfaceSecondary)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.X,
                contentDescription = "Remove photo",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/** Launches the system gallery picker; peekaboo returns raw bytes cross-platform. */
@Composable
private fun PhotoPickerButton(
    isUploading: Boolean,
    onPicked: (List<ByteArray>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val pickerLauncher = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Multiple(maxSelection = 6),
        scope = scope,
        onResult = { images -> if (images.isNotEmpty()) onPicked(images) }
    )
    CoachButton(
        text = "Add photos",
        onClick = { pickerLauncher.launch() },
        variant = CoachButtonVariant.Outlined,
        enabled = !isUploading,
        loading = isUploading
    )
}

// ── Display label helpers (private to this file) ─────────────────────────────

private fun DayOfWeek.shortLabel(): String = when (this) {
    DayOfWeek.MONDAY -> "Mon"
    DayOfWeek.TUESDAY -> "Tue"
    DayOfWeek.WEDNESDAY -> "Wed"
    DayOfWeek.THURSDAY -> "Thu"
    DayOfWeek.FRIDAY -> "Fri"
    DayOfWeek.SATURDAY -> "Sat"
    DayOfWeek.SUNDAY -> "Sun"
    else -> name.take(3).lowercase().replaceFirstChar { it.uppercase() }
}

private fun DeliveryMode.displayLabel(): String = when (this) {
    DeliveryMode.REMOTE -> "Remote"
    DeliveryMode.IN_PERSON -> "In-person"
    DeliveryMode.BOTH -> "Both"
}

private fun AudienceType.displayLabel(): String = when (this) {
    AudienceType.ADULTS -> "Adults"
    AudienceType.KIDS -> "Kids"
}

private fun BatchType.displayLabel(): String = when (this) {
    BatchType.ONE_ON_ONE -> "1-on-1"
    BatchType.GROUP -> "Group"
    BatchType.ONLINE -> "Online"
}

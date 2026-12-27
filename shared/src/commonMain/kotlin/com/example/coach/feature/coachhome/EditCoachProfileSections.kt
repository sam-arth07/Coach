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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Certification
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.SessionPackage
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachPhoto
import com.example.coach.designsystem.components.CoachSlider
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher

/** The part of the form behind one step of the checklist. */
@Composable
internal fun ProfileSectionForm(
    section: ProfileSection,
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit
) {
    when (section) {
        ProfileSection.PHOTOS -> PhotosSection(state, onIntent)
        ProfileSection.BIO -> BioSection(state, onIntent)
        ProfileSection.CATEGORIES -> CategoriesSection(state, onIntent)
        ProfileSection.EXPERIENCE -> ExperienceSection(state, onIntent)
        ProfileSection.PRICING -> PriceSection(state, onIntent)
        ProfileSection.DELIVERY_MODE -> DeliverySection(state, onIntent)
        ProfileSection.AVAILABILITY -> AvailabilitySection(state, onIntent)
        ProfileSection.PACKAGES -> PackagesSection(state, onIntent)
        ProfileSection.SESSION_DAYS -> SessionHoursSection(onIntent)
    }
}

@Composable
private fun PhotosSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
            onPick = { onIntent(EditCoachProfileContract.Intent.OnPhotosPicked(it)) }
        )
    }
}

@Composable
private fun BioSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
        SectionTitle("Bio")
        CoachTextField(
            value = state.bio,
            onValueChange = { onIntent(EditCoachProfileContract.Intent.OnBioChanged(it)) },
            placeholder = "Tell coachees who you are, what you teach, and how you teach it",
            singleLine = false
        )
    }
}

@Composable
private fun CategoriesSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
        Spacer(Modifier.height(CoachTheme.spacing.medium))

        CoachTextField(
            value = state.subcategory,
            onValueChange = { onIntent(EditCoachProfileContract.Intent.OnSubcategoryChanged(it)) },
            placeholder = "e.g. Hatha Yoga",
            label = "Subcategory (optional)"
        )
    }
}

@Composable
private fun ExperienceSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
    }
}

@Composable
private fun PriceSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
        SectionTitle("Price per session")
        CoachTextField(
            value = state.priceText,
            onValueChange = { onIntent(EditCoachProfileContract.Intent.OnPriceChanged(it)) },
            placeholder = "e.g. 500",
            label = "₹ per session",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeliverySection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
            value = state.location,
            onValueChange = { onIntent(EditCoachProfileContract.Intent.OnLocationChanged(it)) },
            placeholder = "e.g. Koramangala, Bengaluru",
            label = "Location"
        )
    }
}

@Composable
private fun AvailabilitySection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
    }
}

@Composable
private fun PackagesSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
    }
}

@Composable
internal fun CertificationsSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
    }
}

@Composable
private fun SessionHoursSection(onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
        SectionTitle("Session hours")
        Text(
            text = "The days and times coachees can book you.",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        CoachButton(
            text = "Set session hours",
            onClick = { onIntent(EditCoachProfileContract.Intent.OnSessionHoursClicked) },
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AudienceSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClassFormatsSection(state: EditCoachProfileContract.State, onIntent: (EditCoachProfileContract.Intent) -> Unit) {
    Column {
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
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary,
        modifier = Modifier.padding(bottom = CoachTheme.spacing.small)
    )
}

@Composable
internal fun SectionDivider() {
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
    onPick: (List<ByteArray>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val pickerLauncher = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Multiple(maxSelection = 6),
        scope = scope,
        onResult = { images -> if (images.isNotEmpty()) onPick(images) }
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

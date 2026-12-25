package com.example.coach.feature.coachhome

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Category
import com.example.coach.core.model.Certification
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.SessionPackage
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.DayOfWeek

/**
 * MVI Contract for the Edit Coach Profile Screen — a single scrollable form
 * covering every checklist section of the coach's profile.
 */
interface EditCoachProfileContract {

    /** One portfolio photo: uploaded [ref] plus the resolved [bytes] for the thumbnail. */
    data class GalleryPhoto(
        val ref: String,
        val bytes: ByteArray
    )

    data class State(
        val name: String = "",
        val bio: String = "",
        val galleryPhotos: List<GalleryPhoto> = emptyList(),
        val isUploadingPhotos: Boolean = false,
        val selectedCategoryIds: Set<String> = emptySet(),
        val subcategory: String = "",
        val deliveryMode: DeliveryMode? = null,
        val location: String = "",
        val experienceYears: Int = 0, // 0 means "not set yet"
        val priceText: String = "",
        val availabilityEnabled: Boolean = false,
        val allCategories: List<Category> = emptyList(),
        val focusSection: ProfileSection? = null,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isSaving: Boolean = false,
        // Packages
        val packages: List<SessionPackage> = emptyList(),
        val newPackageName: String = "",
        val newPackageHourly: String = "",
        val newPackageMonthly: String = "",
        val newPackageNote: String = "",
        // Session days / audience / batch
        val selectedSessionDays: Set<DayOfWeek> = emptySet(),
        val selectedAudienceTypes: Set<AudienceType> = emptySet(),
        val selectedBatchTypes: Set<BatchType> = emptySet(),
        // Certifications
        val certifications: List<Certification> = emptyList(),
        val newCertificationName: String = "",
        val newCertificationIssuer: String = ""
    )

    sealed interface Intent {
        data class Load(val section: ProfileSection?) : Intent
        data object Retry : Intent
        data class OnNameChanged(val name: String) : Intent
        data class OnBioChanged(val bio: String) : Intent

        /** Picker result from the UI layer — VM uploads and tracks the refs. */
        data class OnPhotosPicked(val images: List<ByteArray>) : Intent
        data class OnRemovePhotoClicked(val index: Int) : Intent
        data class OnCategoryToggled(val categoryId: String) : Intent
        data class OnSubcategoryChanged(val subcategory: String) : Intent
        data class OnDeliveryModeChanged(val deliveryMode: DeliveryMode) : Intent
        data class OnLocationChanged(val location: String) : Intent
        data class OnExperienceChanged(val years: Int) : Intent
        data class OnPriceChanged(val text: String) : Intent
        data object OnAvailabilityToggled : Intent
        data object OnSaveClicked : Intent
        data object OnBackClicked : Intent

        // Package draft intents
        data class OnNewPackageNameChanged(val name: String) : Intent
        data class OnNewPackageHourlyChanged(val hourly: String) : Intent
        data class OnNewPackageMonthlyChanged(val monthly: String) : Intent
        data class OnNewPackageNoteChanged(val note: String) : Intent
        data object OnAddPackageClicked : Intent
        data class OnRemovePackageClicked(val index: Int) : Intent

        // Toggle intents
        data class OnSessionDayToggled(val day: DayOfWeek) : Intent
        data class OnAudienceToggled(val audience: AudienceType) : Intent
        data class OnBatchTypeToggled(val batchType: BatchType) : Intent

        // Certification draft intents
        data class OnNewCertificationNameChanged(val name: String) : Intent
        data class OnNewCertificationIssuerChanged(val issuer: String) : Intent
        data object OnAddCertificationClicked : Intent
        data class OnRemoveCertificationClicked(val index: Int) : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}

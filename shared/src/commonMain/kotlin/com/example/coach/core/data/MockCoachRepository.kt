package com.example.coach.core.data

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Category
import com.example.coach.core.model.Certification
import com.example.coach.core.model.Coach
import com.example.coach.core.model.CoachRankingScorer
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ResponsiveTier
import com.example.coach.core.model.SessionPackage
import com.example.coach.core.model.VerificationStatus
import kotlinx.coroutines.delay
import kotlinx.datetime.DayOfWeek

/**
 * In-memory seed data. Distribution is deliberately uneven — Chess and Art
 * have no coaches, some coaches are unrated, and some have no packages — so
 * empty/placeholder states get exercised during dev.
 */
class MockCoachRepository(
    private val coachProfileRepository: CoachProfileRepository
) : CoachRepository {

    private val categories = listOf(
        Category("music", "Music"),
        Category("fitness", "Fitness"),
        Category("dance", "Dance"),
        Category("art", "Art"),
        Category("coding", "Coding"),
        Category("languages", "Languages"),
        Category("chess", "Chess")
    )

    private val weekdays = listOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )

    private val coaches = listOf(
        Coach(
            id = "c1", name = "Aarav Mehta", categoryIds = listOf("music"),
            subcategory = "Guitar", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 800, experienceYears = 7,
            bio = "Session guitarist turned teacher. I focus on getting you playing songs you love from lesson one, then layering in theory as you need it.",
            rating = 4.8, ratingCount = 24, location = "Sector 57, Gurugram",
            audienceTypes = listOf(AudienceType.ADULTS, AudienceType.KIDS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.ONLINE),
            sessionDays = weekdays + DayOfWeek.SATURDAY,
            packages = listOf(
                SessionPackage("Guitar for beginners", hourlyPrice = 800, monthlyPrice = 9000, note = "Minimum 12 classes a month recommended for steady progress."),
                SessionPackage("Songwriting intensive", hourlyPrice = 1200, monthlyPrice = 13500)
            ),
            interestedCount = 6,
            responsiveTier = ResponsiveTier.RESPONSIVE
        ),
        Coach(
            id = "c2", name = "Priya Sharma", categoryIds = listOf("music"),
            subcategory = "Hindustani vocals", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 1000, experienceYears = 12,
            bio = "Trained under Pandit Rajan Mishra. I teach khayal and light classical for beginners through advanced students.",
            rating = 5.0, ratingCount = 11, location = "Sector 45, Gurugram",
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.GROUP),
            sessionDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            packages = listOf(
                SessionPackage("Classical foundation", hourlyPrice = 1000, monthlyPrice = 11000, note = "Riyaz discipline expected between sessions.")
            ),
            interestedCount = 3,
            verificationStatus = VerificationStatus.VERIFIED
        ),
        Coach(
            id = "c3", name = "Rohan Iyer", categoryIds = listOf("fitness"),
            subcategory = "Strength training", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 600, experienceYears = 5,
            bio = "NSCA-certified trainer. Programs built around your schedule and equipment — home, gym, or park.",
            isNew = true,
            rating = null, ratingCount = 0, location = "Sector 57, Gurugram",
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.GROUP),
            sessionDays = weekdays,
            interestedCount = 2,
            certifications = listOf(Certification("NSCA-CPT", "NSCA")),
            responsiveTier = ResponsiveTier.RESPONSIVE
        ),
        Coach(
            id = "c4", name = "Ananya Rao", categoryIds = listOf("fitness"),
            subcategory = "Yoga", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 500, experienceYears = 9,
            bio = "RYT-500 yoga teacher. Hatha and vinyasa with a strong focus on breath work and mobility.",
            rating = 4.6, ratingCount = 38, location = "Sector 50, Gurugram",
            audienceTypes = listOf(AudienceType.ADULTS, AudienceType.KIDS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.GROUP, BatchType.ONLINE),
            sessionDays = weekdays + DayOfWeek.SUNDAY,
            packages = listOf(
                SessionPackage("Yoga for kids & youth", hourlyPrice = 199, monthlyPrice = 5000, note = "Minimum 30 classes for visible flexibility gains."),
                SessionPackage("Therapeutic yoga 1-on-1", hourlyPrice = 500, monthlyPrice = 12000)
            ),
            interestedCount = 6,
            certifications = listOf(Certification("RYT-500", "Yoga Alliance")),
            verificationStatus = VerificationStatus.VERIFIED,
            responsiveTier = ResponsiveTier.RESPONSIVE
        ),
        Coach(
            id = "c5", name = "Vikram Nair", categoryIds = listOf("fitness"),
            subcategory = "Running", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 450, experienceYears = 4,
            bio = "Marathon coach. Couch-to-5k through sub-4 marathon plans, with weekly track sessions.",
            rating = 1.0, ratingCount = 1, location = "Sector 29, Gurugram",
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.GROUP),
            sessionDays = listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            interestedCount = 0
        ),
        Coach(
            id = "c6", name = "Meera Krishnan", categoryIds = listOf("dance"),
            subcategory = "Bharatanatyam", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 700, experienceYears = 15,
            bio = "Performing artist with 15 years of stage experience. Structured arangetram preparation available.",
            rating = 4.9, ratingCount = 17, location = "DLF Phase 3, Gurugram",
            audienceTypes = listOf(AudienceType.KIDS, AudienceType.ADULTS),
            batchTypes = listOf(BatchType.GROUP, BatchType.ONE_ON_ONE),
            sessionDays = listOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
            packages = listOf(
                SessionPackage("Arangetram preparation", hourlyPrice = 700, monthlyPrice = 8000, note = "Two-year committed track; stage costs separate.")
            ),
            interestedCount = 4
        ),
        Coach(
            id = "c7", name = "Kabir Singh", categoryIds = listOf("dance", "fitness"),
            subcategory = "Hip hop", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 550, experienceYears = 6,
            bio = "Battle dancer and choreographer. Classes double as a serious cardio workout.",
            isNew = true,
            rating = null, ratingCount = 0, location = "Sector 14, Gurugram",
            audienceTypes = listOf(AudienceType.KIDS, AudienceType.ADULTS),
            batchTypes = listOf(BatchType.GROUP, BatchType.ONLINE),
            sessionDays = weekdays,
            interestedCount = 1
        ),
        Coach(
            id = "c8", name = "Sneha Patil", categoryIds = listOf("coding"),
            subcategory = "Android development", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 1200, experienceYears = 8,
            bio = "Senior Android engineer. Kotlin, Compose, and interview prep — project-based learning, no slide decks.",
            rating = 4.7, ratingCount = 9, location = "Online",
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.ONLINE),
            sessionDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY),
            packages = listOf(
                SessionPackage("Compose bootcamp", hourlyPrice = 1200, monthlyPrice = 14000, note = "Ship a portfolio app in 8 weeks."),
                SessionPackage("Interview prep sprint", hourlyPrice = 1500, monthlyPrice = 16000)
            ),
            interestedCount = 8,
            certifications = listOf(
                Certification("Associate Android Developer", "Google"),
                Certification("Kotlin Certified Developer", "JetBrains")
            ),
            verificationStatus = VerificationStatus.VERIFIED,
            responsiveTier = ResponsiveTier.RESPONSIVE
        ),
        Coach(
            id = "c9", name = "Arjun Desai", categoryIds = listOf("coding"),
            subcategory = "Python & data", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 900, experienceYears = 6,
            bio = "Data engineer by day. I teach Python from scratch through pandas and building your first ML model.",
            rating = null, ratingCount = 0, location = "Online",
            audienceTypes = listOf(AudienceType.ADULTS, AudienceType.KIDS),
            batchTypes = listOf(BatchType.ONLINE, BatchType.GROUP),
            sessionDays = listOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            interestedCount = 0
        ),
        Coach(
            id = "c10", name = "Elena D'Souza", categoryIds = listOf("languages"),
            subcategory = "Spanish", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 650, experienceYears = 10,
            bio = "DELE-certified instructor. Conversational Spanish from day one — grammar comes along for the ride.",
            rating = 4.3, ratingCount = 21, location = "Online",
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.ONE_ON_ONE, BatchType.ONLINE),
            sessionDays = weekdays,
            packages = listOf(
                SessionPackage("Conversational Spanish", hourlyPrice = 650, monthlyPrice = 7500, note = "A2 in ~4 months at 3 sessions a week.")
            ),
            interestedCount = 5,
            certifications = listOf(Certification("DELE", "Instituto Cervantes")),
            responsiveTier = ResponsiveTier.RESPONSIVE
        )
    )

    override suspend fun getCategories(): List<Category> {
        delay(400)
        return categories
    }

    override suspend fun getAllCoaches(): List<Coach> {
        delay(500)
        return coaches
    }

    override suspend fun getFeaturedCoaches(): List<Coach> {
        delay(600)
        return coaches.filter { it.experienceYears >= 7 }
    }

    override suspend fun getCoachesByCategory(categoryId: String): List<Coach> {
        delay(500)
        return coaches.filter { categoryId in it.categoryIds }
    }

    override suspend fun getRankedCoaches(categoryId: String?): List<Coach> {
        delay(500)
        val filtered = if (categoryId != null) {
            coaches.filter { categoryId in it.categoryIds }
        } else {
            coaches
        }
        // Score once per coach up front — sortedByDescending{} would otherwise
        // re-invoke the selector on every comparison during the sort.
        return filtered
            .map { it to CoachRankingScorer.score(it) }
            .sortedByDescending { (_, score) -> score }
            .map { (coach, _) -> coach }
    }

    override suspend fun getCoachById(id: String): Coach? {
        delay(400)
        val coach = coaches.find { it.id == id } ?: return null
        // Mock-only seam: there is no backend, so every coach listing is backed
        // by the single signed-in demo account. Overlay its portfolio refs,
        // certifications, and verification status so a coach previewing "their"
        // own listing sees their profile edits reflected on the coachee-side
        // detail page. responsiveTier is intentionally NOT overlaid — it's an
        // admin/platform-computed tier (see CoachCredibility.kt), not something
        // a coach sets on their own profile, so CoachProfile has no such field.
        // A real API returns these fields per coach and this block disappears.
        val profile = coachProfileRepository.profile.value
        return coach.copy(
            photoGallery = profile.galleryRefs.ifEmpty { coach.photoGallery },
            certifications = profile.certifications.ifEmpty { coach.certifications },
            verificationStatus = if (profile.verificationStatus != VerificationStatus.NONE) {
                profile.verificationStatus
            } else {
                coach.verificationStatus
            }
        )
    }

    override suspend fun searchCoaches(query: String): List<Coach> {
        delay(300)
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return coaches.filter { coach ->
            coach.name.contains(q, ignoreCase = true) ||
                coach.subcategory?.contains(q, ignoreCase = true) == true ||
                coach.categoryIds.any { id ->
                    categories.find { it.id == id }?.name?.contains(q, ignoreCase = true) == true
                }
        }
    }
}

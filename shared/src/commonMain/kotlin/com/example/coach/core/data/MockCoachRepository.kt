package com.example.coach.core.data

import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import kotlinx.coroutines.delay

/**
 * In-memory seed data. Distribution is deliberately uneven — Chess and Art
 * have no coaches — so category empty states get exercised during dev.
 */
class MockCoachRepository : CoachRepository {

    private val categories = listOf(
        Category("music", "Music"),
        Category("fitness", "Fitness"),
        Category("dance", "Dance"),
        Category("art", "Art"),
        Category("coding", "Coding"),
        Category("languages", "Languages"),
        Category("chess", "Chess")
    )

    private val coaches = listOf(
        Coach(
            id = "c1", name = "Aarav Mehta", categoryIds = listOf("music"),
            subcategory = "Guitar", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 800, experienceYears = 7,
            bio = "Session guitarist turned teacher. I focus on getting you playing songs you love from lesson one, then layering in theory as you need it."
        ),
        Coach(
            id = "c2", name = "Priya Sharma", categoryIds = listOf("music"),
            subcategory = "Hindustani vocals", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 1000, experienceYears = 12,
            bio = "Trained under Pandit Rajan Mishra. I teach khayal and light classical for beginners through advanced students."
        ),
        Coach(
            id = "c3", name = "Rohan Iyer", categoryIds = listOf("fitness"),
            subcategory = "Strength training", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 600, experienceYears = 5,
            bio = "NSCA-certified trainer. Programs built around your schedule and equipment — home, gym, or park.",
            isNew = true
        ),
        Coach(
            id = "c4", name = "Ananya Rao", categoryIds = listOf("fitness"),
            subcategory = "Yoga", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 500, experienceYears = 9,
            bio = "RYT-500 yoga teacher. Hatha and vinyasa with a strong focus on breath work and mobility."
        ),
        Coach(
            id = "c5", name = "Vikram Nair", categoryIds = listOf("fitness"),
            subcategory = "Running", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 450, experienceYears = 4,
            bio = "Marathon coach. Couch-to-5k through sub-4 marathon plans, with weekly track sessions."
        ),
        Coach(
            id = "c6", name = "Meera Krishnan", categoryIds = listOf("dance"),
            subcategory = "Bharatanatyam", deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 700, experienceYears = 15,
            bio = "Performing artist with 15 years of stage experience. Structured arangetram preparation available."
        ),
        Coach(
            id = "c7", name = "Kabir Singh", categoryIds = listOf("dance", "fitness"),
            subcategory = "Hip hop", deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 550, experienceYears = 6,
            bio = "Battle dancer and choreographer. Classes double as a serious cardio workout.",
            isNew = true
        ),
        Coach(
            id = "c8", name = "Sneha Patil", categoryIds = listOf("coding"),
            subcategory = "Android development", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 1200, experienceYears = 8,
            bio = "Senior Android engineer. Kotlin, Compose, and interview prep — project-based learning, no slide decks."
        ),
        Coach(
            id = "c9", name = "Arjun Desai", categoryIds = listOf("coding"),
            subcategory = "Python & data", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 900, experienceYears = 6,
            bio = "Data engineer by day. I teach Python from scratch through pandas and building your first ML model."
        ),
        Coach(
            id = "c10", name = "Elena D'Souza", categoryIds = listOf("languages"),
            subcategory = "Spanish", deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 650, experienceYears = 10,
            bio = "DELE-certified instructor. Conversational Spanish from day one — grammar comes along for the ride."
        )
    )

    override suspend fun getCategories(): List<Category> {
        delay(400)
        return categories
    }

    override suspend fun getFeaturedCoaches(): List<Coach> {
        delay(600)
        return coaches.filter { it.experienceYears >= 7 }
    }

    override suspend fun getCoachesByCategory(categoryId: String): List<Coach> {
        delay(500)
        return coaches.filter { categoryId in it.categoryIds }
    }

    override suspend fun getCoachById(id: String): Coach? {
        delay(400)
        return coaches.find { it.id == id }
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

package com.example.coach.core.data

/**
 * Stores and serves profile images by opaque reference.
 *
 * UI and profile models only ever hold the [String] ref returned by [upload]
 * (e.g. "img://profile/1" today, a CDN URL later). Swapping the mock for a
 * real remote implementation must not touch any consumer.
 */
interface ProfileImageRepository {
    /** Persists [bytes] and returns an opaque reference to fetch them later. */
    suspend fun upload(bytes: ByteArray): String

    /** Resolves a ref from [upload]; null when unknown or not yet synced. */
    suspend fun load(ref: String): ByteArray?
}

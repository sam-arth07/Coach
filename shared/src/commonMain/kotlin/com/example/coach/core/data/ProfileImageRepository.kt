package com.example.coach.core.data

/**
 * Stores photos and hands back an opaque reference to each.
 *
 * Profiles and messages hold only the ref. To show one, pass it to
 * [com.example.coach.designsystem.components.CoachPhoto], which downloads and
 * caches it; ViewModels never handle downloaded photo bytes.
 */
interface ProfileImageRepository {
    /** Uploads a JPEG and returns the ref to save on a profile or send in a chat. */
    suspend fun upload(bytes: ByteArray): String
}

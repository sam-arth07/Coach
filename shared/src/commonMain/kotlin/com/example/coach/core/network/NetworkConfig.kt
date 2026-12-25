package com.example.coach.core.network

enum class ApiEnvironment { LOCAL, PREPROD, PROD }

/**
 * Loopback address per platform runtime — the Android emulator can't resolve
 * "localhost" back to the host machine (needs the emulator's NAT alias),
 * while the iOS simulator shares the host's network stack directly. Physical
 * devices need [NetworkConfig.environment] pointed at PREPROD/PROD instead.
 */
expect fun localBackendBaseUrl(): String

object NetworkConfig {
    /**
     * Master switch for [com.example.coach.di.appModule]: true binds every
     * repository to its Remote implementation against [baseUrl]; false keeps
     * the original in-memory Mock*Repository set for UI-only iteration
     * without a backend running.
     */
    var useRemoteBackend: Boolean = true

    /** PREPROD works on any phone. Use LOCAL to try backend changes running on this computer. */
    var environment: ApiEnvironment = ApiEnvironment.PREPROD

    /** The `coach-backend` service on Render. It deploys that repo's master by itself. */
    var preprodBaseUrl: String = "https://coach-backend-trin.onrender.com"

    // There is no prod backend yet.
    var prodBaseUrl: String = ""

    val baseUrl: String
        get() = when (environment) {
            ApiEnvironment.LOCAL -> localBackendBaseUrl()
            ApiEnvironment.PREPROD -> preprodBaseUrl.ifBlank {
                error("NetworkConfig.preprodBaseUrl not set")
            }
            ApiEnvironment.PROD -> prodBaseUrl.ifBlank {
                error("NetworkConfig.prodBaseUrl not set")
            }
        }
}

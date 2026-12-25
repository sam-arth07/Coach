package com.example.coach.core.network

/**
 * The address for a photo ref or upload link from the backend. One starting with
 * "/" is served by the backend itself; anything else is already complete.
 */
fun mediaUrl(ref: String, baseUrl: () -> String = { NetworkConfig.baseUrl }): String =
    if (ref.startsWith("/")) baseUrl().trimEnd('/') + ref else ref

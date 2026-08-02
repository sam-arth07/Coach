package com.example.coach.core.network

// The iOS simulator shares the host machine's network stack, unlike Android's emulator.
actual fun localBackendBaseUrl(): String = "http://localhost:8080"

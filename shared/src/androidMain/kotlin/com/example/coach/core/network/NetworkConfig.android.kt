package com.example.coach.core.network

// 10.0.2.2 is the Android emulator's alias for the host machine's loopback.
actual fun localBackendBaseUrl(): String = "http://10.0.2.2:8080"

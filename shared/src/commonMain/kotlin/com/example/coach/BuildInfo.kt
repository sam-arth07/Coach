package com.example.coach

/**
 * Runtime build flags, set by each platform entry point before the UI starts
 * (Android: CoachApp.onCreate, iOS: MainViewController). Lives in commonMain
 * because the shared module can't rely on BuildConfig existing on all targets.
 */
object BuildInfo {
    var isDebug: Boolean = false
}

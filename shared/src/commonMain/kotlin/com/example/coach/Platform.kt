package com.example.coach

import androidx.compose.runtime.Composable

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

/**
 * Platform-specific styling for system bars (status bar, navigation bar).
 * @param isDark Whether the current theme is dark.
 */
@Composable
expect fun SystemAppearance(isDark: Boolean)

/**
 * Returns a lambda that triggers the platform's native share sheet for the
 * given text. Composable so that Android can capture [LocalContext] at
 * call-site; the returned lambda is stable and safe to call from click handlers.
 *
 * Usage (in a Screen composable):
 * ```
 * val shareText = rememberShareText()
 * ShareOptionButton { shareText(coachPageUrl(id)) }
 * ```
 */
@Composable
expect fun rememberShareText(): (String) -> Unit

/** Something to put in the phone's calendar. */
data class CalendarEvent(
    val title: String,
    val startsAtEpochMs: Long,
    val endsAtEpochMs: Long,
    val location: String,
    val notes: String
)

/**
 * Returns a lambda that opens the phone's own screen for a new event, filled in,
 * where the person saves it. That needs no permission. It returns false when the
 * phone has no calendar app.
 */
@Composable
expect fun rememberAddToCalendar(): (CalendarEvent) -> Boolean

/**
 * How large the photo picker leaves a picture that has to stay readable, about 2000 pixels on
 * its long side. Its two versions measure differently, so they need different numbers.
 */
expect val readablePhotoSize: Int

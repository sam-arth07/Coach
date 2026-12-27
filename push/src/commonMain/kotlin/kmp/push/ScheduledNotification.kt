package kmp.push

import kotlin.time.Clock

/**
 * A notification that the phone shows by itself at a set time, also without a connection.
 *
 * @param id the server can take it back with this, see push/README.md. It is not shown again after that.
 * @param validUntilEpochMs Android can be late to save battery. From this time on it isn't shown any more.
 * @param data what [Push.opened] gives when it is tapped. Keys must not start with "google.", "gcm." or "push.".
 */
data class ScheduledNotification(
    val id: String,
    val atEpochMs: Long,
    val validUntilEpochMs: Long,
    val title: String,
    val body: String,
    val data: Map<String, String> = emptyMap()
)

/** iOS keeps no more than 64 for an app. */
private const val MAX_SCHEDULED = 60

/** How many ids the server took back are remembered. */
private const val MAX_TAKEN_BACK = 60

/**
 * What to schedule out of these, soonest first, and no more than a phone keeps. Those whose time has
 * passed are left out, unless they are [pending]: Android can be late.
 */
internal fun List<ScheduledNotification>.toSchedule(
    takenBack: List<String>,
    pending: Set<String> = emptySet(),
    nowEpochMs: Long = Clock.System.now().toEpochMilliseconds()
): List<ScheduledNotification> =
    filter { it.id !in takenBack && (it.atEpochMs > nowEpochMs || (it.id in pending && it.validUntilEpochMs > nowEpochMs)) }
        .sortedBy { it.atEpochMs }
        .take(MAX_SCHEDULED)

/** The ids the server took back, with [id] as the newest. */
internal fun List<String>.andTakenBack(id: String): List<String> = (this - id + id).takeLast(MAX_TAKEN_BACK)

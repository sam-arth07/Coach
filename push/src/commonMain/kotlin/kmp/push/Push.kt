package kmp.push

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Push notifications through Firebase Cloud Messaging, and ones the phone shows
 * by itself, for any app. See push/README.md for how to add it to one.
 *
 * Without a Firebase configuration only the second kind works. Until the platform
 * side is installed, every function here does nothing.
 */
object Push {
    internal var platform: PushPlatform? = null

    /** Every id Firebase reports for this installation. Notifications are addressed to it. */
    private val deviceIds = MutableSharedFlow<String>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    // Holds a tap that started the app until the app is ready to act on it.
    private val taps = Channel<Map<String, String>>(Channel.CONFLATED)

    /** The data of each notification that is tapped. Meant for one collector. */
    val opened: Flow<Map<String, String>> = taps.receiveAsFlow()

    /**
     * Whether to show a notification that arrives while the app is on screen,
     * given its data. Called on any thread. When the app isn't on screen, the
     * system always shows them.
     */
    var showInForeground: (Map<String, String>) -> Boolean = { true }

    /**
     * Asks once for permission to show notifications, if the system wants that.
     * Call it where the user can see why, not at the first launch.
     */
    fun requestPermission() {
        platform?.requestPermission()
    }

    /**
     * Whether the user turned notifications off, so that only they can turn them on again, in
     * the phone's settings. False before they were asked. They can change it whenever the app isn't
     * on screen, so check again when it returns.
     */
    suspend fun isBlocked(): Boolean = platform?.isBlocked() == true

    /**
     * Has the phone show these by itself, instead of all it was given before. Those whose time
     * has passed are left out, and so are those the server took back. Pass an empty list when someone signs out.
     */
    fun schedule(notifications: List<ScheduledNotification>) {
        platform?.schedule(notifications)
    }

    /**
     * Keeps this device registered for whoever is signed in. Call it once per process.
     *
     * @param userId the signed-in user, null once nobody is. It must emit nothing
     * while that isn't known yet: null ends the registration.
     * @param upload tells the server that the current user can be reached at this
     * device id. Failures are tried again. It runs at least once per launch,
     * which lets the server see which devices are still in use.
     */
    fun keepRegistered(scope: CoroutineScope, userId: Flow<String?>, upload: suspend (deviceId: String) -> Unit) {
        val platform = platform ?: return
        scope.launch {
            userId.distinctUntilChanged().collectLatest { user ->
                if (user != null) {
                    platform.isRegistered = true
                    launch { retrying { platform.register() } }
                    deviceIds.collectLatest { id -> retrying { upload(id) } }
                } else if (platform.isRegistered) {
                    // With Firebase, not our server: it needs no session, so it also
                    // works for one that expired. If the phone is offline, isRegistered
                    // makes the next launch finish it.
                    retrying {
                        platform.unregister()
                        platform.isRegistered = false
                    }
                }
            }
        }
    }

    internal fun onDeviceId(id: String) {
        deviceIds.tryEmit(id)
    }

    internal fun onTap(data: Map<String, String>) {
        taps.trySend(data)
    }
}

/** What each platform's Firebase SDK does for [Push]. */
internal interface PushPlatform {
    /** Whether this installation may be registered with Firebase. Kept across launches. */
    var isRegistered: Boolean

    /** Reports the device id through [Push.onDeviceId], if there is a Firebase configuration. Throws if it fails. */
    suspend fun register()

    /** Throws if it fails. */
    suspend fun unregister()

    fun requestPermission()

    suspend fun isBlocked(): Boolean

    /** Replaces everything scheduled before with what [toSchedule] picks. */
    fun schedule(notifications: List<ScheduledNotification>)
}

private const val MAX_ATTEMPTS = 10

/** Gives up after about 40 minutes. The next launch starts over. */
private suspend fun retrying(block: suspend () -> Unit) {
    var wait = 5.seconds
    repeat(MAX_ATTEMPTS) {
        try {
            return block()
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("SwallowedException") e: Exception) {
            delay(wait)
            wait = (wait * 2).coerceAtMost(10.minutes)
        }
    }
}

/** Only what the server put in the message, without what the push package, Firebase and Apple add. */
internal fun messageData(raw: Map<*, *>): Map<String, String> = buildMap {
    for ((key, value) in raw) {
        if (key is String && value is String && !isFromSystem(key)) put(key, value)
    }
}

private fun isFromSystem(key: String) = key in SystemKeys || SystemPrefixes.any(key::startsWith)

private val SystemKeys = setOf("from", "collapse_key", "message_type")
private val SystemPrefixes = listOf("google.", "gcm.", "push.")

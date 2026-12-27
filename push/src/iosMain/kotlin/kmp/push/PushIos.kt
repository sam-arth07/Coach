package kmp.push

import kotlin.concurrent.Volatile
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Clock
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Implemented in Swift (`push/ios/PushAppDelegate.swift`), which is where the
 * Firebase SDK is added. That way this module needs no Firebase framework to
 * compile, link or run its tests.
 *
 * Each call must invoke its callback exactly once, on any thread.
 */
interface PushBridge {
    fun register(callback: PushCallback)
    fun unregister(callback: PushCallback)
}

interface PushCallback {
    /** [errorMessage] is null on success. */
    fun onComplete(errorMessage: String?)
}

/** The iOS side of [Push]. Everything here is called by `PushAppDelegate.swift`. */
object PushIos {
    /** @param bridge null without a Firebase configuration. */
    fun install(bridge: PushBridge?) {
        Push.platform = IosPushPlatform(bridge)
    }

    fun onRegistered(deviceId: String) = Push.onDeviceId(deviceId)

    fun onTap(userInfo: Map<Any?, *>) = Push.onTap(messageData(userInfo))

    /** The server showed or called off what a scheduled notification is about, so it shouldn't come any more. */
    fun onArrived(userInfo: Map<Any?, *>) {
        val id = userInfo["push.unschedule"] as? String ?: return
        takenBack = takenBack.andTakenBack(id)
        UNUserNotificationCenter.currentNotificationCenter().removePendingNotificationRequestsWithIdentifiers(listOf(id))
    }

    fun shouldShowInForeground(userInfo: Map<Any?, *>): Boolean = Push.showInForeground(messageData(userInfo))
}

private var takenBack: List<String>
    get() = NSUserDefaults.standardUserDefaults.stringArrayForKey("kmp.push.takenBack").orEmpty().filterIsInstance<String>()
    set(value) = NSUserDefaults.standardUserDefaults.setObject(value, "kmp.push.takenBack")

private class IosPushPlatform(private val bridge: PushBridge?) : PushPlatform {
    private val settings = NSUserDefaults.standardUserDefaults

    /** Kept, because iOS takes none before the user has allowed notifications. */
    @Volatile
    private var scheduled = emptyList<ScheduledNotification>()

    override var isRegistered: Boolean
        get() = settings.boolForKey("kmp.push.registered")
        set(value) = settings.setBool(value, "kmp.push.registered")

    override suspend fun register() {
        bridge?.let { awaitCallback(it::register) }
    }

    override suspend fun unregister() {
        // They can hold private text, and the next person could tap them.
        UNUserNotificationCenter.currentNotificationCenter().removeAllDeliveredNotifications()
        bridge?.let { awaitCallback(it::unregister) }
    }

    override fun requestPermission() {
        // The system asks only the first time.
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound
        ) { isAllowed, _ -> if (isAllowed) schedule(scheduled) }
    }

    override suspend fun isBlocked(): Boolean = suspendCancellableCoroutine { continuation ->
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { current ->
            continuation.resume(current?.authorizationStatus == UNAuthorizationStatusDenied)
        }
    }

    override fun schedule(notifications: List<ScheduledNotification>) {
        scheduled = notifications
        takenBack = takenBack.stillAskedFor(notifications)
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removeAllPendingNotificationRequests()
        notifications.toSchedule(takenBack).forEach { center.addNotificationRequest(it.toRequest(), withCompletionHandler = null) }
    }
}

private fun ScheduledNotification.toRequest(): UNNotificationRequest {
    val content = UNMutableNotificationContent()
    content.setTitle(title)
    content.setBody(body)
    content.setSound(UNNotificationSound.defaultSound)
    content.setUserInfo(data.toMap())
    // iOS refuses a time that isn't ahead.
    val seconds = ((atEpochMs - Clock.System.now().toEpochMilliseconds()) / 1000.0).coerceAtLeast(1.0)
    return UNNotificationRequest.requestWithIdentifier(
        identifier = id,
        content = content,
        trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
    )
}

private suspend fun awaitCallback(call: (PushCallback) -> Unit) = suspendCancellableCoroutine { continuation ->
    call(object : PushCallback {
        override fun onComplete(errorMessage: String?) {
            if (errorMessage == null) {
                continuation.resume(Unit)
            } else {
                continuation.resumeWithException(IllegalStateException(errorMessage))
            }
        }
    })
}

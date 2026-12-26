package kmp.push

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusDenied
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
    fun install(bridge: PushBridge) {
        Push.platform = IosPushPlatform(bridge)
    }

    fun onRegistered(deviceId: String) = Push.onDeviceId(deviceId)

    fun onTap(userInfo: Map<Any?, *>) = Push.onTap(messageData(userInfo))

    fun shouldShowInForeground(userInfo: Map<Any?, *>): Boolean = Push.showInForeground(messageData(userInfo))
}

private class IosPushPlatform(private val bridge: PushBridge) : PushPlatform {
    private val settings = NSUserDefaults.standardUserDefaults

    override var isRegistered: Boolean
        get() = settings.boolForKey("kmp.push.registered")
        set(value) = settings.setBool(value, "kmp.push.registered")

    override suspend fun register() = awaitCallback(bridge::register)

    override suspend fun unregister() {
        // They can hold private text, and the next person could tap them.
        UNUserNotificationCenter.currentNotificationCenter().removeAllDeliveredNotifications()
        awaitCallback(bridge::unregister)
    }

    override fun requestPermission() {
        // The system asks only the first time.
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound
        ) { _, _ -> }
    }

    override suspend fun isBlocked(): Boolean = suspendCancellableCoroutine { continuation ->
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { current ->
            continuation.resume(current?.authorizationStatus == UNAuthorizationStatusDenied)
        }
    }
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

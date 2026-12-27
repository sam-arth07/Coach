package kmp.push

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Whether to show a notification with this data now. */
internal fun isWanted(data: Map<String, String>): Boolean {
    val platform = Push.platform as? AndroidPushPlatform ?: return false
    return !platform.isMuted && (!platform.isAppVisible || Push.showInForeground(data))
}

/** Shows it in place of an earlier one with the same [tag]. */
internal fun Context.showNotification(
    tag: String,
    title: String?,
    body: String?,
    data: Map<String, String>,
    channelId: String = PushAndroid.CHANNEL_ID
) {
    val notification = notificationBuilder(channelId)
        .setSmallIcon(smallIcon())
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(Notification.BigTextStyle().bigText(body))
        .setContentIntent(openApp(tag, data))
        .setAutoCancel(true)
        .build()
    getSystemService(NotificationManager::class.java).notify(tag, 0, notification)
}

private fun Context.openApp(tag: String, data: Map<String, String>): PendingIntent? {
    val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return null
    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
    data.forEach { (key, value) -> intent.putExtra(key, value) }
    intent.putExtra(PushAndroid.TAP_KEY, true)
    return PendingIntent.getActivity(
        this,
        // Intents that differ only in extras would otherwise share one PendingIntent.
        tag.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun Context.notificationBuilder(channelId: String): Notification.Builder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, channelId)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this).setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL)
    }

/** The icon the app gave Firebase in its manifest, or the app's own. */
private fun Context.smallIcon(): Int {
    val info = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
    val icon = info.metaData?.getInt("com.google.firebase.messaging.default_notification_icon") ?: 0
    return if (icon != 0) icon else info.icon
}

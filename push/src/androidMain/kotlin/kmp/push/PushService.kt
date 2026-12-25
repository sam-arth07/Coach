package kmp.push

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase calls this, starting the app's process if needed. The server sends
 * the text as data and it is shown here, because Firebase would keep only the
 * last few of its own notifications for a phone that is offline.
 */
class PushService : FirebaseMessagingService() {

    override fun onRegistered(installationId: String) = Push.onDeviceId(installationId)

    override fun onMessageReceived(message: RemoteMessage) {
        val raw = message.data
        // Test messages from the Firebase console have the second kind.
        val title = raw["push.title"] ?: message.notification?.title
        val body = raw["push.body"] ?: message.notification?.body
        val data = messageData(raw)
        if ((title == null && body == null) || !isWanted(data)) return

        val id = message.messageId.orEmpty()
        val notification = notificationBuilder(raw["push.channel"] ?: PushAndroid.CHANNEL_ID)
            .setSmallIcon(smallIcon())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openApp(id, data))
            .setAutoCancel(true)
            .build()
        // One with the same tag replaces the earlier one.
        getSystemService(NotificationManager::class.java).notify(raw["push.tag"] ?: id, 0, notification)
    }

    private fun isWanted(data: Map<String, String>): Boolean {
        val platform = Push.platform as? AndroidPushPlatform ?: return false
        return !platform.isMuted && (!platform.isAppVisible || Push.showInForeground(data))
    }

    private fun openApp(messageId: String, data: Map<String, String>): PendingIntent? {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        data.forEach { (key, value) -> intent.putExtra(key, value) }
        intent.putExtra(PushAndroid.TAP_KEY, true)
        return PendingIntent.getActivity(
            this,
            // Intents that differ only in extras would otherwise share one PendingIntent.
            messageId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationBuilder(channelId: String): Notification.Builder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL)
        }

    /** The icon the app gave Firebase in its manifest, or the app's own. */
    private fun smallIcon(): Int {
        val info = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        val icon = info.metaData?.getInt("com.google.firebase.messaging.default_notification_icon") ?: 0
        return if (icon != 0) icon else info.icon
    }
}

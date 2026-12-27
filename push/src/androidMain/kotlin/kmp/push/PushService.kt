package kmp.push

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
        val tag = raw["push.tag"]
        // Whatever the phone was going to show about the same thing is out of date now.
        val schedule = PhoneSchedule(this)
        listOfNotNull(tag, raw["push.unschedule"]).forEach(schedule::take)

        // Test messages from the Firebase console have the second kind.
        val title = raw["push.title"] ?: message.notification?.title
        val body = raw["push.body"] ?: message.notification?.body
        val data = messageData(raw)
        if ((title == null && body == null) || !isWanted(data)) return
        showNotification(tag ?: message.messageId.orEmpty(), title, body, data, raw["push.channel"] ?: PushAndroid.CHANNEL_ID)
    }
}

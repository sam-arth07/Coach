package kmp.push

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject

private const val WINDOW_MS = 10 * 60_000L

/**
 * On time to within [WINDOW_MS], but not while the phone dozes, and the other way around. Android
 * has no alarm that is both, except for exact ones, which only alarm clocks and calendars may set.
 */
private val AlarmActions = listOf("kmp.push.ON_TIME", "kmp.push.WHILE_DOZING")

/** The notifications this phone will show by itself. They are saved, because alarms don't survive a restart. */
internal class PhoneSchedule(private val context: Context) {
    private val saved = context.getSharedPreferences("kmp.push.scheduled", Context.MODE_PRIVATE)
    private val settings = context.getSharedPreferences("kmp.push", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun replaceAll(notifications: List<ScheduledNotification>) = synchronized(PhoneSchedule) {
        takenBack = takenBack.stillAskedFor(notifications)
        val wanted = notifications.toSchedule(takenBack, pending = saved.all.keys.toSet())
        val ids = wanted.map { it.id }.toSet()
        saved.all.keys.filterNot(ids::contains).forEach(::take)
        wanted.forEach {
            saved.edit().putString(it.id, it.toJson()).apply()
            setAlarms(it)
        }
    }

    /** Sets the alarms again after a restart. One that was missed goes off right away. */
    fun restore() = synchronized(PhoneSchedule) {
        saved.all.keys.mapNotNull(::read).forEach(::setAlarms)
    }

    /** Removes one from the schedule. Null if it isn't in there, or not any more. */
    fun take(id: String): ScheduledNotification? = synchronized(PhoneSchedule) {
        val notification = read(id) ?: return null
        saved.edit().remove(id).apply()
        AlarmActions.forEach { alarms.cancel(alarmIntent(id, it)) }
        notification
    }

    /** The server showed or called off what this is about, so the app shouldn't schedule it again either. */
    fun takeBack(id: String) {
        synchronized(PhoneSchedule) {
            take(id)
            takenBack = takenBack.andTakenBack(id)
        }
    }

    private var takenBack: List<String>
        get() = settings.getString("takenBack", null)?.lines().orEmpty()
        set(value) = settings.edit().putString("takenBack", value.joinToString("\n")).apply()

    private fun read(id: String): ScheduledNotification? = saved.getString(id, null)?.let { notificationFrom(id, it) }

    private fun setAlarms(notification: ScheduledNotification) {
        val (onTime, whileDozing) = AlarmActions.map { alarmIntent(notification.id, it) }
        alarms.setWindow(AlarmManager.RTC_WAKEUP, notification.atEpochMs, WINDOW_MS, onTime)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, notification.atEpochMs, whileDozing)
    }

    private fun alarmIntent(id: String, action: String): PendingIntent {
        // The id is in the address, because intents that differ only in extras count as the same.
        val intent = Intent(action, Uri.fromParts("notification", id, null), context, ScheduleReceiver::class.java)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object
}

/** Shows a scheduled notification when its time has come. */
class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val schedule = PhoneSchedule(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return schedule.restore()
        // The second of the two alarms finds nothing.
        val notification = intent.data?.schemeSpecificPart?.let(schedule::take) ?: return
        if (System.currentTimeMillis() < notification.validUntilEpochMs && isWanted(notification.data)) {
            context.showNotification(notification.id, notification.title, notification.body, notification.data)
        }
    }
}

private fun ScheduledNotification.toJson(): String = JSONObject()
    .put("at", atEpochMs)
    .put("until", validUntilEpochMs)
    .put("title", title)
    .put("body", body)
    .put("data", JSONObject(data))
    .toString()

private fun notificationFrom(id: String, saved: String): ScheduledNotification {
    val json = JSONObject(saved)
    val data = json.getJSONObject("data")
    return ScheduledNotification(
        id = id,
        atEpochMs = json.getLong("at"),
        validUntilEpochMs = json.getLong("until"),
        title = json.getString("title"),
        body = json.getString("body"),
        data = data.keys().asSequence().associateWith(data::getString)
    )
}

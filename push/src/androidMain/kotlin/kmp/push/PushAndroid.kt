package kmp.push

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** The Android side of [Push]. */
object PushAndroid {
    internal const val CHANNEL_ID = "push_default"

    /** Marks the intent of a tapped notification. */
    internal const val TAP_KEY = "kmp.push.tap"

    /**
     * Call it in `Application.onCreate`.
     *
     * @param channelName what the user sees in the app's notification settings.
     */
    fun install(application: Application, channelName: String) {
        val hasFirebase = FirebaseApp.getApps(application).isNotEmpty()
        if (!hasFirebase) Log.w("Push", "No google-services.json in this build, so push notifications are off")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            application.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val platform = AndroidPushPlatform(application, hasFirebase)
        application.registerActivityLifecycleCallbacks(platform)
        Push.platform = platform
    }

    /** Call it in the launcher activity's `onNewIntent`. A tap that creates the activity is noticed without it. */
    fun onNewIntent(intent: Intent) {
        // Reopening the app from the recents list repeats the intent it was started with.
        val isRepeated = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val extras = intent.extras?.takeIf { !isRepeated && it.containsKey(TAP_KEY) } ?: return
        Push.onTap(messageData(extras.keySet().filter { it != TAP_KEY }.associateWith { extras.getString(it) }))
    }
}

private const val PERMISSION_REQUEST = 7867

internal class AndroidPushPlatform(
    private val application: Application,
    private val hasFirebase: Boolean
) : PushPlatform, Application.ActivityLifecycleCallbacks {
    private val schedule = PhoneSchedule(application)
    private val settings = application.getSharedPreferences("kmp.push", Context.MODE_PRIVATE)
    private var activity = WeakReference<Activity>(null)

    /** Changed on the main thread, read by [PushService] and [ScheduleReceiver]. */
    @Volatile
    private var startedActivities = 0

    val isAppVisible: Boolean get() = startedActivities > 0

    override var isRegistered: Boolean
        get() = settings.getBoolean("registered", false)
        set(value) = settings.edit().putBoolean("registered", value).apply()

    /** True from signing out on, because telling Firebase has to wait for a connection. */
    var isMuted: Boolean
        get() = settings.getBoolean("muted", false)
        private set(value) = settings.edit().putBoolean("muted", value).apply()

    override suspend fun register() {
        isMuted = false
        if (hasFirebase) FirebaseMessaging.getInstance().register().await()
    }

    override suspend fun unregister() {
        isMuted = true
        // They can hold private text, and the next person could tap them.
        application.getSystemService(NotificationManager::class.java).cancelAll()
        if (hasFirebase) FirebaseMessaging.getInstance().unregister().await()
    }

    override fun requestPermission() {
        // Older versions allow notifications from the start.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        // The caller may be on any thread, and activities belong to the main one.
        Handler(Looper.getMainLooper()).post(::askOnce)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun askOnce() {
        val activity = activity.get() ?: return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val isAllowed = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        if (!isAllowed && !hasAsked) {
            hasAsked = true
            activity.requestPermissions(arrayOf(permission), PERMISSION_REQUEST)
        }
    }

    // Android can restore the settings from a backup, but not the permission,
    // so what counts is having asked since this installation.
    private var hasAsked: Boolean
        get() = settings.getLong("askedInInstall", 0) == installedAt()
        set(value) = settings.edit().putLong("askedInInstall", if (value) installedAt() else 0).apply()

    private fun installedAt(): Long = application.packageManager.getPackageInfo(application.packageName, 0).firstInstallTime

    override suspend fun isBlocked(): Boolean {
        val manager = application.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) {
            // From this version on they are off until the user is asked.
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasAsked
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(PushAndroid.CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
    }

    override fun schedule(notifications: List<ScheduledNotification>) = schedule.replaceAll(notifications)

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        this.activity = WeakReference(activity)
        // Otherwise it is being recreated, and its intent was dealt with before.
        if (savedInstanceState == null) activity.intent?.let(PushAndroid::onNewIntent)
    }

    override fun onActivityResumed(activity: Activity) {
        this.activity = WeakReference(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        startedActivities++
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities--
    }

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}

private suspend fun Task<Void>.await() = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            continuation.resume(Unit)
        } else {
            continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase was interrupted"))
        }
    }
}

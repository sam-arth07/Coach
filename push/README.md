# push

Push notifications for a Kotlin Multiplatform app on Android and iOS, through Firebase Cloud
Messaging (free, no payment card), and notifications the phone shows by itself at a set time. It knows nothing about the app it is in, so it can be copied
into another one as it is. The server half is the Go package `push/` in coach-backend.

It is a thin layer over Google's own Firebase SDKs. It adds what every app has to get right around
them: registering the phone for whoever is signed in, trying again when that fails, ending it on
sign-out even when offline, holding on to a tap that started the app, and one API for both platforms.

## Use it

```kotlin
// Once per process. userId emits null when nobody is signed in, and nothing while that isn't known.
Push.keepRegistered(scope, userId) { deviceId -> api.registerDevice(deviceId) }

// When the user can see why.
Push.requestPermission()

// The user turned notifications off. Check it whenever the app comes back on screen.
if (Push.isBlocked()) { /* say so, with a button to the phone's settings */ }

// The data the server put in the notification.
Push.opened.collect { data -> /* open a screen */ }

// Shown by the phone at a set time, also offline and without Firebase. Replaces the earlier list.
Push.schedule(listOf(ScheduledNotification(id, atEpochMs, validUntilEpochMs, title, body, data)))

// Optional: not over a screen that already shows it.
Push.showInForeground = { data -> true }
```

## Add it to an app

1. Copy this folder and add `include(":push")` to `settings.gradle.kts`, and the libraries its
   `build.gradle.kts` names to the version catalog.
2. In the [Firebase console](https://console.firebase.google.com), create a project and add the
   Android app and the iOS app to it. Without the two files below, only `Push.schedule`
   works.

**Android**

3. Put `google-services.json` in the app module and apply the `com.google.gms.google-services` plugin.
4. Call `PushAndroid.install(this, channelName = "Messages")` in `Application.onCreate`.
5. Give the launcher activity `android:launchMode="singleTop"` and call
   `PushAndroid.onNewIntent(intent)` in its `onNewIntent`.
6. Set the status bar icon, a white shape, as the `com.google.firebase.messaging.default_notification_icon`
   meta-data in the manifest.

**iOS**

7. Export the module from the shared framework: `api(project(":push"))` in `commonMain` and
   `export(project(":push"))` in the framework block. If the framework isn't called `Shared`, change
   the import in `ios/PushAppDelegate.swift`.
8. In Xcode, add the package `https://github.com/firebase/firebase-ios-sdk` with the product
   `FirebaseMessaging`, `-ObjC` in Other Linker Flags, the file `ios/PushAppDelegate.swift`, and
   `GoogleService-Info.plist`.
9. In the `App` struct: `@UIApplicationDelegateAdaptor(PushAppDelegate.self) private var pushDelegate`.
10. In `Info.plist`, set `FirebaseMessagingInstallationIdEnabled` to YES, and both
    `FirebaseMessagingAutoInitEnabled` and `FirebaseAppDelegateProxyEnabled` to NO. Add `remote-notification` to `UIBackgroundModes`.
11. Sign with `ios/Push.entitlements`, and upload an APNs key in the Firebase console under Project
    settings, Cloud Messaging. Apple gives both only to teams in its paid Developer Program. Without
    them the app works, but no notification reaches an iPhone.

## Good to know

- A device is addressed by its Firebase installation id, which replaces the older registration token.
- On Android the text arrives as data (`push.title`, `push.body`, `push.tag`, `push.channel`) and
  `PushService` shows it. Firebase keeps only the last few of its own notifications for an offline phone.
- The server takes back a scheduled notification by sending its id as `push.unschedule`, with or without
  a notification of its own, so it can take over a reminder or call it off. The phone remembers that
  until the app passes a list without it. An iPhone also needs `content-available` in it.
- Android shows a scheduled notification up to 10 minutes late, and later while the phone lies unused.
  Exclude `kmp.push.scheduled.xml` from the app's backups: it belongs to one phone.
- An app that is force-stopped in Android's settings receives nothing until it is opened again.
- The app must not have another `FirebaseMessagingService`. Android would call only one of them.

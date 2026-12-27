import FirebaseCore
import FirebaseMessaging
import Shared // the Kotlin framework that exports the push module
import UIKit
import UserNotifications

/// The Swift half of the reusable push module; see push/README.md. Add it to a
/// SwiftUI app with `@UIApplicationDelegateAdaptor(PushAppDelegate.self)`.
final class PushAppDelegate: NSObject, UIApplicationDelegate {
    private let firebase = FirebasePushBridge()

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // Before this method returns, or a tap that starts the app is lost.
        UNUserNotificationCenter.current().delegate = firebase
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else {
            print("Push: no GoogleService-Info.plist in this build, so push notifications are off")
            PushIos.shared.install(bridge: nil)
            return true
        }
        FirebaseApp.configure()
        Messaging.messaging().delegate = firebase
        PushIos.shared.install(bridge: firebase)
        return true
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        firebase.appleRegistered(token: deviceToken)
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        firebase.appleFailed(error)
    }

    /// Called for those the server marked as "content-available", also while the app isn't running.
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        PushIos.shared.onArrived(userInfo: userInfo)
        completionHandler(.noData)
    }
}

final class FirebasePushBridge: NSObject, PushBridge {
    /// Registrations waiting for Apple's token. Used on the main thread only.
    private var waiting: [PushCallback] = []

    // MARK: - PushBridge

    func register(callback: PushCallback) {
        DispatchQueue.main.async {
            self.waiting.append(callback)
            UIApplication.shared.registerForRemoteNotifications()
        }
    }

    func unregister(callback: PushCallback) {
        // This part also works offline, so nothing arrives after signing out.
        DispatchQueue.main.async { UIApplication.shared.unregisterForRemoteNotifications() }
        Messaging.messaging().unregister { error in
            callback.onComplete(errorMessage: error?.localizedDescription)
        }
    }

    // MARK: - Apple's answers

    func appleRegistered(token: Data) {
        Messaging.messaging().apnsToken = token
        let callbacks = takeWaiting()
        // Apple can also send a new token unasked. Firebase picks that up by itself.
        if callbacks.isEmpty { return }
        Messaging.messaging().register { error in
            callbacks.forEach { $0.onComplete(errorMessage: error?.localizedDescription) }
        }
    }

    func appleFailed(_ error: Error) {
        print("Push: Apple refused the registration: \(error.localizedDescription)")
        takeWaiting().forEach { $0.onComplete(errorMessage: error.localizedDescription) }
    }

    private func takeWaiting() -> [PushCallback] {
        defer { waiting = [] }
        return waiting
    }
}

extension FirebasePushBridge: MessagingDelegate {
    func messaging(_ messaging: Messaging, didReceiveRegistration installationId: String?) {
        if let installationId { PushIos.shared.onRegistered(deviceId: installationId) }
    }
}

extension FirebasePushBridge: UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        let show = PushIos.shared.shouldShowInForeground(userInfo: notification.request.content.userInfo)
        completionHandler(show ? [.banner, .list, .sound] : [])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if response.actionIdentifier == UNNotificationDefaultActionIdentifier {
            PushIos.shared.onTap(userInfo: response.notification.request.content.userInfo)
        }
        completionHandler()
    }
}

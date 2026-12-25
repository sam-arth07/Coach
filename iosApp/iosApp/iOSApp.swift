import ClerkKit
import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Both must happen before ContentView creates the shared UI.
        Clerk.configure(publishableKey: ClerkConfigKt.CLERK_PUBLISHABLE_KEY)
        ClerkBridgeHolder.shared.install(bridge: ClerkAuthBridge())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

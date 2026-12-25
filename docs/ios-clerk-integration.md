# iOS Clerk integration

Clerk ships two native SDKs, not one Kotlin Multiplatform SDK: `clerk-android`
(Kotlin, called directly from `shared/src/androidMain`) and ClerkKit
(Swift-only, iOS). Kotlin/Native can't call a Swift-only framework, so on iOS
Swift drives ClerkKit and the shared code talks to it through a small interface.

| Piece | File |
|---|---|
| Contract, used by all shared code | `core/auth/AuthClient.kt`, `core/auth/AuthTokenProvider.kt` (commonMain) |
| Interface Swift implements | `core/auth/ClerkBridge.kt` (iosMain) |
| Kotlin adapter over that interface | `core/auth/ClerkFactory.ios.kt` (iosMain) |
| ClerkKit implementation | `iosApp/iosApp/ClerkAuthBridge.swift` |
| Start-up wiring | `iosApp/iosApp/iOSApp.swift` |

## Rules worth knowing

- `Clerk.configure` and `ClerkBridgeHolder.install` must both run in
  `iOSApp.init`, before `ContentView` creates the shared UI.
- The bridge uses plain callbacks, not `suspend` functions, so error text
  crosses from Swift to Kotlin as an ordinary string. Each call must invoke its
  callback exactly once.
- Tokens are asked for per request (`fetchToken`), never pushed or polled.
  ClerkKit caches the JWT, which lives about a minute, and renews it.
- Creating a sign-up does not send a code, on either platform. It needs a
  separate `sendPhoneCode()`. A phone-code sign-in does send one.
- "Couldn't reach Clerk" and "signed out" are reported separately. Treating the
  first as the second would send people back to the phone number screen every
  time they open the app offline.

## Requirements

ClerkKit is added through Swift Package Manager (`clerk-ios`, 1.8.2 or later
within 1.x) and needs Xcode 26. The Clerk instance must have the Native API
enabled and phone number sign-in and sign-up turned on.

# iOS Clerk integration (Swift side)

Status: **not implemented, not tested** — written from Clerk iOS SDK (ClerkKit)
docs only. This machine has no Mac/Xcode, so none of the Swift below has been
compiled or run. Verify it against the installed ClerkKit version before
relying on it.

## Why this exists

Clerk ships two separate native SDKs, not one Kotlin Multiplatform SDK:
`clerk-android` (Kotlin, used directly from `shared/src/androidMain` —  see
`core/auth/ClerkFactory.android.kt`) and `ClerkKit` (Swift-only, iOS). Kotlin/Native
can't call a Swift-only framework directly, so the Kotlin side exposes a
handoff point — `com.example.coach.core.auth.ClerkSessionBridge` — that Swift
must populate. Everything on the Kotlin side (`ClerkSessionBridge`,
`BridgedPhoneAuthClient`, `IosClerkAuthTokenProvider`) is already implemented
and wired into DI; this doc covers only what's missing: the Swift code that
drives ClerkKit and pushes state into that bridge.

## 1. Add ClerkKit to `iosApp`

In Xcode: File → Add Package Dependencies → `https://github.com/clerk/clerk-ios`.
Add `ClerkKit` (core APIs) — `ClerkKitUI`'s prebuilt screens aren't used here,
the app's onboarding UI is the shared Compose Multiplatform screens
(`MobileVerificationScreen`/`VerifyOtpScreen`), same as the Android side keeps
its own custom Compose UI instead of Clerk's prebuilt `AuthView`.

## 2. Configure Clerk at launch

```swift
import ClerkKit

// App entry point (e.g. CoachApp: App, in iosApp's SwiftUI App struct)
Clerk.configure(publishableKey: "pk_test_Z2xvd2luZy1mYXduLTM0LmNsZXJrLmFjY291bnRzLmRldiQ")
```

Use the same publishable key as the Android side
(`shared/src/androidMain/.../ClerkFactory.android.kt` calls
`Clerk.initialize(context, publishableKey)` with it) — it's a Clerk app-wide
key, not per-platform.

## 3. Implement the bridge

The Kotlin `PhoneAuthClient` interface (`core/auth/PhoneAuthClient.kt`) needs a
Swift-side implementation registered into `ClerkSessionBridge.shared.phoneAuthImplementation`.
Kotlin interfaces compile to Objective-C protocols in the `Shared.framework`,
so Swift can conform to `PhoneAuthClient` directly:

```swift
import Shared // the Kotlin Shared framework's module name
import ClerkKit

final class ClerkPhoneAuthClient: PhoneAuthClient {

    private var pendingSignIn: SignIn?
    private var pendingSignUp: SignUp?

    func sendOtp(phoneNumber: String) async throws {
        pendingSignIn = nil
        pendingSignUp = nil
        do {
            pendingSignIn = try await Clerk.shared.auth.signInWithPhoneCode(phoneNumber: phoneNumber)
        } catch {
            // Mirror the Android fallback: no existing account -> sign up instead.
            // Check the actual error code/type ClerkKit throws for "not found"
            // once buildable — this repeats the Android side's inferred
            // "form_identifier_not_found" check and needs the same verification.
            pendingSignUp = try await Clerk.shared.auth.signUpWithPhoneCode(phoneNumber: phoneNumber)
        }
    }

    func verifyOtp(phoneNumber: String, code: String) async throws -> String {
        if let signIn = pendingSignIn {
            _ = try await signIn.verifyCode(code) // exact method name needs confirming against the installed SDK
        } else if let signUp = pendingSignUp {
            _ = try await signUp.verifyCode(code) // same
        } else {
            throw ClerkBridgeError.noSignInInProgress
        }
        pendingSignIn = nil
        pendingSignUp = nil

        guard let session = Clerk.shared.session,
              let token = try await session.getToken() else {
            throw ClerkBridgeError.noSessionToken
        }
        return token
    }
}

enum ClerkBridgeError: Error {
    case noSignInInProgress
    case noSessionToken
}
```

Register it once at launch, alongside `Clerk.configure(...)`:

```swift
ClerkSessionBridge.shared.phoneAuthImplementation = ClerkPhoneAuthClient()
```

## 4. Keep the token bridge fresh

`ClerkSessionBridge.shared.currentToken` is what `IosClerkAuthTokenProvider`
(Kotlin, `core/auth/ClerkFactory.ios.kt`) reads on every backend request. The
Kotlin `VerifyOtpViewModel` already writes the token here once, right after a
successful `verifyOtp` — but Clerk rotates the JWT periodically (default ~60s
lifetime is typical for Clerk session tokens), so something on the Swift side
needs to keep refreshing it, not just set it once at sign-in. Simplest
approach, given `Clerk` is `@Observable` (iOS 17+) and observing it outside
SwiftUI's view-tracking machinery is awkward — a small polling task started
once at launch:

```swift
Task {
    while true {
        if let session = Clerk.shared.session {
            ClerkSessionBridge.shared.currentToken = try? await session.getToken()
        } else {
            ClerkSessionBridge.shared.currentToken = nil
        }
        try? await Task.sleep(for: .seconds(20))
    }
}
```

`session.getToken()` is documented as cache-aware (10s expiration buffer by
default — see ClerkKit's `GetTokenOptions`), so polling every 20s just means
"ask Clerk if it has a fresher one," not "force a network call every 20s."

## 5. What to verify once this is actually built on a Mac

- Exact method name for verifying a code on `SignIn`/`SignUp` (`verifyCode`
  assumed above by analogy with Clerk's other SDKs — confirm against
  `ClerkKit`'s actual API surface).
- The real error signal ClerkKit throws for "no account with this phone
  number yet" (assumed to require a SignUp fallback, same shape as the
  Android SDK's `form_identifier_not_found`).
- Whether `Shared.framework`'s generated Objective-C header actually exposes
  `PhoneAuthClient` as a protocol Swift can conform to cleanly (Kotlin
  `suspend fun` interop with Swift `async` needs the Kotlin/Native
  coroutines-Swift-export setup — confirm the shared module's Xcode build
  settings support `async`/`await` on suspend functions; if not, the
  interface may need a completion-handler-based Swift wrapper instead).

import ClerkKit
import Foundation
import Shared

/// Drives ClerkKit on behalf of the shared Kotlin code, which can't call a
/// Swift-only SDK itself. The Kotlin side of this contract is `ClerkBridge.kt`;
/// the Android counterpart is `ClerkFactory.android.kt`.
final class ClerkAuthBridge: ClerkBridge {
    @MainActor private var listener: ClerkStateListener?
    @MainActor private var pendingSignIn: SignIn?
    @MainActor private var pendingSignUp: SignUp?

    /// ClerkKit has no client until the first load finishes. After that, "no
    /// session" really means signed out.
    @MainActor private var hasLoaded = false

    // MARK: - ClerkBridge

    func start(listener: ClerkStateListener) {
        Task { @MainActor in
            self.listener = listener
            Task { @MainActor in
                for await _ in Clerk.shared.auth.events {
                    self.publishState()
                }
            }
            // A session saved in the keychain is available at once, offline too.
            self.publishState()
            if !self.hasLoaded { await self.load() }
        }
    }

    func retryRestore(callback: ClerkCallback) {
        Task { @MainActor in
            await self.load()
            callback.onComplete(errorMessage: nil)
        }
    }

    func sendOtp(phoneNumber: String, callback: ClerkCallback) {
        run(callback, fallback: Message.couldNotSend) {
            self.pendingSignIn = nil
            self.pendingSignUp = nil
            do {
                self.pendingSignIn = try await Clerk.shared.auth.signInWithPhoneCode(phoneNumber: phoneNumber)
            } catch let error as ClerkAPIError where error.code == "form_identifier_not_found" {
                // No account yet. Creating a sign-up doesn't send anything by
                // itself, so the code has to be asked for separately.
                let signUp = try await Clerk.shared.auth.signUp(phoneNumber: phoneNumber)
                self.pendingSignUp = try await signUp.sendPhoneCode()
            }
        }
    }

    func resendOtp(callback: ClerkCallback) {
        run(callback, fallback: Message.couldNotSend) {
            if let signIn = self.pendingSignIn {
                self.pendingSignIn = try await signIn.sendPhoneCode()
            } else if let signUp = self.pendingSignUp {
                self.pendingSignUp = try await signUp.sendPhoneCode()
            } else {
                throw BridgeError(message: Message.noAttempt)
            }
        }
    }

    func verifyOtp(code: String, callback: ClerkCallback) {
        run(callback, fallback: Message.couldNotVerify) {
            let isComplete: Bool
            if let signIn = self.pendingSignIn {
                isComplete = try await signIn.verifyCode(code).status == .complete
            } else if let signUp = self.pendingSignUp {
                isComplete = try await signUp.verifyPhoneCode(code).status == .complete
            } else {
                throw BridgeError(message: Message.noAttempt)
            }
            // The number was accepted but Clerk wants something this app has no
            // screen for (e.g. a required email or a second factor).
            guard isComplete else { throw BridgeError(message: Message.unsupportedStep) }
            self.pendingSignIn = nil
            self.pendingSignUp = nil
            self.publishState()
        }
    }

    func signOut(callback: ClerkCallback) {
        run(callback, fallback: Message.couldNotSignOut) {
            do {
                try await Clerk.shared.auth.signOut()
            } catch {
                // ClerkKit ends the session on this phone even when the request
                // fails, so the error only matters if the session is still here.
                if Clerk.shared.session != nil { throw error }
            }
            self.publishState()
        }
    }

    func fetchToken(forceRefresh: Bool, callback: ClerkTokenCallback) {
        Task { @MainActor in
            let token = try? await Clerk.shared.auth.getToken(.init(skipCache: forceRefresh))
            callback.onToken(token: token ?? nil)
        }
    }

    // MARK: - State

    @MainActor
    private func load() async {
        if Clerk.shared.client == nil {
            do {
                // A phone that has never signed in gets an answer without a
                // client. That means signed out; only an error means offline.
                try await Clerk.shared.refreshClient()
                hasLoaded = true
            } catch {}
        }
        publishState()
        if !hasLoaded { listener?.onUnavailable() }
    }

    @MainActor
    private func publishState() {
        if let session = Clerk.shared.session, session.status != .pending {
            hasLoaded = true
            listener?.onSignedIn(
                userId: session.user?.id ?? session.id,
                phoneNumber: session.user?.primaryPhoneNumber?.phoneNumber
            )
        } else if hasLoaded || Clerk.shared.client != nil {
            hasLoaded = true
            listener?.onSignedOut()
        }
    }

    // MARK: - Helpers

    private func run(
        _ callback: ClerkCallback,
        fallback: String,
        operation: @escaping @MainActor () async throws -> Void
    ) {
        Task { @MainActor in
            do {
                try await operation()
                callback.onComplete(errorMessage: nil)
            } catch let error as BridgeError {
                callback.onComplete(errorMessage: error.message)
            } catch let error as ClerkAPIError {
                callback.onComplete(errorMessage: error.longMessage ?? error.message ?? fallback)
            } catch {
                callback.onComplete(errorMessage: fallback)
            }
        }
    }
}

private struct BridgeError: Error {
    let message: String
}

/// Same wording as `ClerkFactory.android.kt`.
private enum Message {
    static let couldNotSend = "Couldn't send the code. Check your connection and try again"
    static let couldNotVerify = "Couldn't check the code. Check your connection and try again"
    static let couldNotSignOut = "Couldn't sign out"
    static let noAttempt = "This code request has ended. Go back and enter your number again"
    static let unsupportedStep = "This account needs an extra sign-in step the app doesn't support yet"
}

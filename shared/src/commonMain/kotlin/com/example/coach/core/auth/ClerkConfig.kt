package com.example.coach.core.auth

/**
 * Clerk publishable key — safe to ship in client code (this is the public
 * key; the secret key is backend-only, in coach-backend's .env, never here).
 * Same value the iOS side must pass to `Clerk.configure(publishableKey:)` —
 * see docs/ios-clerk-integration.md.
 */
const val CLERK_PUBLISHABLE_KEY = "pk_test_Z2xvd2luZy1mYXduLTM0LmNsZXJrLmFjY291bnRzLmRldiQ"

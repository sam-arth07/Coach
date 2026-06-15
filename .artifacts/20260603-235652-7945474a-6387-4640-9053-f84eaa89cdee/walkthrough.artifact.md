# Coach Project: Comprehensive Architecture & Design System Guide

This document serves as the primary technical reference and onboarding guide for the **Coach** project. It details the architecture, design system, and feature implementation patterns.

---

## 🏗️ Project Architecture

The project follows **Compose Multiplatform (CMP)** best practices, targeting Android, iOS, and Desktop from a single `commonMain` source set.

### 1. MVI Pattern (Model-View-Intent)
All features are implemented using a strict MVI architecture for predictability and testability:
- **Contract**: Defines the immutable `State`, user `Intent`s, and one-off `Effect`s.
- **ViewModel**: A `StateFlow`-based state holder that reduces `Intent`s into `State` changes.
- **Screen**: A 100% declarative UI that hoists its state and emits intents.

### 2. Core Infrastructure
- **[`CoachBaseScreen`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachBaseScreen.kt)**: The mandatory root wrapper for every screen. Implemented as an `object` with `invoke` operator for runtime stability. It provides:
    - **Global Theme Handling**: Automatically toggles Light/Dark mode via `CoachTheme`.
    - **System Bar Styling**: Integrated `SystemAppearance` call that dynamically updates status bar and navigation bar colors/icon tints (Android & iOS) to match the theme.
    - **Standardized Backgrounds**: Uses the `backgroundMain` token.
    - **Default Loading**: Shows a global centered circular progress indicator by default.
    - **Skeleton Support**: Can switch to skeleton shimmers via the `showShimmer` parameter only when explicitly mentioned.
    - **Global Snackbar Host**: Automatically displays notifications triggered via `CoachSnackbarManager` at the bottom of the screen.
    - **Error States**: Integrated `CoachErrorScreen` for consistent fail handling.
- **[`CoachSnackbarManager`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachSnackbar.kt)**: A centralized state holder for triggering themed snackbar notifications from anywhere in the app (ViewModels or Screens).
- **[`CoachShimmerBox`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachShimmer.kt)**: A layout component (implemented as a stable `object`) that masks content with a shimmer block during loading, ensuring actual content is invisible until ready.

---

## 🎨 Coach Design System

A custom-built, token-based design system provided via `CompositionLocal`. **Direct use of Material3 UI components is forbidden**; only tokens and `designsystem` components should be used.

### 1. Design Tokens
- **Colors**: Rationalized from Figma (e.g., `Brand_Primary` #101828). Includes semantic tokens for Surface, Text, Feedback, and Inputs.
- **Typography**: A systematic scale (Display, Headline, Title, Body, Label) using semi-bold and medium weights for a professional identity.
- **Spacing**: A 4dp-based grid (extraSmall=4.dp to huge=48.dp).
- **Shapes**: Consistent corner radius tokens (small to pill).

### 2. Component Arsenal
Located in [`shared/src/commonMain/kotlin/com/example/coach/designsystem/components/`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/):

#### Buttons & Actions
- **`CoachButton`**: Supports `Filled`, `Outlined`, and `Text` variants with integrated `loading` states.
- **`CoachSwipeableButton`**: A specialized component for high-stakes confirmations ("Swipe to Confirm").

#### Inputs
- **`CoachTextField`**: Highly configurable wrapper for `Standard` and `Outlined` variants, `Password` masking, and `Search` icons.

#### Selection Controls
- **`CoachCheckbox`**: Standard selection.
- **`CoachTriStateCheckbox`**: Handles Checked, Unchecked, and Indeterminate states.
- **`CoachRadioGroup`**: Type-safe group selection.
- **`CoachSwitch`**: Custom-styled toggle with smooth animations.
- **`CoachSlider`**: Token-styled range selection.

#### Layout & Navigation
- **`CoachTabGroup`**: Customized `TabRow` with animated indicators.
- **`CoachDisclosure`**: Fluid accordion/expandable container.
- **`CoachSeparator`**: Horizontal/Vertical dividing lines using the `divider` token.
- **`CoachScrollbar`**: Cross-platform visual scroll indicator.

#### Information Display
- **`CoachCard`**: Elevated, Outlined, and Filled variants.
- **`CoachAvatar`**: Circular profile container.
- **`CoachBadge`**: Notification dots and counts.
- **`CoachProgressIndicator`**: Circular and Linear variants (determinate & indeterminate).

#### Overlays & Feedback
- **`CoachModalBottomSheet`**: High-level overlay for complex interaction flows.
- **`CoachBottomSheet`**: Persistent or simple slot-based surface.
- **`CoachDialog`**: Standardized alert and confirmation modals.
- **`CoachTooltip`**: Contextual help boxes.

---

## 🧭 Navigation & DI

- **Navigation**: Built on `Navigation3`. Routes are defined in [`Routes.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/navigation/Routes.kt).
- **Dependency Injection**: Powered by Koin. The [`appModule`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/di/AppModule.kt) serves as the single source of truth for ViewModel registration.

---

## 🚀 Implemented Features

### Onboarding Flow (`feature/onboarding`)

#### 1. Landing Screen
The initial user entry point, implemented pixel-perfectly from Figma.
- **Key Logic**: Transitions the user from the brand splash to the "Welcome" choice screen.
- **MVI Contract**: [`LandingContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/LandingContract.kt).

#### 2. Welcome Screen
The first interactive screen where users choose their role (Coach, Coachee, or Guest).
- **Layout**: Features the brand logo, a clear call-to-action, and three standardized buttons.
- **Components**: Utilizes `Filled` variants for Coach/Coachee registration and an `Outlined` variant for Guest access.
- **MVI Contract**: [`WelcomeContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/WelcomeContract.kt).
- **Navigation**: Effectively routes the user to the corresponding flow based on their selection.

#### 3. Mobile Verification Screen
The second onboarding step focusing on identity verification via mobile number.
- **Layout**: Centered brand logo, bold verification title, and numeric input field.
- **Components**:
    - **[`CoachTextField`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachTextField.kt)**: Outlined variant with a custom leading emoji (🇮🇳) and numeric keyboard optimization.
    - **[`CoachCheckbox`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachSelection.kt)**: Integrated with a custom `AnnotatedString` for legal link handling.
    - **[`CoachButton`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachButton.kt)**: "Send OTP" action dynamically enabled via validation logic.
- **MVI Architecture**:
    - **Contract**: [`MobileVerificationContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/MobileVerificationContract.kt).
    - **ViewModel**: [`MobileVerificationViewModel.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/MobileVerificationViewModel.kt) (handles 10-digit numeric validation and Terms acceptance).
- **Navigation**: Transitions to the OTP Verification screen upon successful number submission.

#### 4. OTP Verification Screen
The final verification step where users enter the 6-digit code sent to their mobile device.
- **Layout**: High-fidelity reproduction of `image_2.png` with a focused, minimal aesthetic.
- **Key Components**:
    - **`CoachOtpInput`**: A custom, stateless composable rendering 6 discrete numeric boxes with rounded corners and themed borders.
    - **Countdown Timer**: A coroutine-powered `timerText` that prevents OTP resend spam and updates the UI in real-time.
    - **Resend Action**: A context-aware text link that transitions from a countdown state to a clickable brand-colored action.
- **MVI Architecture**:
    - **Contract**: [`VerifyOtpContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/VerifyOtpContract.kt).
    - **ViewModel**: [`VerifyOtpViewModel.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/VerifyOtpViewModel.kt) (manages the 30s countdown logic and 6-digit validation).
- **Navigation**: Transitions to the Verification Success screen upon successful code verification.

#### 5. Verification Success Screen
A polished confirmation screen signaling the end of the identity verification flow.
- **Layout**: Centered brand mark at the top, a primary success section (large checkmark icon, bold confirmation title), and a persistent dashboard entry action at the bottom.
- **Key Components**:
    - **Success Icon**: A custom circular container using the `brandPrimary` token, housing a high-contrast checkmark.
    - **Typography**: Strictly uses `headlineMedium` for the success title and `bodyLarge` with `textSecondary` for onboarding completion instructions.
    - **Footer**: A centered "DigiLocker" verification notice using the `labelSmall` token for a non-intrusive legal confirmation.
- **MVI Architecture**:
    - **Contract**: [`VerificationSuccessContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/VerificationSuccessContract.kt).
    - **ViewModel**: [`VerificationSuccessViewModel.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/VerificationSuccessViewModel.kt) (handles final state transitions).
- **Navigation**: Transitions to the Selfie Capture screen.

#### 6. Selfie Capture Screen
The final onboarding step where users take a quick selfie or upload from their gallery to confirm their identity.
- **Peekaboo Integration**: Utilizes the `Peekaboo` library for cross-platform camera and image picker access directly in `commonMain`.
- **Key Components**:
    - **[`CoachShimmerBox`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designsystem/components/CoachShimmer.kt)**: Provides a professional skeleton loading state for the title, subtitle, and large avatar container.
    - **Circular Image Container**: A large (280dp) container with a themed border. Decodes `ByteArray` into `ImageBitmap` platform-agnosticly via Skia.
    - **Dynamic Footer**: A custom clickable text implementation for gallery uploads, triggering the `rememberImagePickerLauncher`.
- **MVI Architecture**:
    - **Contract**: [`SelfieCaptureContract.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/SelfieCaptureContract.kt).
    - **ViewModel**: [`SelfieCaptureViewModel.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/SelfieCaptureViewModel.kt) (processes raw image bytes and manages side-effects like completion).
- **Navigation**: Transitions the user to the Dashboard upon successful capture.

### Design System Showcase (`feature/home`)
A comprehensive dashboard in [`HomeScreen.kt`](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/home/ui/HomeScreen.kt) that integrates every component in the library. This serves as both a live documentation and a verification tool for UI consistency.

---

## ✅ Technical Standards
1.  **Platform Agnostic**: 100% Kotlin code in `commonMain`, with `expect`/`actual` for platform-specific system integrations (like system bar styling).
2.  **Statelessness**: All components hoist state via callbacks and immutable parameters.
3.  **Token Strictness**: No hardcoded Dp or Color values in feature code.
4.  **Iconography**: Utilizes **`Feather`** via `com.composables.icons` for cross-platform reliability and runtime stability.

# COACH - Kotlin Multiplatform Coaching Ecosystem

COACH is a high-performance, cross-platform mobile application developed using **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**. It is designed as a dual-sided marketplace connecting expert coaches with coachees, featuring a secure, identity-verified onboarding process and a pixel-perfect design system.

---

## 📲 Download the Android app

**[Download the latest version](https://github.com/sam-arth07/Coach/releases/latest/download/coach.apk)** (the link never changes), or pick an older one from [Releases](https://github.com/sam-arth07/Coach/releases).

Open the file on the phone and allow installing from the browser when Android asks. A new version installs over the old one. A debug build from Android Studio has a different signature, so uninstall that first.

---

## 🚀 Core Features

### 🔐 Secure Identity-First Onboarding
The application implements a multi-step verification pipeline to ensure platform trust:
- **Phone Auth**: Mobile number entry with localized validation and OTP (One-Time Password) verification.
- **DigiLocker Integration**: Verified identity check for secure document/profile matching.
- **Selfie Identity Matching**: A custom camera implementation that captures a real-time selfie to match against verified documents.

### 👥 Dual-Sided Marketplace
The app dynamically adapts its UI and logic based on the user's role:
- **Coachee Experience**: Browse categories, discover coaches through a curated list, view detailed coach profiles, and send interest queries.
- **Coach Experience**: Comprehensive dashboard for managing incoming queries, editing professional profiles (Bio, Expertise, Experience), and tracking engagements.

### 🎨 Design System (shared/src/commonMain/kotlin/com/example/coach/designsystem)
A custom-built, atomic design system following Material 3 principles but customized for the COACH brand:
- **Theming**: Centralized `CoachTheme` with specific color tokens (`CoachColors`), typography (`CoachTypography`), and spacing (`CoachSpacing`).
- **Components**: Statelessly designed `CoachButton`, `CoachTextField`, `CoachShimmerBox`, `CoachAvatar`, and specialized high-stakes components like `CoachSwipeableButton`.
- **Skeleton Loading**: Integrated shimmer effects across all data-heavy screens for smooth content transitions.

---

## 🛠 Tech Stack

| Category | Technology |
| :--- | :--- |
| **Framework** | [Kotlin Multiplatform (KMP)](https://kotlinlang.org/docs/multiplatform.html) |
| **UI Framework** | [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/) (Material 3) |
| **Dependency Injection** | [Koin](https://insert-koin.io/) (KMP-ready) |
| **Navigation** | [Navigation3](https://github.com/JetBrains/androidx/tree/main/navigation3) (State-based routing) |
| **Hardware Access** | CameraX with ML Kit and AVFoundation (Selfie camera), [Peekaboo](https://github.com/onseok/peekaboo) (Gallery) |
| **Imaging/Graphics** | Skia / Skiko (Hardware-accelerated rendering) |
| **Asynchrony** | Kotlin Coroutines & Flow |

---

## 🏗 Architecture: MVI (Model-View-Intent)

Every feature in the project follows a strict MVI separation to manage complexity and ensure unidirectional data flow.

### The Contract (`FeatureContract.kt`)
Defines the three pillars of the screen:
1.  **State**: A single immutable data class representing the entire UI (e.g., `isLoading`, `items`, `error`).
2.  **Intent**: User actions or system events passed to the ViewModel (e.g., `OnCaptureClick`, `OnRetry`).
3.  **Effect**: One-time side effects emitted by the ViewModel (e.g., `ShowSnackbar`, `Navigate`).

### The ViewModel (`FeatureViewModel.kt`)
- Inherits from `androidx.lifecycle.ViewModel`.
- Holds the `StateFlow` and `SharedFlow` (for Effects).
- Contains a `handleIntent()` method which acts as the entry point for all UI interactions.

---

## 📁 Deep-Dive: Project Structure

- `androidApp`: The thin entry point for Android, containing the `MainActivity` and manifest configurations.
- `iosApp`: The SwiftUI entry point for iOS, which wraps the shared `ComposeUIViewController`.
- `shared`: The logic powerhouse of the application.
    - `commonMain`: 
        - `core`: Shared data models, repository interfaces, and user session management.
        - `designsystem`: Atomic UI components and brand themes.
        - `feature`: Modularized screen logic (Onboarding, Home, Queries).
        - `navigation`: Route definitions and state-based navigation logic.
        - `di`: Global Koin module definitions (`AppModule.kt`).

---

## 📸 Technical Spotlight: Robust Camera Integration

The Selfie Capture implementation addresses complex hardware/lifecycle challenges inherent in cross-platform development:

### 1. The "BufferQueue abandoned" Solution
Native Android `SurfaceView` often crashes if removed from the composition while the camera is still streaming. We solved this by:
- **Alpha-based Hiding**: Instead of removing the `PeekabooCamera` from the UI hierarchy immediately after capture, we set its `alpha` to `0f`.
- **Delayed Detachment**: A small 300ms delay is introduced before switching the UI mode, allowing the native CameraX pipeline to finalize buffers.

### 2. User-Centric Mirroring
Front-facing cameras behave like mirrors during preview but save images "as seen". To maintain a natural experience, we track the camera mode and apply a horizontal flip to the confirmation preview if the front camera was used:
```kotlin
Modifier.graphicsLayer { scaleX = -1f } // Applied only to front-captured previews
```

### 3. State-Locked Interactions
To prevent double-clicks or conflicting states during asynchronous camera or gallery operations:
- A unified `isLoading` state combines ViewModel and Camera hardware states.
- Buttons are instantly disabled upon interaction using the MVI Intent cycle.

---

## 🏁 Development Setup

### Prerequisites
- Android Studio Ladybug (or newer)
- Xcode 15+ (for iOS)
- JDK 17+

### Getting Started
1. **Gradle Sync**: Run `./gradlew` to sync dependencies.
2. **Run Android**: Use the `:androidApp` run configuration or `./gradlew :androidApp:installDebug`.
3. **Run iOS**: 
   - Open `iosApp/iosApp.xcworkspace` in Xcode.
   - Or run `./gradlew :shared:embedAndSignAppleFrameworkForXcode` and run from Xcode.

### Releases
Merging a change to the Android app into `master` publishes a new version on GitHub Releases. Versions follow [semver](https://semver.org), and a label on the pull request says which part goes up:

| Label | Example | Use it for |
| :--- | :--- | :--- |
| none | 1.2.3 → 1.2.4 | fixes and small changes |
| `release:minor` | 1.2.3 → 1.3.0 | a new feature |
| `release:major` | 1.2.3 → 2.0.0 | a change that people have to adapt to, or that breaks older versions |

The git tags hold the version, so there is no number to edit. To release by hand, start the "Release" workflow. The signing key is set up once with `scripts/release/create_signing_key.sh`.

---
Built with ❤️ by the COACH Team using Kotlin Multiplatform.

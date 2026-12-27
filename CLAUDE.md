# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

"Coach" is a Kotlin Multiplatform + Compose Multiplatform app targeting Android and iOS only. All app code (UI included) lives in `:shared`; the other modules are thin entry points and one reusable library:

- `shared/` — Compose Multiplatform library with `commonMain`, `androidMain`, and `iosMain` source sets. Everything meaningful is in `commonMain`.
- `push/` — push notifications for any app (see its README). It must not depend on `:shared`.
- `androidApp/` — Android entry point (`MainActivity`); also wires debug-only tooling (Pluto, LeakCanary).
- `iosApp/` — Xcode project (not a Gradle module); builds against the `Shared` framework produced by `:shared`.

Do not add desktop/JVM/web targets — the desktop module was deliberately removed.

## Model usage policy

When spawning subagents, use a Sonnet-class model (`model: "sonnet"`) for implementation work, and a low-cost model (`model: "haiku"`) for menial tasks like searching, finding files, or locating code (e.g. Explore agents).

## Commands

```
./gradlew :androidApp:assembleDebug     # build Android app
./gradlew :shared:allTests :push:allTests  # run the tests
./gradlew ktlintFormat                  # fix formatting (ktlintCheck only reports)
./gradlew :detekt                       # code problems; existing ones are in config/detekt/baseline.xml
python3 scripts/ci/check_file_sizes.py  # images, fonts and other files that are too big
```

iOS: open `iosApp/` in Xcode and run from there.

`.github/workflows/checks.yml` runs all of these, plus Android lint and an iOS build, on pull requests. It skips the checks a change can't affect, by the rules in `scripts/ci/changed_areas.py`; a new top-level folder runs everything until it has a rule there. Its last job, "Ready to merge", passes only when the others do. Fix new detekt findings rather than adding them to the baseline, which should only shrink.

### Releases

Merging to master publishes a signed APK on GitHub Releases when the Android app changed (`.github/workflows/release.yml`). The version is semver and comes from the git tags, so never edit a version number. Before merging, label a pull request `release:minor` if it adds a feature, or `release:major` if it breaks something for people on older versions. Without a label it is a patch.

### R8

Release builds go through R8 in full mode, which removes and renames what it can't see being used, so a release can crash where a debug build works. After adding or updating a library, run the release app and not only the build. The rules are in `androidApp/proguard-rules.pro`, which also replaces the Clerk SDK's own, so sign in with a release build after updating Clerk. Keep rules narrow: [R8 Configuration Analyzer](https://developer.android.com/r8-analyzer) shows what each one costs. Each release has a `mapping.txt.gz` for `retrace`, which makes its crash reports readable.

## Architecture

### MVI per feature

Each screen under `shared/src/commonMain/kotlin/com/example/coach/feature/` is three files following a strict pattern (see `feature/onboarding/Landing*` as the template):

- `XContract.kt` — interface holding `State` (data class), `Intent` (sealed interface), `Effect` (sealed interface for one-shot events like navigation/snackbars).
- `XViewModel.kt` — exposes `state: StateFlow<State>` and `effect: SharedFlow<Effect>`; all input goes through `handleIntent(intent)`.
- `XScreen.kt` — stateless composable taking `(state, onIntent)`.

### Navigation and screen wiring — all centralized in `App.kt`

Navigation uses Navigation3 (`NavDisplay` + `entryProvider`). `navigation/NavViewModel.kt` owns the back stack as a plain `List<Routes>`; `navigation/Routes.kt` is a `@Serializable` sealed interface of `NavKey`s. There is no navigation logic inside feature ViewModels — they emit `Effect`s, and `App.kt` collects those effects in a `LaunchedEffect` per entry and translates them into `navViewModel.navigateTo(...)` calls or `CoachSnackbarManager.showMessage(...)`.

**Back-stack hygiene (mandatory when wiring navigation):** when leaving a one-shot screen — a submitted form, an OTP/verification step, a confirmation screen — it must NOT remain on the back stack (back would re-enter it and allow duplicate submission). Pick the right primitive in `NavViewModel`:
- `navigateTo(route)` — plain push; only for screens the user should return to (lists, detail pages).
- `openTab(tab)` — a finished form that leads to a tab (e.g. SendInterest → Chats); closes everything above the home screen.
- `navigateTo(route, popUpTo = X)` — completing a multi-step chain; trims intermediate steps back to X (e.g. the last page of a form that leads to a confirmation).
- `signUp(coachId)` — a guest who wanted something of a coach; `openStart(stack)` brings them back to that coach once they are signed up.
- `resetTo(route)` — flow boundary; new root (e.g. onboarding → home).

**Tabs:** someone who is signed in has the same four tabs in either role, `navigation/HomeTab.kt`. They show on the home screen and on a tab directly above it, and nowhere else. `feature/home/HomeTabs.kt` draws them around `NavDisplay`. A screen that is a tab takes `isTab` and shows no back arrow then. While a tab holds unsaved changes, set `NavViewModel.hasUnsavedChanges`: that hides the tabs, which would leave without asking.

A form that can lose edits asks before leaving, also for the system's back button and gesture: see `hasUnsavedChanges` and `NavigationBackHandler` in `EditCoachProfile*` and `CoacheeProfile*`.

Adding a screen requires touching four places:
1. Add the route to `navigation/Routes.kt`
2. Create Contract/ViewModel/Screen in a `feature/` package
3. Register the ViewModel in `di/AppModule.kt` (Koin `viewModelOf`) — every ViewModel must be registered here or `koinViewModel()` will fail at runtime
4. Add an `entry<Routes.X>` block in `App.kt` wiring state collection and effect handling

### Session

`core/session/SessionManager.kt` is the single owner of who is signed in, in which role, and whether onboarding is done. It restores the session at launch, and `navigation/SessionRoutes.kt` maps its state to the back stack the app opens with. Don't add another place that stores the role or decides the start screen.

- Repositories live as long as the process, so anything they cache for the signed-in person must go through `AccountScoped` (or follow `SessionManager.userIdAs`), or the next person to sign in will see it.
- Anything that polls the backend must follow `AppVisibility`, as `RemoteQueriesRepository` does. Fetching a chat marks it as read, so polling while the app is hidden would mark messages nobody has seen. For the same reason `QueriesViewModel` stops following its chat while another screen covers it.
- Signing out needs no navigation from the screen: `App.kt` follows `SessionManager.signOuts`. The same goes for changing role: it follows `roleSwitches`.
- `SessionManager.deleteAccount()` deletes the account (`feature/account/`) and ends the session like a sign-out, with `SignOutReason.AccountDeleted`. Someone who is gone stays in the other person's chats and sessions with `accountDeleted` set: don't offer writing to or rating them.
- ViewModels are scoped to their back stack entry and are recreated when a screen is opened again.

### Onboarding

`feature/onboarding/`: every step uses `OnboardingStepScreen`, which shows the progress from `OnboardingStep` and celebrates a finished step (`isDone`). A new step only needs an entry there. `YourName*` is the only place that asks everyone for their name, which the other side sees everywhere. How long a celebration lasts is up to the screen, which then sends an intent, so it survives the activity being recreated.

- The code from the text message: `core/auth/SmsCode.kt`. Android asks to read the message (SMS User Consent), iOS offers it above the keyboard through `PlatformImeOptions`, because Compose ignores `ContentType` there.
- The selfie: `core/camera/`. `CoachCamera` is CameraX with ML Kit on Android and AVFoundation on iOS; both only report where faces are, and `AutoCapture` decides in common code. Taking a photo by hand must keep working, because some phones can't find faces.

### The coach's profile

`EditCoachProfile*` is one long form for changes (`ProfileSectionForm` draws each part), and with a `section` the same form one step at a time, through `CoachProfile.setupSteps`. That is how a new coach starts after onboarding and what "Do it now" on their home screen opens. Each step is saved on its own. Once coachees can book the coach for the first time (`isBookable`), `CoachReady*` celebrates it and offers to share their page. A new step needs a `ProfileSection` with a line in `checklist()` and in `ProfileSectionForm`.

### Sessions (booking)

`feature/booking/` is the learner's and the coach's side of booking; `BookingRepository` is the only way to the data. A learner has a session as soon as they book it, the coach doesn't accept it, and either side can cancel. Only the learner can move one (`MoveSession*`), and both forms pick a time with `TimeChoice.kt`. The coach's days come from their session hours, so nothing else edits `sessionDays`; `daysOff` are single dates without sessions, and `SessionTimes*` closes single times and shares the free ones as a message (`freeTimesText`). For a coach who is ill, "Take day off" on My sessions (`takeDayOff`) adds one and cancels its sessions. Show times with `core/time/SessionTime.kt`. `nextFreeTimes()` has when each coach is free next and in which parts of the week (`PartOfWeek`), for the lists and their filter, which must work without it. Booking offers the same time in later weeks (`getLaterWeeks`), booked in one request, all or none; they are separate sessions afterwards. `BookSession*` ends with `SessionBookedScreen`, a state of the same screen (`booked`), from which back leads to My sessions. A coach has one `meetingLink` for all their online sessions, set with the hours (`Routes.SessionHours(atPlace = true)` opens the form there); `WayThere.kt` opens it, on the session and, shortly before it, on the home screens. `address` is the same for sessions in person, often a home, so show it only on a booking. Whether a session was paid (`paid`, `Payments.kt`) is only the coach's note; no money goes through the app. Sessions paid for in advance are counted by the backend: the coach sets the number on `Learner*` (`Prepaid.kt`), each booking uses one up and has `prepaid`, and the learner sees what is left while booking (`PrepaidLabels.kt`) and on `BookAgainCard`. The coach's hours are kept in the zone they were saved in, everything else is shown in the phone's zone.

A coach can open the chat with a reminder to pay or a welcome for someone new (`canWelcome`) typed in, and either side with "I'm running late" around the start (`PreparedMessages.kt`); `Routes.Queries(draft)` does that for any prepared message, and it is never sent on its own. A learner whom no free time suits asks for another one from the booking form (`askForTime`), in the chat if there is one and otherwise in `SendInterest*`, which takes a draft too. "Ask for this package" on a coach's page works the same way (`askForPackage`); the coach then notes the paid sessions as prepaid.

The learner can change the note they booked with until the session starts (`setNote`, on `SessionDetail*`).

After a session the coach can write a summary for the learner (`SessionSummary*`, `Booking.summary`), which both see on the session, followed by the ones of their earlier sessions. It is not the private note below.

The next sessions are also kept on the phone (`SavedSessions`), because the backend can take a minute to wake up and people look up a session on the way to it. A screen shows `savedUpcoming()` until the newest arrive, and says so if they don't (`isOutOfDate`). The list of chats, a learner's practice tasks, the coaches on their home screen and the coach's profile on theirs do the same. The kept profile is only to look at: saving one built from it would undo later changes. All of it goes through `AccountCache`, which is forgotten with the account and isn't backed up; use it for anything else to show at launch.

A learner with nothing booked gets `BookAgainCard` on their home screen, with the same time as their last session next week. After the coach cancelled one, it asks for a new time instead (`toRepeat`).

My sessions groups what is coming up by day (`byDay`), and the coach's home screen lists the rest of today below the next session.

A learner can ask on a coach's page, or while booking one with nothing free, for a notification once the coach can be booked again (`FreeTimeAlert`, `trySetAlert`). The backend sends it once.

For two days after a session, `AfterSessionCard` (`feature/aftersession/`) on both home screens asks the learner to rate it and the coach to write the summary and note the payment. It has a ViewModel of its own, and `AfterSessionHost` around each screen connects it.

### Notes about learners

`feature/learner/` is for coaches: the sessions with one learner so far and the coach's private note, both found by the conversation's id. `Learners*` lists everyone they teach, loaded again whenever it is shown. Who hasn't come for two weeks and has nothing booked gets "Ask them back" there (`LearnerLabels.kt`). Never show the note in the learner's view. The learner's goal above it is from their own profile (`CoacheeProfile.goal`).

### Practice

`feature/practice/`: what a coach gives a learner to do between sessions, by the conversation's id. `Practice*` is one screen for both sides: the coach adds and removes, the learner ticks off. `PracticeCard*` shows a learner what is left with all their coaches, on the home screen, with a ViewModel of its own. A tick shows at once and is taken back if the request fails. `practiceLabel()` sums it up for the coach, wherever they prepare.

### Progress

`ProgressCard` on both home screens adds up someone's sessions that took place, from their first one on. The milestones and texts are in `ProgressLabels.kt`; the backend counts the weeks in a row, in the phone's zone.

### Chats

The inbox holds the newest 100 conversations (`INBOX_SIZE`). Get another one with `QueriesRepository.thread(id)` or `search()`, so don't assume that a chat is in the inbox. What was typed and not sent stays on the phone (`ChatDrafts`).

### Reviews

A coach reads and answers their reviews on `feature/reviews/MyReviews*`; the answer is public and shows below the review on the coach's page. The backend refuses it if the learner has changed the review meanwhile (`isReviewChanged`) and drops it if they change it later.

### Suggested times

A coach can't book for a learner, but can suggest a time in the chat (`SuggestTime*`), a free one or one outside their hours (`timesToSuggest`). Only that learner can book the latter, so the booking form adds `getSuggestedTimes` to the free times. It is a message with `suggestedStartsAtEpochMs`; the learner's "Book this time" opens the normal booking form with that time picked. The coach takes one back with another message (`withdrawnStartsAtEpochMs`, `suggestionAt`). A cancelled session offers the coach the same, and opens the chat once it is sent.

### Choosing a coach

`CoachRecord` shows a coach's rating and `sessionsDone` in every list, and their page adds `peopleCoached`. The backend counts both from bookings that took place, so prefer them to anything a coach writes about themselves.

### Saved coaches

`SavedCoachRepository` holds the learner's whole list. A tap on a heart shows at once and is taken back if the request fails, so take the state of a heart from there and don't keep your own.

### Shared links

Share a coach with `coachPageUrl(id)` (`core/link/AppLinks.kt`), a page on the backend that also works without the app. Its button opens `coachapp://coach/{id}`, which both platforms hand to `AppLinks.open`; `navigation/LinkRoutes.kt` then opens the coach on top of what is on screen. A coach's id is the backend's user id, from `UserRepository.getId()`; `SessionManager` only knows Clerk's.

### Design system

`designsystem/` is a token-based design system, not raw Material3. `CoachTheme` (theme/CoachTheme.kt) provides colors, typography, spacing, and shapes through CompositionLocals — access tokens via `CoachTheme.colors`, `CoachTheme.typography`, etc., rather than `MaterialTheme`. For a moment worth celebrating use `CoachCelebrationScreen`. Reusable components are the `Coach*` composables in `designsystem/components/` (CoachButton, CoachTextField, CoachSnackbar, ...); prefer these over ad-hoc Material widgets. Global snackbars go through the `CoachSnackbarManager` singleton.

The app follows the phone's light or dark setting. `App()` applies `CoachTheme` once, around everything, so screens, sheets and dialogs don't need their own. Take every color from `CoachTheme.colors`; `Color.White` and `Color.Black` are only for what sits on a photo. Text and icons on a `brandPrimary` or `feedback*` background use `textOnPrimary`. `CoachColorsTest` checks that text is readable in both modes.

### Push notifications

`push/` is a reusable module that knows nothing about Coach; its README explains how it works and how to add it to another app. Keep it that way: what is specific to Coach is in `core/push/CoachPush.kt` (who is registered) and `navigation/NotificationRoutes.kt` (what a tap opens), and coach-backend's `internal/notification` decides what is sent. The phone also keeps a reminder of each next session (`SessionReminders.kt`, `Push.schedule`), 45 minutes before it, for when the backend sleeps; the backend's own reminder, sent earlier, replaces it. Whoever turned notifications off is told on the chats tab (`NotificationsOffCard`); anything else that promises a notification should check `rememberNotificationsBlocked()`. Without `androidApp/google-services.json` and `iosApp/iosApp/GoogleService-Info.plist` the app runs with push notifications off.

### Photos

Show a photo by passing its ref to `CoachPhoto` or `CoachProfileAvatar`. Coil (`core/image/`) downloads, scales and caches it, and the placeholder covers a missing or failed one. ViewModels keep refs in their state, never downloaded bytes.

A chat message with a `photoRef` is a photo; its text only says so. `CoachPhotoViewer` shows one photo in full.

### Platform-specific code

`Platform.kt` declares `expect` functions (`getPlatform()`, `SystemAppearance(isDark)`) with `actual` implementations in `androidMain`/`iosMain`. Follow this pattern for any new platform-divergent behavior.

### Notable libraries

- Koin for DI (single `appModule`)
- Peekaboo (`io.github.onseok:peekaboo-image-picker`) for the gallery only. The camera is our own, see Onboarding.
- composables.com icon packs, Lucide and Feather only (`:shared` keeps them to itself; every pack added slows both builds, so add one only when it is used) and `composeunstyled` components — the extra Maven repo `https://maven.composables.com/releases` in `settings.gradle.kts` exists for these
- kotlinx-serialization (routes), kotlinx-datetime

package kmp.push

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PushTest {
    private val firebase = object : PushPlatform {
        override var isRegistered = false
        var isOffline = false
        var registerCalls = 0
        var unregisterCalls = 0

        override suspend fun register() {
            registerCalls++
            if (isOffline) error("offline")
            Push.onDeviceId("phone")
        }

        override suspend fun unregister() {
            unregisterCalls++
            if (isOffline) error("offline")
        }

        override fun requestPermission() = Unit

        override suspend fun isBlocked() = true

        override fun schedule(notifications: List<ScheduledNotification>) = Unit
    }

    private val user = MutableSharedFlow<String?>(replay = 1)
    private val uploads = mutableListOf<String>()
    private var isServerDown = false

    @BeforeTest
    fun install() {
        Push.platform = firebase
    }

    @AfterTest
    fun remove() {
        Push.platform = null
    }

    private fun TestScope.launchApp() {
        Push.keepRegistered(backgroundScope, user) { id ->
            if (isServerDown) error("503")
            uploads += id
        }
        runCurrent()
    }

    @Test
    fun nothingHappensUntilItIsKnownWhoIsSignedIn() = runTest {
        firebase.isRegistered = true
        launchApp()

        assertEquals(0, firebase.registerCalls + firebase.unregisterCalls)
    }

    @Test
    fun signingInUploadsTheDevice() = runTest {
        user.emit("asha")
        launchApp()

        assertEquals("phone", uploads.last())
        assertTrue(firebase.isRegistered)
    }

    @Test
    fun failedRegistrationAndUploadAreTriedAgain() = runTest {
        firebase.isOffline = true
        isServerDown = true
        user.emit("asha")
        launchApp()

        firebase.isOffline = false
        advanceTimeBy(6.seconds)
        assertEquals(2, firebase.registerCalls)

        isServerDown = false
        advanceTimeBy(1.hours)
        assertEquals("phone", uploads.last())
    }

    @Test
    fun signingOutUnregistersAndStopsUploading() = runTest {
        user.emit("asha")
        launchApp()
        user.emit(null)
        runCurrent()
        val before = uploads.size
        Push.onDeviceId("late")
        runCurrent()

        assertEquals(1, firebase.unregisterCalls)
        assertFalse(firebase.isRegistered)
        assertEquals(before, uploads.size)
    }

    @Test
    fun signOutThatCouldNotFinishIsFinishedByTheNextLaunch() = runTest {
        firebase.isRegistered = true
        firebase.isOffline = true
        user.emit(null)
        launchApp()
        assertTrue(firebase.isRegistered)

        firebase.isOffline = false
        launchApp()
        assertFalse(firebase.isRegistered)
    }

    @Test
    fun someoneWhoNeverSignedInIsNotRegisteredOrUnregistered() = runTest {
        user.emit(null)
        launchApp()

        assertEquals(0, firebase.registerCalls + firebase.unregisterCalls)
    }

    @Test
    fun theNextPersonGetsTheDevice() = runTest {
        user.emit("asha")
        launchApp()
        uploads.clear()
        user.emit("ravi")
        runCurrent()

        assertEquals("phone", uploads.last())
    }

    @Test
    fun withoutFirebaseItDoesNothing() = runTest {
        Push.platform = null
        user.emit("asha")
        launchApp()
        Push.requestPermission()

        assertEquals(0, firebase.registerCalls)
    }

    @Test
    fun tapThatStartedTheAppWaitsForIt() = runTest {
        Push.onTap(mapOf("id" to "1"))

        assertEquals(mapOf("id" to "1"), Push.opened.first())
    }

    @Test
    fun onlyTheServersOwnDataIsPassedOn() {
        val raw = mapOf(
            "threadId" to "1",
            "google.message_id" to "x",
            "gcm.message_id" to "x",
            "push.title" to "Asha",
            "from" to "123",
            "collapse_key" to "x",
            "aps" to mapOf("alert" to "hi"),
            "count" to 3,
            null to "x"
        )

        assertEquals(mapOf("threadId" to "1"), messageData(raw))
    }

    @Test
    fun schedulesWhatIsStillToCome() {
        fun at(id: String, epochMs: Long) = ScheduledNotification(id, epochMs, epochMs + 10, title = "", body = "")
        val all = listOf(at("later", 300), at("past", 95), at("late", 95), at("tooLate", 80), at("soon", 200), at("off", 200))
        val wanted = all.toSchedule(takenBack = listOf("off"), pending = setOf("late", "tooLate", "off"), nowEpochMs = 100)
        assertEquals(listOf("late", "soon", "later"), wanted.map { it.id })
    }

    @Test
    fun schedulesNoMoreThanAPhoneKeeps() {
        val all = List(100) { ScheduledNotification("$it", 100L - it, 200, title = "", body = "") }
        val kept = all.toSchedule(takenBack = emptyList(), nowEpochMs = 0)
        assertEquals(60, kept.size)
        assertEquals("99", kept.first().id)
    }

    @Test
    fun remembersTheNewestThatWereTakenBack() {
        val ids = (1..100).fold(listOf("again")) { all, id -> all.andTakenBack("$id") }.andTakenBack("50")
        assertEquals(60, ids.size)
        assertEquals("50", ids.last())
        assertEquals(1, ids.count { it == "50" })
    }

    @Test
    fun forgetsWhatWasTakenBackOnceTheAppKnows() {
        val asked = listOf(ScheduledNotification("a", 1, 2, title = "", body = ""))
        assertEquals(listOf("a"), listOf("b", "a").stillAskedFor(asked))
        assertEquals(emptyList(), listOf("a").stillAskedFor(emptyList()))
    }
}

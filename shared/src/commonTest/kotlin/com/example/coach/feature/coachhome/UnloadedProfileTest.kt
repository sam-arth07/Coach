package com.example.coach.feature.coachhome

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.MockBookingRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockProfileImageRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.session.AccountScoped
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** A profile that failed to load must never be saved back as blanks. */
@OptIn(ExperimentalCoroutinesApi::class)
class UnloadedProfileTest {
    private val onServer = CoachProfile(name = "Asha", bio = "Ten years of yoga")
    private lateinit var repository: FakeServerProfileRepository

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.openOffline() {
        val session = SessionManager(
            FakeAuthClient(AuthState.SignedIn("user-1", null)),
            FakeUserRepository(roles = listOf(UserRole.COACH)),
            InMemorySessionStore(),
            backgroundScope
        )
        repository = FakeServerProfileRepository(onServer, session, backgroundScope)
        repository.isOffline = true
        settle()
    }

    private fun TestScope.settle() = advanceTimeBy(5_000)

    @Test
    fun availabilityToggleKeepsTheRestOfTheProfile() = runTest {
        openOffline()
        val queries = MockQueriesRepository()
        val bookings = MockBookingRepository(MockCoachRepository(repository), queries)
        val viewModel = CoachHomeViewModel(repository, queries, bookings)
        settle()
        assertNotNull(viewModel.state.value.error)
        // From earlier, and never saved back.
        assertEquals("From earlier", viewModel.state.value.profile?.name)

        viewModel.handleIntent(CoachHomeContract.Intent.OnAvailabilityToggled)
        settle()
        assertEquals(onServer, repository.server)
        assertEquals(false, viewModel.state.value.profile?.availabilitySet)

        repository.isOffline = false
        viewModel.handleIntent(CoachHomeContract.Intent.OnAvailabilityToggled)
        settle()
        assertEquals(onServer.copy(availabilitySet = true), repository.server)
        assertEquals(repository.server, viewModel.state.value.profile)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun editFormCannotBeSavedUntilItIsFilledIn() = runTest {
        openOffline()
        val viewModel = EditCoachProfileViewModel(repository, MockCoachRepository(repository), MockProfileImageRepository())
        viewModel.handleIntent(EditCoachProfileContract.Intent.Load(null))
        settle()
        assertNotNull(viewModel.state.value.error)

        repository.isOffline = false
        viewModel.handleIntent(EditCoachProfileContract.Intent.OnSaveClicked)
        settle()
        assertEquals(onServer, repository.server)

        viewModel.handleIntent(EditCoachProfileContract.Intent.Retry)
        settle()
        assertNull(viewModel.state.value.error)
        assertEquals("Ten years of yoga", viewModel.state.value.bio)
    }
}

private class FakeServerProfileRepository(
    var server: CoachProfile,
    session: SessionManager,
    scope: CoroutineScope
) : CoachProfileRepository {
    var isOffline = false

    private val scoped = AccountScoped(session, UserRole.COACH, CoachProfile(), scope) { respond { server } }
    override val profile = scoped.value

    override fun savedProfile() = CoachProfile(name = "From earlier")

    override suspend fun ensureLoaded() = scoped.awaitLoaded()

    override suspend fun reload() = scoped.update { respond { server } }

    override suspend fun update(profile: CoachProfile) = scoped.update {
        respond {
            server = profile
            profile
        }
    }

    private fun respond(block: () -> CoachProfile): CoachProfile {
        if (isOffline) error("offline")
        return block()
    }
}

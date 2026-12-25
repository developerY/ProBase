package com.zoewave.probase.zoebrew.features.onboarding

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository

class OnboardingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `validation logic works`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = OnboardingViewModel(prefs, ordering)
        
        vm.uiState.test {
            val initialState = awaitItem()

            vm.onEvent(OnboardingEvent.NameChanged("Test"))
            var state2 = awaitItem()
            if (state2.name == "") state2 = awaitItem()
            if (state2.nameError == "Name cannot be blank") state2 = awaitItem()

            vm.onEvent(OnboardingEvent.EmailChanged("invalid"))
            var state3 = awaitItem()
            if (state3.email == "") state3 = awaitItem()
            if (state3.emailError == null) state3 = awaitItem()
            assertEquals("Invalid email address", state3.emailError)

            vm.onEvent(OnboardingEvent.EmailChanged("test@example.com"))
            var state4 = awaitItem()
            if (state4.emailError != null) state4 = awaitItem()
            assertNull(state4.emailError)
            assertTrue(state4.canSubmit)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `submit sign in calls preferences repository`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = OnboardingViewModel(prefs, ordering)

        vm.onEvent(OnboardingEvent.NameChanged("Maya Lin"))
        vm.onEvent(OnboardingEvent.EmailChanged("maya@example.com"))
        vm.onEvent(OnboardingEvent.SignIn)

        coVerify(exactly = 1) { ordering.signInMember("Maya Lin", "maya@example.com") }
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("form is emptied for the next sign-in", "", state.name + state.email)
        }
    }

    @Test
    fun `submit guest calls preferences repository`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = OnboardingViewModel(prefs, ordering)

        vm.onEvent(OnboardingEvent.ContinueAsGuest)

        coVerify(exactly = 1) { prefs.completeOnboardingAsGuest() }
    }
}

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

class OnboardingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `validation logic works`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val vm = OnboardingViewModel(prefs)
        
        vm.uiState.test {
            val initialState = awaitItem()

            vm.updateName("Test")
            var state2 = awaitItem()
            if (state2.name == "") state2 = awaitItem()
            if (state2.nameError == "Name cannot be blank") state2 = awaitItem()

            vm.updateEmail("invalid")
            var state3 = awaitItem()
            if (state3.email == "") state3 = awaitItem()
            if (state3.emailError == null) state3 = awaitItem()
            assertEquals("Invalid email address", state3.emailError)

            vm.updateEmail("test@example.com")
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
        val vm = OnboardingViewModel(prefs)

        vm.updateName("Maya Lin")
        vm.updateEmail("maya@example.com")
        vm.submitSignIn()

        coVerify(exactly = 1) { prefs.signInMember("Maya Lin", "maya@example.com") }
    }

    @Test
    fun `submit guest calls preferences repository`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val vm = OnboardingViewModel(prefs)

        vm.submitGuest()

        coVerify(exactly = 1) { prefs.completeOnboardingAsGuest() }
    }
}

package com.zoewave.probase.zoebrew.features.account

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.DietaryPreferenceTag
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `account deletion confirmation guard`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = AccountViewModel(mockk(relaxed = true), ordering, mockk(relaxed = true))
        
        vm.uiState.test {
            vm.requestAccountDeletion("WRONG")
            coVerify(exactly = 0) { ordering.requestAccountDeletion() }
            vm.requestAccountDeletion("DELETE")
            coVerify(exactly = 1) { ordering.requestAccountDeletion() }
            awaitItem()
            assertTrue(true)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggle dietary preference delegates to preferences repository`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val vm = AccountViewModel(mockk(relaxed = true), mockk(relaxed = true), prefs)

        vm.toggleDietaryPreference(DietaryPreferenceTag.VEGAN_HIGHLIGHT)
        coVerify(exactly = 1) { prefs.toggleDietaryPreference(DietaryPreferenceTag.VEGAN_HIGHLIGHT) }
    }

    @Test
    fun `sign out to guest delegates to preferences repository`() = runTest {
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val vm = AccountViewModel(mockk(relaxed = true), mockk(relaxed = true), prefs)

        vm.signOutToGuest()
        coVerify(exactly = 1) { prefs.signOutToGuest() }
    }
}

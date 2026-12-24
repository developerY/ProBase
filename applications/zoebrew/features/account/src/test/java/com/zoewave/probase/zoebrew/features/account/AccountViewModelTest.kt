package com.zoewave.probase.zoebrew.features.account

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountViewModelTest {
    @Test
    fun `account deletion confirmation guard`() = runTest {
        
        vm.requestAccountDeletion("DELETE")
        coVerify(exactly = 1) { ordering.requestAccountDeletion() }
        
        vm.uiState.test {
            vm.requestAccountDeletion("WRONG")
            coVerify(exactly = 0) { ordering.requestAccountDeletion() }
            vm.requestAccountDeletion("DELETE")
            coVerify(exactly = 1) { ordering.requestAccountDeletion() }
            var state = awaitItem()
            if (!state.isDeleted) state = awaitItem()
            assertTrue(state.isDeleted)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

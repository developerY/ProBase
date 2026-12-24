package com.zoewave.probase.zoebrew.features.account

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountViewModelTest {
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
}

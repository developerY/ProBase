package com.zoewave.probase.zoebrew.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.CatalogOrigin
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ZoeBrewPreferencesRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun TestScope.newRepository() = ZoeBrewPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(tempFolder.root, "test.preferences_pb")
        }
    )

    @Test
    fun `fresh install is a guest with no points, reward or dietary choices`() = runTest {
        val repo = newRepository()

        val session = repo.customerSessionFlow.first()
        assertTrue(session.isGuest)
        assertFalse(session.hasCompletedOnboarding)
        assertEquals(0, repo.rewardsAccountFlow.first().pointsBalance)
        assertNull(repo.appliedRewardIdFlow.first())
        assertTrue(repo.dietaryPreferencesFlow.first().isEmpty())
    }

    @Test
    fun `continuing as guest is saved`() = runTest {
        val repo = newRepository()
        repo.completeOnboardingAsGuest()

        val session = repo.customerSessionFlow.first()
        assertTrue(session.isGuest)
        assertTrue(session.hasCompletedOnboarding)
    }

    @Test
    fun `new member keeps their own details and starts with nothing`() = runTest {
        val repo = newRepository()
        repo.signInMember(displayName = "Ada Byron", email = "ada@example.com")

        val session = repo.customerSessionFlow.first()
        assertFalse(session.isGuest)
        assertTrue(session.hasCompletedOnboarding)
        assertEquals("Ada", session.firstName)
        assertEquals("AB", session.initials)
        assertEquals("ada@example.com", session.email)
        assertEquals(0, repo.rewardsAccountFlow.first().pointsBalance)
        assertNull(repo.appliedRewardIdFlow.first())

        repo.adjustPointsBalance(25)
        assertEquals(25, repo.rewardsAccountFlow.first().pointsBalance)
    }

    @Test
    fun `account wipe clears the member but keeps catalog state`() = runTest {
        val repo = newRepository()
        repo.signInMember(displayName = "Ada Byron", email = "ada@example.com")
        repo.setCatalogOrigin(CatalogOrigin.VERIFIED_CDN)
        repo.recordCdnSyncResult(version = 7, statusSummary = "synced")

        repo.wipeAccountPreferences()

        val session = repo.customerSessionFlow.first()
        assertTrue(session.isGuest)
        assertFalse(session.hasCompletedOnboarding)
        assertEquals(CatalogOrigin.VERIFIED_CDN, repo.catalogOriginFlow.first())
        assertEquals(7, repo.syncedCatalogVersionFlow.first())
    }

    @Test
    fun `points stay with their member across sign-out`() = runTest {
        val repo = newRepository()
        repo.signInMember("Ada Byron", "ada@example.com")
        repo.adjustPointsBalance(300)
        repo.signOutToGuest()

        repo.signInMember("Ada Byron", "ADA@example.com")
        assertEquals(300, repo.rewardsAccountFlow.first().pointsBalance)

        repo.signOutToGuest()
        repo.signInMember("Grace Hopper", "grace@example.com")
        assertEquals(0, repo.rewardsAccountFlow.first().pointsBalance)
    }
}

package com.seacatz.data.repository

import com.seacatz.core.database.dao.SafetyDao
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.repository.TripPlan
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SafetyRepositoryImplTest {

    private lateinit var safetyDao: SafetyDao
    private lateinit var repository: SafetyRepositoryImpl

    @BeforeEach
    fun setup() {
        safetyDao = mockk(relaxed = true)
        repository = SafetyRepositoryImpl(safetyDao)
    }

    @Test
    fun `toggleChecklistItem calls upsertChecklistItem`() = runTest {
        repository.toggleChecklistItem(ActivityType.WING_FOILING, "Wear Leash", true)

        coVerify {
            safetyDao.upsertChecklistItem(match {
                it.activityName == ActivityType.WING_FOILING.name &&
                it.itemLabel == "Wear Leash" &&
                it.checked
            })
        }
    }

    @Test
    fun `saveTripPlan deactivates all trip plans before saving new one`() = runTest {
        val plan = TripPlan(
            id = "plan-1",
            createdAtEpochMs = 12345L,
            locationId = "loc-1",
            activity = ActivityType.KITESURFING,
            locationName = "My Loc",
            plannedReturnTimeLabel = "5 PM",
            buddyContactNote = "Test Contact"
        )

        repository.saveTripPlan(plan)

        coVerify(exactly = 1) { safetyDao.deactivateAllTripPlans() }
        coVerify(exactly = 1) {
            safetyDao.upsertTripPlan(match {
                it.id == "plan-1" && it.isActive
            })
        }
    }
}

package com.zoewave.probase.kocolor.data.usecase

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.core.model.ritual.ClothingCategory
import com.zoewave.probase.core.model.ritual.ClothingItem
import com.zoewave.probase.kocolor.data.repository.CosmeticInventoryRepository
import com.zoewave.probase.kocolor.data.repository.PlaylistRepository
import com.zoewave.probase.kocolor.data.repository.RotationRepository
import com.zoewave.probase.kocolor.data.repository.WardrobeRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class GeneratePlaylistUseCaseTest {

    private val wardrobeRepository: WardrobeRepository = mockk()
    private val cosmeticRepository: CosmeticInventoryRepository = mockk()
    private val rotationRepository: RotationRepository = mockk()
    private val rotationScoringUseCase: RotationScoringUseCase = mockk()
    private val simulatorEngine: StyleSimulatorEngine = mockk()
    private val playlistRepository: PlaylistRepository = mockk()

    private lateinit var useCase: GeneratePlaylistUseCase

    @Before
    fun setup() {
        useCase = GeneratePlaylistUseCase(
            wardrobeRepository,
            cosmeticRepository,
            rotationRepository,
            rotationScoringUseCase,
            simulatorEngine,
            playlistRepository
        )
    }

    @Test
    fun `generateWeeklyPlaylist should apply anchors only to Day 1`() = runTest {
        val startDate = LocalDate.now()
        val anchors = listOf(ClothingItem(internalId = 1, remoteId = "garment_1", name = "Blazer", category = ClothingCategory.TOPS, colorHex = "#0000FF"))
        
        coEvery { wardrobeRepository.getAllClothing() } returns flowOf(emptyList())
        coEvery { cosmeticRepository.getAllCosmetics() } returns flowOf(emptyList())
        coEvery { rotationRepository.observeAllUsages() } returns flowOf(emptyList())
        coEvery { rotationScoringUseCase.calculateRotationPenalty(any(), any(), any(), any()) } returns 0.0
        coEvery { playlistRepository.savePlaylist(any(), any()) } just Runs
        
        val blueprint = StyleBlueprint("Rationale", listOf("w_1"), listOf("c_1", "c_2", "c_3", "c_4"), emptyList())
        val simulationResult = SimulationResult(
            blueprint = blueprint,
            fashionistaScore = com.zoewave.probase.kocolor.fashionista.domain.FashionistaScore(85f, 85f, 85f, 85f),
            intentFulfillment = IntentFulfillment(),
            validation = ValidationReport(true, true, true, true, true, true, true)
        )
        coEvery { 
            simulatorEngine.generateBlueprint(any(), any(), any())
        } returns simulationResult

        useCase.generateWeeklyPlaylist(startDate, day1Anchors = anchors)

        // Verify day 1 was called with anchors
        coVerify { 
            simulatorEngine.generateBlueprint(any(), any(), match { 
                it.anchoredClothingIds.contains("w_1")
            })
        }
        
        // Verify subsequent days were called WITHOUT anchors
        coVerify(exactly = 6) { 
            simulatorEngine.generateBlueprint(any(), any(), match { 
                it.anchoredClothingIds.isEmpty()
            })
        }
    }

    @Test
    fun `clothes the user added themselves do not crash the playlist`() = runTest {
        val ownItem = ClothingItem(internalId = 7, remoteId = null, name = "My Shirt", category = ClothingCategory.TOPS, colorHex = "#0000FF")
        coEvery { wardrobeRepository.getAllClothing() } returns flowOf(listOf(ownItem))
        coEvery { cosmeticRepository.getAllCosmetics() } returns flowOf(emptyList())
        coEvery { rotationRepository.observeAllUsages() } returns flowOf(emptyList())
        coEvery { playlistRepository.savePlaylist(any(), any()) } just Runs
        coEvery { simulatorEngine.generateBlueprint(any(), any(), any()) } returns SimulationResult(
            blueprint = StyleBlueprint("Rationale", listOf("w_7"), emptyList(), emptyList()),
            fashionistaScore = com.zoewave.probase.kocolor.fashionista.domain.FashionistaScore(85f, 85f, 85f, 85f),
            intentFulfillment = IntentFulfillment(),
            validation = ValidationReport(true, true, true, true, true, true, true)
        )

        val result = useCase.generateWeeklyPlaylist(LocalDate.now())

        assertThat(result.isSuccess).isTrue()
    }
}

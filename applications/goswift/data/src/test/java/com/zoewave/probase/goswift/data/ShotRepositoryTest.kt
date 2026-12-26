package com.zoewave.probase.goswift.data

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import com.zoewave.probase.goswift.database.ShotDao
import com.zoewave.probase.goswift.database.ShotEntity
import com.zoewave.probase.goswift.model.CaffeineShot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.util.Optional

class ShotRepositoryTest {

    private lateinit var fakeDao: FakeShotDao
    private lateinit var repository: ShotRepositoryImpl

    @Before
    fun setup() {
        fakeDao = FakeShotDao()
        repository = ShotRepositoryImpl(fakeDao, Optional.empty())
    }

    @Test
    fun `addShot persists entity and emits external CaffeineShot model`() = runTest {
        val shot = CaffeineShot(
            id = "shot-1",
            mg = 80,
            timestamp = 1_766_500_000_000L,
            sourceName = "Espresso",
            isPlanned = false
        )

        repository.addShot(shot)

        val stored = repository.getAllShots().first()
        assertThat(stored).containsExactly(shot)
    }

    @Test
    fun `addShot preserves planned dose metadata`() = runTest {
        val planned = CaffeineShot(
            id = "planned-1",
            mg = 20,
            timestamp = 1_766_510_000_000L,
            sourceName = "Afternoon Microdose",
            isPlanned = true
        )

        repository.addShot(planned)

        val stored = repository.getAllShots().first().single()
        assertThat(stored.isPlanned).isTrue()
        assertThat(stored.sourceName).isEqualTo("Afternoon Microdose")
    }

    @Test
    fun `deleteShot removes only matching record`() = runTest {
        val first = CaffeineShot(id = "s1", mg = 40, timestamp = 1_000L, sourceName = "Green Tea")
        val second = CaffeineShot(id = "s2", mg = 95, timestamp = 2_000L, sourceName = "Drip Coffee")
        repository.addShot(first)
        repository.addShot(second)

        repository.deleteShot("s1")

        assertThat(repository.getAllShots().first()).containsExactly(second)
    }

    @Test
    fun `deleteAllShots clears entire local log history`() = runTest {
        repository.addShot(CaffeineShot(id = "s1", mg = 40, timestamp = 1_000L))
        repository.addShot(CaffeineShot(id = "s2", mg = 80, timestamp = 2_000L))

        repository.deleteAllShots()

        assertThat(repository.getAllShots().first()).isEmpty()
    }

    @Test
    fun `caffeine logged on the watch is sent, planned doses are not`() = runTest {
        val sent = mutableListOf<WatchLog>()
        val watchRepository = ShotRepositoryImpl(fakeDao, Optional.of(WatchLogSender { sent += it }))

        watchRepository.addShot(CaffeineShot(id = "s1", mg = 80, timestamp = 1_000L, sourceName = "Espresso 80mg"))
        watchRepository.addShot(CaffeineShot(id = "s2", mg = 20, timestamp = 2_000L, isPlanned = true))

        assertThat(sent).containsExactly(WatchLog.Caffeine("s1", 1_000L, "Espresso 80mg", 80))
    }

    private class FakeShotDao : ShotDao {
        private val entities = MutableStateFlow<List<ShotEntity>>(emptyList())

        override fun getAllShots(): Flow<List<ShotEntity>> = entities

        override suspend fun insertShot(shot: ShotEntity) {
            entities.value = (entities.value.filterNot { it.id == shot.id } + shot)
                .sortedByDescending { it.timestamp }
        }

        override suspend fun deleteShot(id: String) {
            entities.value = entities.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllShots() {
            entities.value = emptyList()
        }
    }
}

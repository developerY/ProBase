package com.zoewave.probase.seaweed.features.spendingcontrol.data

import com.zoewave.probase.seaweed.database.EnvelopeDao
import com.zoewave.probase.seaweed.database.EnvelopeEntity
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.Envelope
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.EnvelopePriority
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.EnvelopeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class RoomEnvelopeRepository @Inject constructor(
    private val dao: EnvelopeDao
) : EnvelopeRepository {

    override fun getAllEnvelopes(): Flow<List<Envelope>> {
        return dao.observeAllEnvelopes().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getEnvelopeForCategory(categoryId: String): Envelope? {
        val envelopes = getAllEnvelopes().firstOrNull() ?: emptyList()
        return envelopes.find { categoryId in it.categoryIds }
    }

    override suspend fun updateSpentAmount(envelopeId: String, amountCents: Long) {
        val current = dao.getEnvelopeById(envelopeId) ?: return
        dao.updateSpent(envelopeId, current.spentMinor + amountCents)
    }

    override suspend fun saveEnvelope(envelope: Envelope) {
    override suspend fun deleteEnvelope(envelopeId: String) {
        dao.deleteById(envelopeId)
    }

        dao.insertOrUpdate(envelope.toEntity())
    }

    private fun EnvelopeEntity.toDomain(): Envelope {
        val categories = try {
            Json.decodeFromString<List<String>>(categoryIdsJson)
        } catch (_: Exception) {
            emptyList()
        }
        val prio = try {
            EnvelopePriority.valueOf(priority)
        } catch (_: Exception) {
            EnvelopePriority.NORMAL
        }
        return Envelope(
            id = envelopeId,
            name = name,
            monthlyLimitCents = limitMinor,
            currentSpentCents = spentMinor,
            categoryIds = categories,
            priority = prio
        )
    }

    private fun Envelope.toEntity(): EnvelopeEntity {
        return EnvelopeEntity(
            envelopeId = id,
            name = name,
            limitMinor = monthlyLimitCents,
            spentMinor = currentSpentCents,
            categoryIdsJson = Json.encodeToString(categoryIds),
            priority = priority.name
        )
    }
}

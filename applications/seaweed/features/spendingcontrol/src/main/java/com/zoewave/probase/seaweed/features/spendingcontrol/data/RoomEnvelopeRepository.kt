package com.zoewave.probase.seaweed.features.spendingcontrol.data

import com.zoewave.probase.seaweed.database.EnvelopeDao
import com.zoewave.probase.seaweed.database.EnvelopeEntity
import com.zoewave.probase.seaweed.database.TransactionDao
import com.zoewave.probase.seaweed.database.TransactionEntity
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.Envelope
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.EnvelopePriority
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.EnvelopeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs

class RoomEnvelopeRepository @Inject constructor(
    private val dao: EnvelopeDao,
    private val transactionDao: TransactionDao,
    private val clock: Clock
) : EnvelopeRepository {

    override fun getAllEnvelopes(): Flow<List<Envelope>> {
        return combine(
            dao.observeAllEnvelopes(),
            transactionDao.getAllTransactions()
        ) { envelopes, transactions ->
            val monthStartMs = ZonedDateTime.now(clock)
                .withDayOfMonth(1)
                .truncatedTo(ChronoUnit.DAYS)
                .toInstant()
                .toEpochMilli()
            val monthExpenses = transactions.filter { it.timestamp >= monthStartMs && it.amountCents < 0L }
            envelopes.map { entity -> entity.toDomain(monthExpenses) }
        }
    }

    override suspend fun getEnvelopeForCategory(categoryId: String): Envelope? {
        val envelopes = getAllEnvelopes().firstOrNull() ?: emptyList()
        return envelopes.find { categoryId in it.categoryIds }
    }

    override suspend fun updateSpentAmount(envelopeId: String, amountCents: Long) {
        dao.incrementSpent(envelopeId, amountCents)
    }

    override suspend fun moveFunds(fromEnvelopeId: String, toEnvelopeId: String, amountCents: Long) {
        if (amountCents <= 0L || fromEnvelopeId == toEnvelopeId) return
        dao.moveFunds(fromEnvelopeId, toEnvelopeId, amountCents)
    }

    override suspend fun saveEnvelope(envelope: Envelope) {
        dao.insertOrUpdate(envelope.toEntity())
    }

    override suspend fun deleteEnvelope(envelopeId: String) {
        dao.deleteById(envelopeId)
    }

    override suspend fun clearAllEnvelopes() {
        dao.deleteAllEnvelopes()
    }

    private fun EnvelopeEntity.toDomain(monthExpenses: List<TransactionEntity>): Envelope {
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
        val categorySet = categories.toSet()
        val reactiveMonthSpent = monthExpenses
            .filter { it.categoryId in categorySet }
            .sumOf { abs(it.amountCents) }

        return Envelope(
            id = envelopeId,
            name = name,
            monthlyLimitCents = limitMinor,
            currentSpentCents = reactiveMonthSpent + spentMinor,
            categoryIds = categories,
            priority = prio
        )
    }

    private fun Envelope.toEntity(): EnvelopeEntity {
        return EnvelopeEntity(
            envelopeId = id,
            name = name,
            monthlyLimitCents.coerceAtLeast(0L),
            spentMinor = 0L,
            categoryIdsJson = Json.encodeToString(categoryIds),
            priority = priority.name,
            createdAtEpochMs = clock.millis()
        )
    }
}

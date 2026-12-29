package com.zoewave.probase.seaweed.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface EnvelopeDao {
    @Query("SELECT * FROM envelopes")
    fun observeAllEnvelopes(): Flow<List<EnvelopeEntity>>

    @Query("SELECT * FROM envelopes WHERE envelopeId = :id")
    suspend fun getEnvelopeById(id: String): EnvelopeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(envelope: EnvelopeEntity)

    @Query("DELETE FROM envelopes WHERE envelopeId = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE envelopes SET spentMinor = :spentMinor WHERE envelopeId = :id")
    suspend fun updateSpent(id: String, spentMinor: Long)

    @Query("UPDATE envelopes SET spentMinor = MAX(0, spentMinor + :deltaMinor) WHERE envelopeId = :id")
    suspend fun incrementSpent(id: String, deltaMinor: Long)

    @Query("DELETE FROM envelopes")
    suspend fun deleteAllEnvelopes()

    @Transaction
    suspend fun moveFunds(fromId: String, toId: String, amountMinor: Long) {
        val from = getEnvelopeById(fromId) ?: return
        val to = getEnvelopeById(toId) ?: return
        require(amountMinor > 0) { "Amount must be positive" }
        insertOrUpdate(from.copy(limitMinor = (from.limitMinor - amountMinor).coerceAtLeast(0L)))
        insertOrUpdate(to.copy(limitMinor = to.limitMinor + amountMinor))
    }
}

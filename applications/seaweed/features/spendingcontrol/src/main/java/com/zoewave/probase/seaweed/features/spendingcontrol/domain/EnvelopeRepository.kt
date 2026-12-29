package com.zoewave.probase.seaweed.features.spendingcontrol.domain

import kotlinx.coroutines.flow.Flow

interface EnvelopeRepository {
    fun getAllEnvelopes(): Flow<List<Envelope>>
    suspend fun getEnvelopeForCategory(categoryId: String): Envelope?
    suspend fun updateSpentAmount(envelopeId: String, amountCents: Long)
    suspend fun moveFunds(fromEnvelopeId: String, toEnvelopeId: String, amountCents: Long)
    suspend fun saveEnvelope(envelope: Envelope)
    suspend fun deleteEnvelope(envelopeId: String)
    suspend fun clearAllEnvelopes()
}

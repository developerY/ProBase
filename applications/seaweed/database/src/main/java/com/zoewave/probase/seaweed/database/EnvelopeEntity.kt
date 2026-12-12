package com.zoewave.probase.seaweed.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "envelopes")
data class EnvelopeEntity(
    @PrimaryKey val envelopeId: String,
    val name: String,
    val limitMinor: Long,
    val spentMinor: Long = 0L,
    val categoryIdsJson: String = "[]",
    val priority: String = "NORMAL",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

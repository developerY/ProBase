package com.zoewave.probase.gotmind.model

data class ZenStats(
    val totalMindfulMinutes: Int = 0,
    val currentStreak: Int = 0,
    val lastSessionTimestamp: Long = 0L
)
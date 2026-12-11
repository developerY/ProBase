package com.zoewave.probase.applications.photodo.db.util

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object PhotoDoDateFormatter {
    fun formatUtcDueDate(millis: Long, pattern: String = "MMM dd"): String {
        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
        val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
        return date.format(formatter)
    }
}

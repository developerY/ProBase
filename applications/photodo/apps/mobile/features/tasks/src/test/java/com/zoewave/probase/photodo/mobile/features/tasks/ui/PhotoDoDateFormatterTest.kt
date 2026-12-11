package com.zoewave.probase.photodo.mobile.features.tasks.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.applications.photodo.db.util.PhotoDoDateFormatter
import org.junit.Test
import java.time.Instant
import java.util.TimeZone

class PhotoDoDateFormatterTest {

    @Test
    fun `utc midnight millis formats as correct utc date regardless of local timezone`() {
        val originalTz = TimeZone.getDefault()
        try {
            // Set timezone to America/New_York (UTC-4 / UTC-5)
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))

            // Oct 24, 2026 00:00:00 UTC
            val oct24UtcMillis = Instant.parse("2026-10-24T00:00:00Z").toEpochMilli()

            val formattedDate = PhotoDoDateFormatter.formatUtcDueDate(oct24UtcMillis, "MMM dd, yyyy")

            // Must format as Oct 24, 2026, NOT Oct 23, 2026
            assertThat(formattedDate).contains("Oct 24")
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}

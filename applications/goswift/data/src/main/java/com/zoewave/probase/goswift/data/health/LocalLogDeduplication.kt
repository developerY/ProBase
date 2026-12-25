package com.zoewave.probase.goswift.data.health

import androidx.health.connect.client.records.metadata.Metadata

/**
 * True for the Health Connect copy of a log that GoSwift also stores in Room (tagged with the
 * Room id as clientRecordId). Room is authoritative for those, so the copy must be skipped:
 * counting it would double the total, or bring back a log the user deleted locally.
 */
internal fun Metadata.isCopyOfLocalLog(ownPackageName: String): Boolean =
    clientRecordId != null && dataOrigin.packageName == ownPackageName

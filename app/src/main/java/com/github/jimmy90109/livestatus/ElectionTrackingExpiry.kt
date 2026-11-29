package com.github.jimmy90109.livestatus

import java.time.LocalDate
import java.time.ZoneId

/** Fixed election-night cutoff in Taiwan, independent of the device's timezone. */
internal object ElectionTrackingExpiry {
    val CUTOFF_MILLIS: Long = LocalDate.of(2026, 11, 29)
        .atStartOfDay(ZoneId.of("Asia/Taipei")).toInstant().toEpochMilli()

    fun remaining(expiresAtMillis: Long, nowMillis: Long): Long =
        (minOf(expiresAtMillis, CUTOFF_MILLIS) - nowMillis).coerceAtLeast(0)

    fun deadline(previousDeadline: Long, nowMillis: Long): Long =
        if (previousDeadline > nowMillis) minOf(previousDeadline, CUTOFF_MILLIS)
        else CUTOFF_MILLIS
}

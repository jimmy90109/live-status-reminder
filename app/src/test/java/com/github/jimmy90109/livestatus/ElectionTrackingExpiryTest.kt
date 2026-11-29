package com.github.jimmy90109.livestatus

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ElectionTrackingExpiryTest {
    private fun taiwan(value: String) = ZonedDateTime.parse(value + "+08:00[Asia/Taipei]").toInstant().toEpochMilli()

    @Test fun afternoonStartEndsAtElectionNightMidnightRatherThanSixHoursLater() {
        val start = taiwan("2026-11-28T14:00:00")
        val cutoff = taiwan("2026-11-29T00:00:00")
        assertEquals(cutoff, ElectionTrackingExpiry.deadline(0, start))
        assertEquals(10 * 60 * 60 * 1000L, ElectionTrackingExpiry.remaining(cutoff, start))
    }

    @Test fun laterStartDoesNotExtendIntoTheNextDay() {
        val start = taiwan("2026-11-28T23:59:00")
        val cutoff = ElectionTrackingExpiry.deadline(0, start)
        assertEquals(60_000L, ElectionTrackingExpiry.remaining(cutoff, start))
        assertEquals(cutoff, ElectionTrackingExpiry.deadline(0, taiwan("2026-11-29T18:00:00")))
        assertEquals(0L, ElectionTrackingExpiry.remaining(cutoff, cutoff))
        assertEquals(0L, ElectionTrackingExpiry.remaining(cutoff, cutoff + 1))
    }

    @Test fun interruptedSessionKeepsEarlierDeadlineAndCannotPassMidnight() {
        val start = taiwan("2026-11-28T20:00:00")
        assertEquals(start + 2_000, ElectionTrackingExpiry.deadline(start + 2_000, start))
        val cutoff = ElectionTrackingExpiry.CUTOFF_MILLIS
        assertEquals(cutoff, ElectionTrackingExpiry.deadline(cutoff + 60_000, start))
        assertEquals(1L, ElectionTrackingExpiry.remaining(cutoff + 60_000, cutoff - 1))
        assertEquals(0L, ElectionTrackingExpiry.remaining(0, start))
    }
}

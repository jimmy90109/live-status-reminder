package com.github.jimmy90109.livestatus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectionResultsTest {
    private fun result(vararg candidates: ElectionCandidate, reported: Int = 6, total: Int = 10) =
        ElectionResult(ElectionCounty.TAIPEI, candidates.toList(), reported, total, 1L)

    @Test fun selectsTopTwoAndReplacesThemWhenThirdCandidateOvertakes() {
        val initial = result(ElectionCandidate(1, "甲", 100), ElectionCandidate(2, "乙", 90), ElectionCandidate(3, "丙", 80))
        assertEquals(listOf(1, 2), initial.leaders.map { it.number })
        val next = initial.copy(candidates = initial.candidates.map { if (it.number == 3) it.copy(votes = 110) else it })
        assertEquals(listOf(3, 1), next.leaders.map { it.number })
        assertEquals(10, next.gap)
    }

    @Test fun tiesUseBallotNumberRatherThanSourceOrder() {
        val tied = result(ElectionCandidate(3, "丙", 50), ElectionCandidate(2, "乙", 50), ElectionCandidate(1, "甲", 50))
        assertEquals(listOf(1, 2), tied.leaders.map { it.number })
        assertEquals(0, tied.gap)
    }

    @Test fun missingAndUnreportedDataDoNotInventZeroVoteLeaders() {
        assertTrue(result(reported = 0).leaders.isEmpty())
        assertTrue(result(ElectionCandidate(1, "甲", 0), reported = 0).leaders.isEmpty())
        assertNull(result().gap)
        assertNull(result(ElectionCandidate(1, "甲", 100)).gap)
        assertEquals(0, result(ElectionCandidate(1, "甲", 0)).leaders.single().votes)
    }

    @Test fun stationProgressDoesNotImplyCompletionOrVictory() {
        val counted = result(ElectionCandidate(1, "甲", 10000000), reported = 10)
        assertEquals(100, counted.stationProgressPercent)
        assertFalse(counted.complete)
        assertTrue(counted.copy(complete = true).complete)
        assertEquals(66, result(reported = 2, total = 3).stationProgressPercent)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeVotes() { ElectionCandidate(1, "甲", -1) }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateBallotNumbers() { result(ElectionCandidate(1, "甲", 1), ElectionCandidate(1, "乙", 2)) }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidStationCounts() { result(reported = 11) }

    @Test(expected = IllegalArgumentException::class)
    fun cannotFinishBeforeAllStationsReport() { result(ElectionCandidate(1, "甲", 10)).copy(complete = true) }
}

package com.github.jimmy90109.livestatus

import org.junit.Assert.assertEquals
import org.junit.Test

class ElectionChipTextTest {
    private fun result(vararg candidates: ElectionCandidate, reported: Int = 1) =
        ElectionResult(ElectionCounty.TAIPEI, candidates.toList(), reported, 10, 1L)

    private fun chip(result: ElectionResult?) = ElectionNotifications.chipText(result, "待開票", "同票")

    @Test fun leaderChangesWhenAnotherCandidateOvertakes() {
        assertEquals("王小明", chip(result(ElectionCandidate(1, "王小明", 1_152_555), ElectionCandidate(2, "李小華", 998_210))))
        assertEquals("李小華", chip(result(ElectionCandidate(1, "王小明", 1_152_555), ElectionCandidate(2, "李小華", 1_160_000))))
    }

    @Test fun tiesDoNotLabelTheLowerBallotNumberAsLeader() {
        assertEquals("同票", chip(result(ElectionCandidate(2, "李小華", 100), ElectionCandidate(1, "王小明", 100))))
    }

    @Test fun waitingAndUnreportedVotesDoNotInventALeader() {
        assertEquals("待開票", chip(null))
        assertEquals("待開票", chip(result()))
        assertEquals("待開票", chip(result(ElectionCandidate(1, "王小明", 0))))
        assertEquals("待開票", chip(result(ElectionCandidate(1, "王小明", 100), reported = 0)))
    }

    @Test fun trimsNamesAndUsesExistingChipWidthLimit() {
        assertEquals("王小明", chip(result(ElectionCandidate(1, "  王小明  ", 100))))
        assertEquals("候選人甲", chip(result(ElectionCandidate(1, "候選人甲乙丙丁", 100))))
    }
}

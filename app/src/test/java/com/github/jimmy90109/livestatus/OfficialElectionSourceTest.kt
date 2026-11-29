package com.github.jimmy90109.livestatus

import java.io.IOException
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class OfficialElectionSourceTest {
    private val county = ElectionCounty.TAIPEI
    private fun fixture(name: String) = javaClass.getResource("/election/cec-2026-$name.html")!!.readText()
    private val rosterHtml = fixture("taipei-count-roster")
    private val votesHtml = fixture("taipei-count-votes")
    private val roster = OfficialElectionParser.roster(county, rosterHtml)
    private fun index(stage: String) = "<script>window['VoteApp'].api.run('zh-TW', '$stage', 'tree.json');</script>"
    private fun reject(block: () -> Unit) {
        try { block(); fail("Malformed data must be rejected") } catch (_: RuntimeException) { }
    }
    private fun parse(html: String) = OfficialElectionParser.result(county, roster, html)

    @Test fun readsRealCountStageAndRoster() {
        assertEquals("count", OfficialElectionParser.stage(fixture("count-index")))
        assertEquals(6, roster.size)
        assertEquals("蔣萬安", roster.single { it.number == 5 }.name)
        reject { OfficialElectionParser.roster(ElectionCounty.NEW_TAIPEI, rosterHtml) }
        reject { OfficialElectionParser.roster(county, rosterHtml.replace("直轄市長選舉", "直轄市議員選舉")) }
    }

    @Test fun parsesCapturedCityAndCountySnapshotsWithoutInventingLeaders() {
        for ((area, label, total) in listOf(Triple(county, "taipei", 1790),
            Triple(ElectionCounty.NEW_TAIPEI, "new-taipei", 0), Triple(ElectionCounty.YILAN, "yilan", 0))) {
            val nominees = OfficialElectionParser.roster(area, fixture("$label-count-roster"))
            val result = OfficialElectionParser.result(area, nominees, fixture("$label-count-votes"))
            assertEquals(area, result.county)
            assertEquals(0, result.reportedStations)
            assertTrue(result.totalStations > 0)
            if (total > 0) assertEquals(total, result.totalStations)
            assertTrue(result.candidates.all { it.votes == 0 })
            assertTrue(result.leaders.isEmpty())
            assertFalse(result.complete)
            val updated = java.time.Instant.ofEpochMilli(result.updatedAtMillis).atZone(ZoneId.of("Asia/Taipei"))
            assertEquals(2026, updated.year)
            assertEquals(11, updated.monthValue)
            assertEquals(28, updated.dayOfMonth)
            assertEquals(16, updated.hour)
        }
    }

    @Test fun countSourceUsesOnlyIndexRosterAndOneAtomicVoteSnapshot() = runBlocking {
        val urls = mutableListOf<String>()
        val source = OfficialElectionSource {
            urls += it
            ElectionHttpResponse(200, when {
                it.endsWith("indexP.html") -> fixture("count-index")
                "/CC/" in it -> rosterHtml
                "/TC/" in it -> votesHtml
                else -> error("Must not fetch SC or other counties")
            })
        }
        val result = source.fetch(county)
        assertEquals(1790, result.totalStations)
        assertEquals(3, urls.size)
        assertTrue(urls.drop(1).all { "63000000000000000" in it })
    }

    @Test fun waitingUsesRosterWithoutRequestingUnavailableVotes() = runBlocking {
        val urls = mutableListOf<String>()
        val source = OfficialElectionSource {
            urls += it
            ElectionHttpResponse(200, if (it.endsWith("indexP.html")) index("prior") else rosterHtml)
        }
        repeat(2) { try { source.fetch(county); fail() } catch (_: ElectionNotPublishedException) { } }
        assertEquals(3, urls.size)
        assertFalse(urls.any { "/TC/" in it || "/SC/" in it })
    }

    @Test fun unknownStageAndHttp404AreErrorsRatherThanWaiting() = runBlocking {
        reject { OfficialElectionParser.stage("<html>網站維護</html>") }
        reject { OfficialElectionParser.stage(index("unknown")) }
        for (stage in listOf("prior", "count")) {
            val source = OfficialElectionSource {
                if (it.endsWith("indexP.html")) ElectionHttpResponse(200, index(stage))
                else if ("/CC/" in it && stage == "count") ElectionHttpResponse(200, rosterHtml)
                else ElectionHttpResponse(404, "")
            }
            try { source.fetch(county); fail() } catch (e: IOException) { assertFalse(e is ElectionNotPublishedException) }
        }
    }

    @Test fun mapsAllCountiesIncludingLeadingZeroCodes() {
        assertEquals(22, ElectionCounty.entries.map(OfficialElectionSource::code).distinct().size)
        assertEquals("CC/09007000000000000.html", OfficialElectionSource.path(ElectionCounty.LIENCHIANG, "CC"))
        assertEquals("TC/63000000000000000.html", OfficialElectionSource.path(county, "TC"))
    }

    @Test fun rejectsMissingOrUnlabeledStationCountsAndInvalidTimestamps() {
        for (bad in listOf(
            votesHtml.replace("已送投票所數/總投票所數", "投票數/選舉人數"),
            votesHtml.replace("0/1790", "1791/1790"), votesHtml.replace("0/1790", "0/0"),
            votesHtml.replace("資料更新時間", "讀取時間"),
            votesHtml.replace(Regex("11/28 [0-9]{2}:[0-9]{2}"), "11/28 16:99"), votesHtml.replace(Regex("11/28 [0-9]{2}:[0-9]{2}"), "11/27 16:25"),
            votesHtml.replace("臺北市", "新北市"), votesHtml.replace("得票數\n", "得票率\n"),
        )) reject { parse(bad) }
    }

    @Test fun rejectsMismatchedNomineesAndOverflowVotes() {
        reject { parse(votesHtml.replace("蔣萬安", "其他人")) }
        reject { OfficialElectionParser.result(county, roster.dropLast(1), votesHtml) }
        // Mutated copies of a captured page are synthetic negative cases, not live votes.
        val oneVote = votesHtml.replaceFirst(Regex("(<td class=\"numeric\">\\s*)0"), "$1" + "2147483648")
        reject { parse(oneVote) }
    }

    @Test fun midnightPolicyDoesNotInferCompletionFromTextOrFullReporting() {
        val amended = votesHtml.replace("0/1790", "1790/1790").replace("(每分鐘更新)", "開票完成")
        assertFalse(parse(amended).complete)
    }
}

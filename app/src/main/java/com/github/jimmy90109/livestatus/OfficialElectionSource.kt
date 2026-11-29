package com.github.jimmy90109.livestatus

import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

internal class ElectionNotPublishedException : IOException("Official counting has not started")
internal data class ElectionHttpResponse(val status: Int, val body: String)
internal data class ElectionNominee(val number: Int, val name: String)

/** Only public files referenced by the 2026 CEC website; no third-party vote feeds. */
internal class OfficialElectionSource(
    private val get: suspend (String) -> ElectionHttpResponse = { ElectionHttp.get(it) },
) : ElectionResultSource {
    private val rosters = mutableMapOf<ElectionCounty, List<ElectionNominee>>()

    override suspend fun fetch(county: ElectionCounty): ElectionResult {
        val index = request("indexP.html")
        val stage = OfficialElectionParser.stage(index)
        val roster = rosters[county] ?: OfficialElectionParser.roster(county, request(path(county, "CC")))
            .also { rosters[county] = it }
        if (stage == "prior") throw ElectionNotPublishedException()
        // The verified TC page contains votes, station progress and its timestamp
        // in one snapshot; SC contains electorate/ballot totals, not station counts.
        return OfficialElectionParser.result(county, roster, request(path(county, "TC")))
    }

    private suspend fun request(path: String): String {
        val response = get(BASE + path)
        if (response.status != 200) throw IOException("Official election HTTP ${response.status}")
        return response.body
    }

    companion object {
        const val BASE = "https://vote.cec.gov.tw/2026-local/zh-TW/"
        fun path(county: ElectionCounty, kind: String): String {
            require(kind in setOf("CC", "TC", "SC"))
            return "$kind/${code(county)}000000000000.html"
        }
        fun code(county: ElectionCounty): String = when (county) {
            ElectionCounty.TAIPEI -> "63000"
            ElectionCounty.NEW_TAIPEI -> "65000"
            ElectionCounty.TAOYUAN -> "68000"
            ElectionCounty.TAICHUNG -> "66000"
            ElectionCounty.TAINAN -> "67000"
            ElectionCounty.KAOHSIUNG -> "64000"
            ElectionCounty.KEELUNG -> "10017"
            ElectionCounty.HSINCHU_CITY -> "10018"
            ElectionCounty.CHIAYI_CITY -> "10020"
            ElectionCounty.HSINCHU_COUNTY -> "10004"
            ElectionCounty.MIAOLI -> "10005"
            ElectionCounty.CHANGHUA -> "10007"
            ElectionCounty.NANTOU -> "10008"
            ElectionCounty.YUNLIN -> "10009"
            ElectionCounty.CHIAYI_COUNTY -> "10010"
            ElectionCounty.PINGTUNG -> "10013"
            ElectionCounty.YILAN -> "10002"
            ElectionCounty.HUALIEN -> "10015"
            ElectionCounty.TAITUNG -> "10014"
            ElectionCounty.PENGHU -> "10016"
            ElectionCounty.KINMEN -> "09020"
            ElectionCounty.LIENCHIANG -> "09007"
        }
    }
}

/** Parsed against public CEC count-page snapshots captured on 2026-11-28. */
internal object OfficialElectionParser {
    private val countyNames = listOf(
        "臺北市", "新北市", "桃園市", "臺中市", "臺南市", "高雄市", "基隆市", "新竹市", "嘉義市",
        "新竹縣", "苗栗縣", "彰化縣", "南投縣", "雲林縣", "嘉義縣", "屏東縣", "宜蘭縣", "花蓮縣",
        "臺東縣", "澎湖縣", "金門縣", "連江縣",
    )
    fun stage(html: String): String {
        require(html.length <= 1_048_576)
        val scripts = Jsoup.parse(html).select("script").joinToString("\n") { it.data() }
        return requireNotNull(Regex("api\\.run\\(\\s*['\"]zh-TW['\"]\\s*,\\s*['\"](prior|count|final)['\"]")
            .find(scripts)?.groupValues?.get(1)) { "Unknown official election stage" }
    }

    fun roster(county: ElectionCounty, html: String): List<ElectionNominee> {
        val doc = document(county, html, "候選人簡歷")
        val rows = table(doc, listOf("號次", "姓名"))
        return rows.map { ElectionNominee(integer(it.getValue("號次")), it.getValue("姓名").trim()) }.also {
            require(it.isNotEmpty() && it.all { candidate -> candidate.number > 0 && candidate.name.isNotBlank() })
            require(it.map { candidate -> candidate.number }.distinct().size == it.size)
        }
    }

    fun result(county: ElectionCounty, roster: List<ElectionNominee>, votesHtml: String): ElectionResult {
        val votes = document(county, votesHtml, "候選人得票數")
        val rows = table(votes, listOf("號次", "姓名", "得票數"))
        val candidates = rows.map {
            ElectionCandidate(integer(it.getValue("號次")), it.getValue("姓名").trim(), integer(it.getValue("得票數")))
        }
        require(candidates.map { ElectionNominee(it.number, it.name) }.toSet() == roster.toSet())
        require(candidates.size == roster.size)
        // Labels are mandatory: never use percentages, electorate or ballot totals as station counts.
        val progress = Regex("已送投票所數\\s*/\\s*總投票所數\\s*[:：]\\s*([0-9,]+)\\s*/\\s*([0-9,]+)")
            .findAll(votes.select(".vote-table-header-subtitle").text()).toList().single().groupValues
        val reported = integer(progress[1])
        val total = integer(progress[2])
        require(reported != 0 || candidates.all { it.votes == 0 })
        val voteTime = timestamp(votes)
        // The official completion schema is unverified. Reporting 100% or a
        // guessed text marker must never terminate the user's tracking window.
        return ElectionResult(county, candidates, reported, total, voteTime)
    }

    private fun document(county: ElectionCounty, html: String, type: String): Document {
        require(html.isNotBlank() && html.length <= 1_048_576)
        return Jsoup.parse(html).also {
            val title = it.selectFirst(".vote-table-header-title")?.text().orEmpty()
            require(title.startsWith(countyNames[county.ordinal] + " ") && title.contains(type))
            require(listOf("直轄市長選舉", "縣長選舉", "市長選舉").any(title::contains))
        }
    }

    private fun table(doc: Document, fields: List<String>): List<Map<String, String>> {
        val tables = doc.select("#vote-table-content table").mapNotNull { table ->
            val headers = table.select("thead th").map { it.text().trim() }
            if (!fields.all(headers::contains) || headers.distinct().size != headers.size) return@mapNotNull null
            table.select("tbody tr").map { row ->
                val cells = row.children().filter { it.tagName() == "td" }.map { it.text().trim() }
                require(cells.size == headers.size && row.select("[colspan], [rowspan]").isEmpty())
                headers.zip(cells).toMap()
            }
        }
        return tables.single()
    }

    private fun integer(text: String): Int {
        require(Regex("(?:0|[1-9][0-9]*|[1-9][0-9]{0,2}(?:,[0-9]{3})+)").matches(text))
        return text.replace(",", "").toInt()
    }

    private fun timestamp(doc: Document): Long {
        val text = doc.select(".vote-table-header-subtitle, #vote-table-footer").text()
        val value = Regex("資料更新時間[：:]\\s*([0-9]{2}/[0-9]{2} [0-9]{2}:[0-9]{2})(?![0-9:])")
            .findAll(text).toList().single().groupValues[1]
        // Year comes from this adapter's fixed 2026 election namespace, not the
        // device clock. The official display has minute precision and no year.
        val local = LocalDateTime.parse("2026/$value", DateTimeFormatter.ofPattern("uuuu/MM/dd HH:mm").withResolverStyle(ResolverStyle.STRICT))
        require(local.toLocalDate() == java.time.LocalDate.of(2026, 11, 28))
        return local.atZone(ZoneId.of("Asia/Taipei")).toInstant().toEpochMilli()
    }
}

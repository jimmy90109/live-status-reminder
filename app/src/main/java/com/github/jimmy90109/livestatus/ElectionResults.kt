package com.github.jimmy90109.livestatus

/** Local identifiers, not official source codes. The source adapter must map these explicitly. */
internal enum class ElectionCounty {
    TAIPEI, NEW_TAIPEI, TAOYUAN, TAICHUNG, TAINAN, KAOHSIUNG,
    KEELUNG, HSINCHU_CITY, CHIAYI_CITY, HSINCHU_COUNTY, MIAOLI, CHANGHUA,
    NANTOU, YUNLIN, CHIAYI_COUNTY, PINGTUNG, YILAN, HUALIEN, TAITUNG,
    PENGHU, KINMEN, LIENCHIANG,
}

internal data class ElectionCandidate(val number: Int, val name: String, val votes: Int) {
    init {
        require(number > 0)
        require(name.isNotBlank())
        require(votes >= 0)
    }
}

/** Normalized results; completion must come from the official source, never the lead. */
internal data class ElectionResult(
    val county: ElectionCounty,
    val candidates: List<ElectionCandidate>,
    val reportedStations: Int,
    val totalStations: Int,
    val updatedAtMillis: Long,
    val complete: Boolean = false,
) {
    init {
        require(totalStations > 0)
        require(reportedStations in 0..totalStations)
        require(updatedAtMillis > 0)
        require(candidates.map { it.number }.distinct().size == candidates.size)
        require(!complete || (reportedStations == totalStations && candidates.isNotEmpty()))
    }

    val leaders: List<ElectionCandidate>
        get() = if (reportedStations == 0) emptyList() else candidates
            .sortedWith(compareByDescending<ElectionCandidate> { it.votes }.thenBy { it.number })
            .take(2)

    val gap: Int?
        get() = leaders.takeIf { it.size == 2 }?.let { it[0].votes - it[1].votes }

    // This is the share of completed polling stations, not the share of ballots counted.
    val stationProgressPercent: Int
        get() = (reportedStations.toLong() * 100 / totalStations).toInt()
}

/** Official adapters require a verified public endpoint/schema; tests and Debug may use local fixtures. */
internal fun interface ElectionResultSource {
    suspend fun fetch(county: ElectionCounty): ElectionResult
}

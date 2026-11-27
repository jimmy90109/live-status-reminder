package com.github.jimmy90109.livestatus

import android.content.Context
import java.io.IOException

internal object ElectionSimulationSourceFactory {
    fun create(context: Context): ElectionResultSource {
        var step = 0
        return ElectionResultSource { county ->
            val current = step++
            if (current == 2) throw IOException("Simulated offline interval")
            val complete = current >= 5
            ElectionResult(
                county,
                listOf(
                    ElectionCandidate(1, context.getString(R.string.election_simulated_candidate_a), 1_152_555 + current * 100),
                    ElectionCandidate(2, context.getString(R.string.election_simulated_candidate_b), 998_210 + current * 200),
                    ElectionCandidate(3, context.getString(R.string.election_simulated_candidate_c), if (current >= 3) 1_160_000 + current * 500 else 900_000),
                ),
                if (complete) 1000 else 100 + current * 150,
                1000, System.currentTimeMillis(), complete,
            )
        }
    }
}

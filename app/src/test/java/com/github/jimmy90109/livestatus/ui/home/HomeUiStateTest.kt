package com.github.jimmy90109.livestatus.ui.home

import com.github.jimmy90109.livestatus.ElectionTrackingExpiry
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeUiStateTest {
    @Test fun defaultCategoryStaysLimitedBeforeElectionCutoff() {
        assertEquals(
            CATEGORY_LIMITED,
            defaultHomeCategoryPage(ElectionTrackingExpiry.CUTOFF_MILLIS - 1),
        )
    }

    @Test fun defaultCategorySwitchesToTransitCodeAtAndAfterElectionCutoff() {
        assertEquals(
            CATEGORY_TRANSIT_CODE,
            defaultHomeCategoryPage(ElectionTrackingExpiry.CUTOFF_MILLIS),
        )
        assertEquals(
            CATEGORY_TRANSIT_CODE,
            defaultHomeCategoryPage(ElectionTrackingExpiry.CUTOFF_MILLIS + 60_000),
        )
    }
}

package com.msads.sdk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class MSAdsSizeTest {
    @Test fun iabSizes() {
        assertEquals(320 to 50, MSAdsSize.BANNER.width to MSAdsSize.BANNER.height)
        assertEquals(300 to 250, MSAdsSize.MEDIUM_RECTANGLE.width to MSAdsSize.MEDIUM_RECTANGLE.height)
        assertEquals(728 to 90, MSAdsSize.LEADERBOARD.width to MSAdsSize.LEADERBOARD.height)
        assertSame(MSAdsSize.BANNER, MSAdsSize.BANNER_320_50)
    }
}

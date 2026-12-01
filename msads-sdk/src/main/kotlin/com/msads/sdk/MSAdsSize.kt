package com.msads.sdk

class MSAdsSize(val width: Int, val height: Int) {
    companion object {
        @JvmField val BANNER = MSAdsSize(320, 50)
        @JvmField val BANNER_320_50 = BANNER
        @JvmField val LARGE_BANNER = MSAdsSize(320, 100)
        @JvmField val BANNER_320_100 = LARGE_BANNER
        @JvmField val MEDIUM_RECTANGLE = MSAdsSize(300, 250)
        @JvmField val BANNER_300_250 = MEDIUM_RECTANGLE
        @JvmField val LEADERBOARD = MSAdsSize(728, 90)
        @JvmField val BANNER_728_90 = LEADERBOARD
    }
}

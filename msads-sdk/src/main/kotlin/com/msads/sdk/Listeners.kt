package com.msads.sdk

/** Override only what you need (Java: new MSAdsListener() { ... }). Called on the main thread. */
open class MSAdsListener {
    open fun onAdLoaded() {}
    open fun onAdFailedToLoad(error: String) {}
    open fun onAdShown() {}
    open fun onAdClicked() {}
    open fun onAdClosed() {}
}

/** Reward result from our server after a finished rewarded ad (S2S callback queued or not configured). */
data class MSAdsRewardResult(val granted: Boolean, val transactionId: String?, val reason: String?)

open class MSAdsRewardedListener : MSAdsListener() {
    /** The user watched the ad to the end. Give an in-app reward only (coins, lives, hints). Never cash. */
    open fun onUserEarnedReward(amount: Int, type: String) {}
    /** Server answer for the reward (use your S2S callback as the source of truth for valuable rewards). */
    open fun onRewardVerified(result: MSAdsRewardResult) {}
}

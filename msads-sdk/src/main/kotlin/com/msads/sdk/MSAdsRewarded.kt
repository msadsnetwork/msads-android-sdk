package com.msads.sdk

import android.app.Activity
import android.content.Intent
import org.json.JSONObject

/**
 * Rewarded ad. The user chooses to watch; after the countdown onUserEarnedReward() fires and the SDK reports the
 * reward to MS Ads, which calls your server (S2S callback) if you set one in the panel.
 * Policy: rewards must be in-app only (coins, lives, hints, features). Cash or withdrawable rewards are not allowed.
 */
class MSAdsRewarded(private val activity: Activity) {
    var adUnitId: String = ""
    var listener: MSAdsRewardedListener? = null
    /** Your own user id; it is passed to your S2S callback as user_id. */
    var userId: String? = null
    /** Free text (max 512) passed to your S2S callback as custom_data. */
    var customData: String? = null
    private var ad: MSAdsAd? = null

    fun loadAd() {
        MSAdsAd.request("rewarded", adUnitId, 320, 480) { a, err ->
            if (a == null || a.html == null) { listener?.onAdFailedToLoad(err ?: "no_fill"); return@request }
            ad = a; listener?.onAdLoaded()
        }
    }

    fun isLoaded(): Boolean = ad?.let { !it.expired() } ?: false

    fun show() {
        val a = ad?.takeIf { !it.expired() } ?: run { listener?.onAdFailedToLoad("not_loaded"); return }
        ad = null
        val id = Fullscreen.put(Fullscreen.Session(a, rewarded = true,
            onShown = { listener?.onAdShown() },
            onClick = { listener?.onAdClicked() },
            onCompleted = {
                MsAds.track("rewarded_complete", mapOf("format" to "rewarded"))
                listener?.onUserEarnedReward(a.rewardAmount, a.rewardType)
                reportReward(a)
            },
            onClosed = { listener?.onAdClosed() }))
        activity.startActivity(Intent(activity, MSAdsFullscreenActivity::class.java).putExtra(MSAdsFullscreenActivity.EXTRA_ID, id))
    }

    private fun reportReward(a: MSAdsAd) {
        val token = a.rewardToken ?: return
        val ctx = MsAds.appContext ?: return
        val body: JSONObject = Payloads.base(ctx).put("reward_token", token)
        userId?.let { body.put("user_id", it.take(128)) }
        customData?.let { body.put("custom_data", it.take(512)) }
        Net.post("/sdk/v1/reward", body, signed = true) { code, json, err ->
            listener?.onRewardVerified(MSAdsRewardResult(code == 200 && json?.optBoolean("granted") == true,
                json?.optString("transaction_id")?.ifEmpty { null }, err ?: json?.optString("reason")?.ifEmpty { null }))
        }
    }
}

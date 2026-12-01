package com.msads.sdk

import android.app.Activity
import android.content.Intent

/** Full-screen interstitial. Show it at natural breaks (between levels), never on app launch or exit. */
class MSAdsInterstitial(private val activity: Activity) {
    var adUnitId: String = ""
    var listener: MSAdsListener? = null
    private var ad: MSAdsAd? = null

    fun loadAd() {
        MSAdsAd.request("interstitial", adUnitId, 320, 480) { a, err ->
            if (a == null || a.html == null) { listener?.onAdFailedToLoad(err ?: "no_fill"); return@request }
            ad = a; listener?.onAdLoaded()
        }
    }

    fun isLoaded(): Boolean = ad?.let { !it.expired() } ?: false

    fun show() {
        val a = ad?.takeIf { !it.expired() } ?: run { listener?.onAdFailedToLoad("not_loaded"); return }
        ad = null
        val id = Fullscreen.put(Fullscreen.Session(a, rewarded = false,
            onShown = { listener?.onAdShown() }, onClick = { listener?.onAdClicked() }, onCompleted = {}, onClosed = { listener?.onAdClosed() }))
        activity.startActivity(Intent(activity, MSAdsFullscreenActivity::class.java).putExtra(MSAdsFullscreenActivity.EXTRA_ID, id))
    }
}

package com.msads.sample

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.msads.sdk.MSAdsBanner
import com.msads.sdk.MSAdsInterstitial
import com.msads.sdk.MSAdsListener
import com.msads.sdk.MSAdsRewardResult
import com.msads.sdk.MSAdsRewarded
import com.msads.sdk.MSAdsRewardedListener
import com.msads.sdk.MSAdsSize
import com.msads.sdk.MsAds
import com.msads.sdk.MsAdsConfig

class MainActivity : Activity() {
    // From the publisher panel: Apps → SDK setup & verification (app key) and Ad units (unit codes).
    private val appKey = "msapp_REPLACE_WITH_YOUR_APP_KEY0000"
    private val bannerUnit = "YOUR_BANNER_UNIT_CODE"
    private val interstitialUnit = "YOUR_INTERSTITIAL_UNIT_CODE"
    private val rewardedUnit = "YOUR_REWARDED_UNIT_CODE"

    private lateinit var interstitial: MSAdsInterstitial
    private lateinit var rewarded: MSAdsRewarded
    private var coins = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val status = findViewById<TextView>(R.id.status)

        // testMode = true returns labelled server test ads (never billed) until the app is approved.
        MsAds.initialize(this, appKey, MsAdsConfig(testMode = true, debugLogging = true)) { st, err ->
            status.text = if (err == null) "SDK ${MsAds.VERSION} ready · status $st" else "Init failed: $err"
            loadAll()
        }

        interstitial = MSAdsInterstitial(this).apply {
            adUnitId = interstitialUnit
            listener = object : MSAdsListener() {
                override fun onAdClosed() { loadAd() }
                override fun onAdFailedToLoad(error: String) { toast("Interstitial: $error") }
            }
        }
        rewarded = MSAdsRewarded(this).apply {
            adUnitId = rewardedUnit
            userId = "player-123" // your own user id, sent to your S2S callback
            listener = object : MSAdsRewardedListener() {
                override fun onUserEarnedReward(amount: Int, type: String) {
                    coins += 10 // in-app, non-cash reward only
                    toast("+10 coins (total $coins)")
                }
                override fun onRewardVerified(result: MSAdsRewardResult) { toast("Server reward: ${result.granted}") }
                override fun onAdClosed() { loadAd() }
                override fun onAdFailedToLoad(error: String) { toast("Rewarded: $error") }
            }
        }

        findViewById<Button>(R.id.btnInterstitial).setOnClickListener {
            if (interstitial.isLoaded()) interstitial.show() else toast("Interstitial not ready")
        }
        findViewById<Button>(R.id.btnRewarded).setOnClickListener {
            if (rewarded.isLoaded()) rewarded.show() else toast("Rewarded ad not ready")
        }
        findViewById<Button>(R.id.btnDebug).setOnClickListener { MsAds.showDebugPanel(this) }
    }

    private fun loadAll() {
        findViewById<MSAdsBanner>(R.id.banner).apply {
            adUnitId = bannerUnit
            adSize = MSAdsSize.BANNER
            listener = object : MSAdsListener() {
                override fun onAdFailedToLoad(error: String) { toast("Banner: $error") }
            }
            loadAd()
        }
        interstitial.loadAd()
        rewarded.loadAd()
    }

    override fun onDestroy() {
        findViewById<MSAdsBanner>(R.id.banner).destroy()
        super.onDestroy()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}

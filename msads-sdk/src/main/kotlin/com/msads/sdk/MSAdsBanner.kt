package com.msads.sdk

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewTreeObserver
import android.widget.FrameLayout

/**
 * Banner view. Java: new MSAdsBanner(this); setAdUnitId("CODE"); setAdSize(MSAdsSize.BANNER); loadAd();
 * The impression is counted once, when at least 50% of the banner is on screen.
 */
class MSAdsBanner @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    var adUnitId: String = ""
    var adSize: MSAdsSize = MSAdsSize.BANNER
    var listener: MSAdsListener? = null
    private var web: AdWebView? = null
    private var ad: MSAdsAd? = null
    private var pageReady = false
    private val visCheck = ViewTreeObserver.OnPreDrawListener { checkVisible(); true }

    fun loadAd() {
        MSAdsAd.request("banner", adUnitId, adSize.width, adSize.height) { a, err ->
            if (a == null || a.html == null) { listener?.onAdFailedToLoad(err ?: "no_fill"); return@request }
            show(a)
        }
    }

    private fun show(a: MSAdsAd) {
        destroyWeb()
        ad = a; pageReady = false
        val d = resources.displayMetrics.density
        val w = AdWebView(context, onClick = { a.fireClick(); listener?.onAdClicked() }, onLoaded = { pageReady = true; checkVisible() })
        addView(w, LayoutParams((adSize.width * d).toInt(), (adSize.height * d).toInt(), Gravity.CENTER))
        web = w
        w.loadAd(a.html!!)
        viewTreeObserver.addOnPreDrawListener(visCheck)
        listener?.onAdLoaded()
    }

    private fun checkVisible() {
        val a = ad ?: return
        if (!pageReady || !isShown || width == 0 || height == 0) return
        val r = Rect()
        if (getGlobalVisibleRect(r) && r.width().toLong() * r.height() * 2 >= width.toLong() * height) {
            a.fireImpression()
            listener?.onAdShown()
            viewTreeObserver.removeOnPreDrawListener(visCheck)
        }
    }

    private fun destroyWeb() {
        viewTreeObserver.removeOnPreDrawListener(visCheck)
        web?.let { removeView(it); it.destroy() }
        web = null
    }

    fun destroy() { destroyWeb(); ad = null }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(visCheck)
        super.onDetachedFromWindow()
    }
}

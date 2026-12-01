package com.msads.sdk

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView

/** Full-screen host for interstitial and rewarded ads. */
class MSAdsFullscreenActivity : Activity() {
    private var session: Fullscreen.Session? = null
    private val handler = Handler(Looper.getMainLooper())
    private var secondsLeft = 0
    private var canClose = false
    private lateinit var closeBtn: TextView
    private var web: AdWebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = Fullscreen.take(intent.getStringExtra(EXTRA_ID))
        if (s == null) { finish(); return }
        session = s
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val w = AdWebView(this, onClick = { s.ad.fireClick(); s.onClick() }, onLoaded = { s.ad.fireImpression(); s.onShown() })
        root.addView(w, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        web = w
        closeBtn = TextView(this).apply {
            setTextColor(Color.WHITE); setBackgroundColor(0x99000000.toInt()); textSize = 15f
            setPadding(28, 14, 28, 14)
            setOnClickListener { if (canClose) finish() }
        }
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END)
        lp.setMargins(0, 36, 36, 0)
        root.addView(closeBtn, lp)
        setContentView(root)
        w.loadAd(s.ad.html ?: "")
        secondsLeft = if (s.rewarded) s.ad.rewardDurationSec.coerceIn(5, 60) else 3
        tick()
    }

    private fun tick() {
        val s = session ?: return
        if (secondsLeft <= 0) {
            canClose = true
            closeBtn.text = "✕  Close"
            if (s.rewarded && !s.completed) { s.completed = true; s.ad.fireComplete(); s.onCompleted() }
            return
        }
        closeBtn.text = if (s.rewarded) "Reward in $secondsLeft s" else "$secondsLeft"
        secondsLeft--
        handler.postDelayed({ tick() }, 1000)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (canClose) super.onBackPressed()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        web?.destroy()
        session?.onClosed?.invoke()
        super.onDestroy()
    }

    companion object { internal const val EXTRA_ID = "msads_fs_id" }
}

internal object Fullscreen {
    class Session(
        val ad: MSAdsAd, val rewarded: Boolean,
        val onShown: () -> Unit, val onClick: () -> Unit, val onCompleted: () -> Unit, val onClosed: () -> Unit,
    ) { var completed = false }

    private val sessions = java.util.concurrent.ConcurrentHashMap<String, Session>()
    fun put(s: Session): String = java.util.UUID.randomUUID().toString().also { sessions[it] = s }
    fun take(id: String?): Session? = id?.let { sessions.remove(it) }
}

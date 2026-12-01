package com.msads.sdk

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Settings for [MsAds.initialize]. */
data class MsAdsConfig @JvmOverloads constructor(
    /** true = server test creatives ("TEST AD"), never billed. Use it until your app is approved. */
    val testMode: Boolean = false,
    /** true for apps made for children: no Advertising ID is sent and personalised ads are off. */
    val childDirected: Boolean = false,
    /** Show verbose logs under the "MSAds" tag. */
    val debugLogging: Boolean = false,
    val baseUrl: String = "https://msadsnetwork.com",
)

fun interface MsAdsInitListener {
    /** status: "approved", "verified", "partial", "unverified" ... ; error is non-null when init failed. */
    fun onInitComplete(status: String?, error: String?)
}

fun interface MsAdsResultListener {
    fun onResult(ok: Boolean, message: String?)
}

/**
 * MS Ads Network Android SDK entry point.
 *
 *   MsAds.initialize(context, "msapp_xxxxxxxxxxxxxxxxxxxxxxxx", MsAdsConfig(testMode = true))
 *
 * Get the app key in the publisher panel: Apps → SDK setup & verification.
 */
object MsAds {
    const val VERSION: String = BuildConfig.SDK_VERSION
    internal const val TAG = "MSAds"

    @Volatile internal var appKey: String? = null
    @Volatile internal var config: MsAdsConfig = MsAdsConfig()
    @Volatile internal var appContext: Context? = null
    @Volatile internal var sessionToken: String? = null
    @Volatile internal var sessionKey: String? = null
    @Volatile internal var sessionId: String = UUID.randomUUID().toString()
    @Volatile var status: String? = null
        private set
    @Volatile var challengeCode: String? = null
        private set
    @Volatile var adsEnabled: Boolean = false
        private set

    @JvmStatic
    @JvmOverloads
    fun initialize(context: Context, appKey: String, config: MsAdsConfig = MsAdsConfig(), listener: MsAdsInitListener? = null) {
        this.appContext = context.applicationContext
        this.appKey = appKey.trim()
        this.config = config
        Device.warmUp(context.applicationContext)
        val body = Payloads.base(context.applicationContext).apply {
            getJSONObject("app").put("cert_sha256", JSONArray(Device.signingCertsSha256(context.applicationContext)))
        }
        Net.post("/sdk/v1/init", body, signed = false) { code, json, err ->
            if (code == 200 && json != null) {
                sessionToken = json.optString("session_token").ifEmpty { null }
                sessionKey = json.optString("session_key").ifEmpty { null }
                status = json.optString("status").ifEmpty { null }
                adsEnabled = json.optBoolean("ads_enabled", false)
                challengeCode = json.optString("challenge_code").takeIf { it.isNotEmpty() && it != "null" }
                log("init ok status=$status ads_enabled=$adsEnabled")
                track("app_launch")
                listener?.onInitComplete(status, null)
            } else {
                log("init failed code=$code err=${err ?: json}")
                listener?.onInitComplete(null, err ?: json?.optString("error") ?: "http_$code")
            }
        }
    }

    /** Ownership check: paste the one-time token from the panel (Create token) once, e.g. from a debug menu. */
    @JvmStatic
    @JvmOverloads
    fun submitVerificationToken(token: String, listener: MsAdsResultListener? = null) {
        val ctx = appContext
        if (ctx == null) { listener?.onResult(false, "not_initialized"); return }
        val body = Payloads.base(ctx).put("token", token.trim())
        body.getJSONObject("app").put("cert_sha256", JSONArray(Device.signingCertsSha256(ctx)))
        Net.post("/sdk/v1/verify", body, signed = true) { code, json, err ->
            listener?.onResult(code == 200 && json?.optBoolean("verified") == true, err ?: json?.optString("error"))
        }
    }

    /**
     * Shows the in-app verification code. Type that code in the panel ("Check code") to prove the app is yours.
     * Call it only from a hidden debug menu, never in front of normal users.
     */
    @JvmStatic
    fun showDebugPanel(activity: Activity) {
        val code = challengeCode
        val msg = buildString {
            append("SDK ").append(VERSION).append("\nStatus: ").append(status ?: "not initialised")
            append("\nAds enabled: ").append(adsEnabled)
            append("\nTest mode: ").append(config.testMode)
            append("\n\nVerification code: ").append(code ?: "— (already verified, or bundle mismatch)")
        }
        if (code != null) track("challenge_shown")
        activity.runOnUiThread {
            AlertDialog.Builder(activity).setTitle("MS Ads debug panel").setMessage(msg).setPositiveButton("OK", null).show()
        }
    }

    /** Measurement event (session_start, level_complete, custom_xxx ...). Ads are counted by the ad trackers, not here. */
    @JvmStatic
    @JvmOverloads
    fun track(name: String, params: Map<String, Any?> = emptyMap()) {
        val ctx = appContext ?: return
        val ev = JSONObject().put("name", name).put("event_id", UUID.randomUUID().toString())
            .put("ts", System.currentTimeMillis()).put("session_id", sessionId)
        if (params.isNotEmpty()) {
            val p = JSONObject(); params.forEach { (k, v) -> p.put(k, v ?: JSONObject.NULL) }; ev.put("params", p)
        }
        val body = Payloads.base(ctx).put("events", JSONArray().put(ev))
        Net.post("/sdk/v1/events", body, signed = true) { _, _, _ -> }
    }

    internal fun log(m: String) {
        if (config.debugLogging) Log.d(TAG, m)
    }
}

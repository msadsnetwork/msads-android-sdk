package com.msads.sdk

import org.json.JSONObject
import java.util.UUID

/** One ad answer from /sdk/v1/ad. */
internal class MSAdsAd(val json: JSONObject) {
    val format: String = json.optString("format")
    val html: String? = json.optString("adm").ifEmpty { null }
    val native: JSONObject? = json.optJSONObject("native")
    val clickUrl: String? = json.optString("click_url").takeIf { it.isNotEmpty() && it != "null" }
    val width: Int = json.optInt("w")
    val height: Int = json.optInt("h")
    val test: Boolean = json.optInt("test") == 1
    val rewardDurationSec: Int = json.optInt("reward_duration", if (json.optInt("test") == 1) 5 else 15)
    val rewardType: String = json.optJSONObject("reward")?.optString("type").orEmpty().ifEmpty { "reward" }
    val rewardAmount: Int = json.optJSONObject("reward")?.optInt("amount", 1) ?: 1
    val rewardToken: String? = json.optJSONObject("reward")?.optString("token")?.takeIf { it.isNotEmpty() }
    private val loadedAt = System.currentTimeMillis()
    private val ttlMs = json.optLong("ttl", 1800) * 1000
    @Volatile private var impFired = false
    @Volatile private var clickFired = false

    fun expired(): Boolean = System.currentTimeMillis() - loadedAt > ttlMs

    private fun list(key: String): List<String> {
        val a = json.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).takeIf { u -> u.startsWith("https://") } }
    }

    fun fireImpression() {
        if (impFired) return
        impFired = true
        list("imp_trackers").forEach(Net::ping)
        MsAds.track("ad_impression", mapOf("format" to format))
    }

    fun fireClick() {
        if (!clickFired) { clickFired = true; list("click_trackers").forEach(Net::ping) }
        MsAds.track("ad_click", mapOf("format" to format))
    }

    fun fireComplete() = list("complete_trackers").forEach(Net::ping)

    companion object {
        fun request(format: String, placementId: String, w: Int, h: Int, cb: (MSAdsAd?, String?) -> Unit) {
            val ctx = MsAds.appContext
            if (ctx == null) { cb(null, "not_initialized"); return }
            if (placementId.isBlank()) { cb(null, "no_ad_unit_id"); return }
            val imp = JSONObject().put("format", format).put("placement_id", placementId).put("w", w).put("h", h)
                .put("instl", if (format == "interstitial" || format == "rewarded") 1 else 0)
                .put("rwdd", if (format == "rewarded") 1 else 0)
            val body = Payloads.base(ctx).put("request_id", UUID.randomUUID().toString().replace("-", "")).put("imp", imp)
            MsAds.track("ad_request", mapOf("format" to format))
            Net.post("/sdk/v1/ad", body, signed = true) { code, json, err ->
                when {
                    code == 200 && json != null && json.optInt("fill") == 1 -> cb(MSAdsAd(json), null)
                    code == 204 -> cb(null, "no_fill")
                    else -> cb(null, err ?: json?.optString("error")?.ifEmpty { null } ?: "http_$code")
                }
            }
        }
    }
}

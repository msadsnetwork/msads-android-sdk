package com.msads.sdk

import android.content.Context
import org.json.JSONObject

internal object Payloads {
    fun base(ctx: Context): JSONObject {
        val cfg = MsAds.config
        val app = JSONObject().put("bundle", ctx.packageName).put("ver", Device.appVersion(ctx))
        return JSONObject()
            .put("sdk", JSONObject().put("ver", MsAds.VERSION).put("platform", "android"))
            .put("app", app)
            .put("device", Device.json(ctx, cfg.childDirected))
            .put("regs", JSONObject().put("coppa", if (cfg.childDirected) 1 else 0))
            .put("test", if (cfg.testMode) 1 else 0)
    }
}

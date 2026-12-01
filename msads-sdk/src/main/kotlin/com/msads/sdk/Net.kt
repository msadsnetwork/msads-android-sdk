package com.msads.sdk

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.concurrent.Executors

/** Small HTTPS client. Callbacks run on the main thread. Requests are HMAC-signed once a session exists. */
internal object Net {
    private val pool = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())
    private val rnd = SecureRandom()
    private const val ALNUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    fun post(path: String, body: JSONObject, signed: Boolean, cb: (Int, JSONObject?, String?) -> Unit) {
        val key = MsAds.appKey
        if (key == null) { main.post { cb(0, null, "not_initialized") }; return }
        pool.execute {
            var code = 0; var json: JSONObject? = null; var err: String? = null
            try {
                val raw = body.toString()
                val c = URL(MsAds.config.baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.connectTimeout = 5000; c.readTimeout = 8000; c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("X-MSADS-App-Key", key)
                val tok = MsAds.sessionToken; val sk = MsAds.sessionKey
                if (signed && tok != null && sk != null) {
                    val ts = (System.currentTimeMillis() / 1000).toString()
                    val nonce = (1..32).map { ALNUM[rnd.nextInt(ALNUM.length)] }.joinToString("")
                                        c.setRequestProperty("X-MSADS-Session", tok)
                    c.setRequestProperty("X-MSADS-Timestamp", ts)
                    c.setRequestProperty("X-MSADS-Nonce", nonce)
                    c.setRequestProperty("X-MSADS-Signature", Signing.sign(sk, ts, nonce, path, raw))
                }
                c.outputStream.use { it.write(raw.toByteArray(Charsets.UTF_8)) }
                code = c.responseCode
                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (text.isNotBlank() && text.trim().startsWith("{")) json = JSONObject(text)
                c.disconnect()
            } catch (t: Throwable) {
                err = t.javaClass.simpleName + ": " + (t.message ?: "")
            }
            MsAds.log("POST $path -> $code")
            main.post { cb(code, json, err) }
        }
    }

    /** Fire-and-forget GET for impression / click / completion trackers. */
    fun ping(url: String) {
        if (!url.startsWith("https://")) return
        pool.execute {
            try {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 5000; c.readTimeout = 5000; c.instanceFollowRedirects = false
                c.responseCode; c.disconnect()
            } catch (_: Throwable) { }
        }
    }

}

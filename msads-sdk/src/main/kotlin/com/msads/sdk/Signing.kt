package com.msads.sdk

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Request signing for the /sdk/v1 endpoints (matches the server's SdkSignature::canonical):
 *   signature = hex(HMAC-SHA256(session_key, "<ts>\n<nonce>\n<path>\n<sha256_hex(body)>"))
 * Pure JVM code (no Android types) so it can be unit tested.
 */
internal object Signing {
    fun canonical(ts: String, nonce: String, path: String, body: String): String =
        ts + "\n" + nonce + "\n" + path + "\n" + sha256Hex(body)

    fun sign(sessionKey: String, ts: String, nonce: String, path: String, body: String): String =
        hmacHex(sessionKey, canonical(ts, nonce, path, body))

    fun sha256Hex(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    fun hmacHex(key: String, msg: String): String {
        val mac = Mac.getInstance("HmacSHA256"); mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

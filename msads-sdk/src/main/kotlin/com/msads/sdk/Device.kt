package com.msads.sdk

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

/** Device fields for the OpenRTB request. The server decides validity; the SDK only reports what it sees. */
internal object Device {
    @Volatile private var ifa: String? = null
    @Volatile private var lmt: Int = 1
    private val io = Executors.newSingleThreadExecutor()

    fun warmUp(ctx: Context) {
        io.execute { readAdvertisingId(ctx) }
    }

    /** Reflection, so the Play Services dependency is optional. Never called on the main thread. */
    private fun readAdvertisingId(ctx: Context) {
        if (MsAds.config.childDirected) return
        try {
            val c = Class.forName("com.google.android.gms.ads.identifier.AdvertisingIdClient")
            val info = c.getMethod("getAdvertisingIdInfo", Context::class.java).invoke(null, ctx) ?: return
            val id = info.javaClass.getMethod("getId").invoke(info) as? String
            val limited = info.javaClass.getMethod("isLimitAdTrackingEnabled").invoke(info) as? Boolean ?: true
            lmt = if (limited) 1 else 0
            ifa = if (!limited) id else null
        } catch (_: Throwable) {
            lmt = 1; ifa = null
        }
    }

    fun installId(ctx: Context): String {
        val sp = ctx.getSharedPreferences("msads_sdk", Context.MODE_PRIVATE)
        return sp.getString("install_id", null) ?: UUID.randomUUID().toString().also { sp.edit().putString("install_id", it).apply() }
    }

    fun json(ctx: Context, childDirected: Boolean): JSONObject {
        val dm = ctx.resources.displayMetrics
        val install = installId(ctx)
        val d = JSONObject()
            .put("devicetype", if (isTablet(ctx)) 5 else 4)
            .put("make", Build.MANUFACTURER).put("model", Build.MODEL)
            .put("os", "android").put("osv", Build.VERSION.RELEASE)
            .put("w", dm.widthPixels).put("h", dm.heightPixels).put("pxratio", dm.density.toDouble())
            .put("language", Locale.getDefault().language)
            .put("connectiontype", connectionType(ctx))
            .put("lmt", if (childDirected) 1 else lmt)
            .put("install_id", install)
            .put("ext", JSONObject().put("msads", JSONObject().put("install_id", install).put("emu", if (looksLikeEmulator()) 1 else 0).put("root", if (looksRooted()) 1 else 0)))
        val id = ifa
        if (!childDirected && lmt == 0 && id != null) d.put("ifa", id)
        return d
    }

    fun appVersion(ctx: Context): String = try {
        @Suppress("DEPRECATION")
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (_: Throwable) { "" }

    /** SHA-256 of the app signing certificate(s), "AA:BB:..." form (matches Play Console › App integrity). */
    @SuppressLint("PackageManagerGetSignatures")
    @Suppress("DEPRECATION")
    fun signingCertsSha256(ctx: Context): List<String> = try {
        val pm = ctx.packageManager
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory }?.toList() ?: emptyList()
        } else {
            pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES).signatures?.toList() ?: emptyList()
        }
        sigs.map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString(":") { "%02X".format(it) } }.distinct()
    } catch (_: Throwable) { emptyList() }

    private fun isTablet(ctx: Context): Boolean = ctx.resources.configuration.smallestScreenWidthDp >= 600

    @Suppress("DEPRECATION")
    private fun connectionType(ctx: Context): Int = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= 23) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            when {
                caps == null -> 0
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 2
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> 1
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> 3
                else -> 0
            }
        } else when (cm.activeNetworkInfo?.type) {
            ConnectivityManager.TYPE_WIFI -> 2
            ConnectivityManager.TYPE_MOBILE -> 3
            ConnectivityManager.TYPE_ETHERNET -> 1
            else -> 0
        }
    } catch (_: Throwable) { 0 }

    private fun looksLikeEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") || Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("Emulator") || Build.MODEL.contains("Android SDK built for") ||
            Build.HARDWARE.contains("goldfish") || Build.HARDWARE.contains("ranchu") || Build.PRODUCT.contains("sdk_gphone")

    private fun looksRooted(): Boolean =
        listOf("/system/xbin/su", "/system/bin/su", "/sbin/su", "/system/app/Superuser.apk").any { File(it).exists() }
}

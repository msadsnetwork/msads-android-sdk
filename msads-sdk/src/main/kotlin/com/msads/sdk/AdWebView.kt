package com.msads.sdk

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Message
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/** WebView that renders ad HTML and opens clicks in the external browser. */
@SuppressLint("SetJavaScriptEnabled", "ViewConstructor")
internal class AdWebView(context: Context, private val onClick: () -> Unit, private val onLoaded: () -> Unit) : WebView(context) {
    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = false
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        setBackgroundColor(0)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                openExternal(request.url); return true
            }
            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                openExternal(Uri.parse(url)); return true
            }
            override fun onPageFinished(view: WebView, url: String?) { onLoaded() }
        }
        webChromeClient = object : WebChromeClient() {
            // target="_blank" / window.open: catch the URL with a throw-away WebView, then open it outside.
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                if (!isUserGesture) return false
                val tmp = WebView(view.context)
                tmp.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean { openExternal(r.url); v.destroy(); return true }
                }
                (resultMsg.obj as WebView.WebViewTransport).webView = tmp
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    fun loadAd(html: String) = loadDataWithBaseURL("https://msadsnetwork.com/", html, "text/html", "utf-8", null)

    private fun openExternal(uri: Uri) {
        val s = uri.scheme ?: return
        if (s != "http" && s != "https" && s != "market") return
        onClick()
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) { }
    }
}

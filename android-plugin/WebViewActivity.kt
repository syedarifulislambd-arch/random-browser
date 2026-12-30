package com.yafi.randombrowser

import android.annotation.SuppressLint
import android.app.Activity
import android.net.http.SslError
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class WebViewActivity : Activity() {

    private var wv: WebView? = null
    private var urlText: TextView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url     = intent.getStringExtra("url")     ?: "https://www.instagram.com/"
        val ua      = intent.getStringExtra("ua")      ?: ""
        val stealth = intent.getStringExtra("stealth") ?: ""
        val pServer = intent.getStringExtra("server")  ?: ""
        val pPort   = intent.getStringExtra("port")    ?: ""
        val pUser   = intent.getStringExtra("user")    ?: ""
        val pPass   = intent.getStringExtra("pass")    ?: ""

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(0xFF0A0A0A.toInt())

        // TOP BAR
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.setBackgroundColor(0xFF121212.toInt())
        top.setPadding(24, 20, 24, 20)

        urlText = TextView(this)
        urlText?.text = url
        urlText?.setTextColor(0xFFE8E8E8.toInt())
        urlText?.textSize = 13f
        urlText?.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        top.addView(urlText)

        val reloadBtn = ImageButton(this)
        reloadBtn.setImageResource(android.R.drawable.ic_menu_rotate)
        reloadBtn.setBackgroundColor(0x00000000)
        reloadBtn.setOnClickListener { wv?.reload() }
        top.addView(reloadBtn)

        root.addView(top, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        // WEBVIEW
        val web = WebView(this)
        web.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        )

        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.allowFileAccess = true
        s.allowContentAccess = true
        s.setSupportMultipleWindows(true)
        s.javaScriptCanOpenWindowsAutomatically = true
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        if (ua.isNotEmpty()) s.userAgentString = ua

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(web, true)
        cm.flush()

        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, u: String?) {
                super.onPageFinished(view, u)
                if (!u.isNullOrEmpty()) urlText?.text = u
            }

            override fun onReceivedHttpAuthRequest(
                view: WebView?, handler: HttpAuthHandler?, host: String?, realm: String?
            ) {
                if (pUser.isNotEmpty()) handler?.proceed(pUser, pPass)
                else super.onReceivedHttpAuthRequest(view, handler, host, realm)
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.proceed()
            }
        }
        web.webChromeClient = WebChromeClient()

        if (stealth.isNotEmpty()) {
            try {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                    WebViewCompat.addDocumentStartJavaScript(web, stealth, setOf("*"))
                }
            } catch (e: Exception) { }
        }

        if (pServer.isNotEmpty() && pPort.isNotEmpty()) {
            try {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                    val cfg = ProxyConfig.Builder()
                        .addProxyRule("$pServer:$pPort")
                        .build()
                    ProxyController.getInstance().setProxyOverride(cfg, {}, {})
                }
            } catch (e: Exception) { }
        }

        web.loadUrl(url)
        wv = web
        root.addView(web)

        // BOTTOM NAV
        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.setBackgroundColor(0xFF121212.toInt())
        nav.setPadding(8, 8, 8, 8)

        fun addNav(iconRes: Int, action: () -> Unit) {
            val b = ImageButton(this)
            b.setImageResource(iconRes)
            b.setBackgroundColor(0x00000000)
            b.setOnClickListener { action() }
            b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            nav.addView(b)
        }

        addNav(android.R.drawable.ic_media_previous) { if (wv?.canGoBack() == true) wv?.goBack() }
        addNav(android.R.drawable.ic_media_next) { if (wv?.canGoForward() == true) wv?.goForward() }
        addNav(android.R.drawable.ic_menu_compass) { wv?.loadUrl(url) }
        addNav(android.R.drawable.ic_menu_close_clear_cancel) { finish() }

        root.addView(nav, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        setContentView(root)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (wv?.canGoBack() == true) { wv?.goBack(); return true }
            finish()
        }
        return super.onKeyDown(keyCode, event)
    }
}

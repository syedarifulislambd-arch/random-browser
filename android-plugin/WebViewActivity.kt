package com.yafi.randombrowser

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView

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

        try {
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
        } catch (e: Exception) { }

        try {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(web, true)
            cm.flush()
        } catch (e: Exception) { }

        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, u: String?) {
                super.onPageFinished(view, u)
                if (!u.isNullOrEmpty()) urlText?.text = u
            }

            override fun onReceivedHttpAuthRequest(
                view: WebView?, handler: HttpAuthHandler?, host: String?, realm: String?
            ) {
                try {
                    if (pUser.isNotEmpty()) handler?.proceed(pUser, pPass)
                    else super.onReceivedHttpAuthRequest(view, handler, host, realm)
                } catch (e: Exception) { }
            }
        }
        web.webChromeClient = WebChromeClient()

        // STEALTH + PROXY — wrapped try/catch (webkit er class na thakleo crash hobe na)
        try {
            if (stealth.isNotEmpty()) {
                val webkitFeature = Class.forName("androidx.webkit.WebViewFeature")
                val docStart = webkitFeature.getField("DOCUMENT_START_SCRIPT").get(null) as String
                val isSupported = webkitFeature.getMethod("isFeatureSupported", String::class.java)
                    .invoke(null, docStart) as Boolean
                if (isSupported) {
                    val compat = Class.forName("androidx.webkit.WebViewCompat")
                    val method = compat.getMethod(
                        "addDocumentStartJavaScript",
                        WebView::class.java, String::class.java, Set::class.java
                    )
                    method.invoke(null, web, stealth, setOf("*"))
                }
            }
        } catch (e: Throwable) {
            // stealth fail holeo WebView cholbe
        }

        try {
            if (pServer.isNotEmpty() && pPort.isNotEmpty()) {
                val wf = Class.forName("androidx.webkit.WebViewFeature")
                val proxyOverride = wf.getField("PROXY_OVERRIDE").get(null) as String
                val supported = wf.getMethod("isFeatureSupported", String::class.java)
                    .invoke(null, proxyOverride) as Boolean
                if (supported) {
                    val pcb = Class.forName("androidx.webkit.ProxyConfig\$Builder")
                    val builder = pcb.getDeclaredConstructor().newInstance()
                    pcb.getMethod("addProxyRule", String::class.java)
                        .invoke(builder, "$pServer:$pPort")
                    val cfg = pcb.getMethod("build").invoke(builder)
                    val pc = Class.forName("androidx.webkit.ProxyController")
                    val instance = pc.getMethod("getInstance").invoke(null)
                    val cfgClass = Class.forName("androidx.webkit.ProxyConfig")
                    val setOverride = pc.getMethod(
                        "setProxyOverride",
                        cfgClass, Map::class.java, Runnable::class.java
                    )
                    setOverride.invoke(instance, cfg, emptyMap<String, String>(), Runnable {})
                }
            }
        } catch (e: Throwable) {
            // proxy set fail holeo WebView cholbe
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

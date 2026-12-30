package com.yafi.randombrowser

import android.content.Intent
import android.util.Base64
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

@CapacitorPlugin(name = "BrowserLauncher")
class WebViewPlugin : Plugin() {

    @PluginMethod
    fun open(call: PluginCall) {
        try {
            val url     = call.getString("url")    ?: "https://www.instagram.com/"
            val ua      = call.getString("ua")     ?: ""
            val stealth = call.getString("stealth")?: ""
            val server  = call.getString("server") ?: ""
            val port    = call.getString("port")   ?: ""
            val user    = call.getString("user")   ?: ""
            val pass    = call.getString("pass")   ?: ""

            val i = Intent(activity, WebViewActivity::class.java)
            i.putExtra("url", url)
            i.putExtra("ua", ua)
            i.putExtra("stealth", stealth)
            i.putExtra("server", server)
            i.putExtra("port", port)
            i.putExtra("user", user)
            i.putExtra("pass", pass)
            activity?.startActivity(i)
            call.resolve()
        } catch (e: Throwable) {
            call.reject("Open error: ${e.message}")
        }
    }

    @PluginMethod
    fun testProxy(call: PluginCall) {
        val server  = call.getString("server") ?: ""
        val portStr = call.getString("port")   ?: "8080"
        val user    = call.getString("user")   ?: ""
        val pass    = call.getString("pass")   ?: ""

        if (server.isEmpty()) { call.reject("Server required"); return }
        val port = portStr.toIntOrNull() ?: 8080

        Thread {
            try {
                val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress(server, port))
                val conn = URL("http://ip-api.com/json").openConnection(proxy) as HttpURLConnection
                conn.connectTimeout = 12000
                conn.readTimeout    = 12000
                conn.requestMethod  = "GET"
                conn.instanceFollowRedirects = true

                if (user.isNotEmpty()) {
                    val auth = Base64.encodeToString("$user:$pass".toByteArray(), Base64.NO_WRAP)
                    conn.setRequestProperty("Proxy-Authorization", "Basic $auth")
                }

                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    if (json.optString("status") == "fail") {
                        call.reject("Proxy test fail: ${json.optString("message")}")
                        return@Thread
                    }
                    val ret = JSObject()
                    ret.put("ok", true)
                    ret.put("ip",          json.optString("query"))
                    ret.put("country",     json.optString("country"))
                    ret.put("countryCode", json.optString("countryCode"))
                    ret.put("city",        json.optString("city"))
                    ret.put("region",      json.optString("regionName"))
                    ret.put("lat",         json.optDouble("lat"))
                    ret.put("lon",         json.optDouble("lon"))
                    ret.put("timezone",    json.optString("timezone"))
                    ret.put("isp",         json.optString("isp"))
                    call.resolve(ret)
                } else {
                    call.reject("Proxy failed: HTTP $code")
                }
            } catch (e: Throwable) {
                call.reject("Proxy test failed: ${e.message}")
            }
        }.start()
    }
}

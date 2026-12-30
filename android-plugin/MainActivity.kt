package com.yafi.randombrowser

import android.os.Bundle
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            registerPlugin(WebViewPlugin::class.java)
        } catch (e: Throwable) {
            // plugin register fail holeo app crash hobe na
        }
    }
}

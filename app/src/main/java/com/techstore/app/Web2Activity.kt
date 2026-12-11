
package com.techstore.app

import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class Web2Activity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_web2)

        webView = findViewById(R.id.webViewWeb2)

        val estado = findViewById<TextView>(R.id.textoEstadoWeb2)
        estado.text = "CONECTADO"

        configurarWebView()
    }

    private fun configurarWebView() {

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true

            allowFileAccess = true
            allowContentAccess = false

            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false

            javaScriptCanOpenWindowsAutomatically = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

            cacheMode = WebSettings.LOAD_DEFAULT

            builtInZoomControls = false
            displayZoomControls = false
        }

        // Puente JavaScript-Kotlin para el catálogo local.
        webView.addJavascriptInterface(
            WebAppBridge(applicationContext),
            "AndroidBridge"
        )

        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {

                val url = request?.url ?: return true

                // Solo permite archivos del directorio android_asset.
                val esAssetLocal =
                    url.scheme == "file" &&
                            url.path?.startsWith("/android_asset/") == true

                return !esAssetLocal
            }
        }

        // Carga del catálogo web local.
        webView.loadUrl("file:///android_asset/catalogo_web2.html")
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("AndroidBridge")
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.webViewClient = WebViewClient()
            webView.destroy()
        }

        super.onDestroy()
    }
}

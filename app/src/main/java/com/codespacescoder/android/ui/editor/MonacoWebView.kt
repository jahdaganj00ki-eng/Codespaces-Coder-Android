package com.codespacescoder.android.ui.editor

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.codespacescoder.android.domain.model.ContentFile
import org.json.JSONObject

private const val ASSET_BASE = "https://appassets.androidplatform.net/assets/"

@Composable
fun MonacoWebView(
    file: ContentFile?,
    onSave: (path: String, content: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var loadedKey by remember { mutableStateOf<String?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { context -> createWebView(context, onSave) },
        update = { webView ->
            if (file != null) {
                val key = "${file.path}:${file.sha}"
                if (key != loadedKey) {
                    loadedKey = key
                    val script = "window.loadFile(${JSONObject.quote(file.path)}, " +
                        "${JSONObject.quote(file.content)});"
                    webView.evaluateJavascript(script, null)
                }
            }
        },
    )
}

private fun createWebView(context: Context, onSave: (String, String) -> Unit): WebView {
    val webView = WebView(context)
    webView.settings.apply {
        javaScriptEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        domStorageEnabled = true
        safeBrowsingEnabled = true
    }
    val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .build()
    webView.webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            val url = request.url.toString()
            if (url.startsWith(ASSET_BASE)) return false
            CustomTabsIntent.Builder().build().launchUrl(view.context, Uri.parse(url))
            return true
        }
    }
    webView.addJavascriptInterface(MonacoBridge(onSave), "AndroidBridge")
    webView.loadUrl("${ASSET_BASE}monaco/editor.html")
    return webView
}
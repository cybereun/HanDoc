package com.handoc.app.engine

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import java.io.ByteArrayInputStream
import java.io.IOException

/**
 * Serves bundled `@rhwp/core` assets (`viewer.html`, `rhwp.js`, `rhwp_bg.wasm`) AND
 * in-memory opened document bytes 100% offline over `https://appassets.androidplatform.net/`
 * with explicit MIME types (including `application/wasm`) so ES Modules and WebAssembly
 * run cleanly in Android WebView with zero network usage.
 */
class RhwpAssetInterceptor(
    context: Context,
    private val currentDocumentBytesProvider: () -> ByteArray?
) {
    private val appContext = context.applicationContext

    private val loader: WebViewAssetLoader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/") { path ->
            serveAssetWithMime(path)
        }
        .addPathHandler("/doc/") { _ ->
            val bytes = currentDocumentBytesProvider()
            if (bytes != null) {
                WebResourceResponse(
                    "application/octet-stream",
                    null,
                    200,
                    "OK",
                    mapOf(
                        "Cache-Control" to "no-store",
                        "Access-Control-Allow-Origin" to "*"
                    ),
                    ByteArrayInputStream(bytes)
                )
            } else {
                WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
            }
        }
        .build()

    fun shouldInterceptRequest(uri: Uri): WebResourceResponse? {
        return loader.shouldInterceptRequest(uri)
    }

    private fun serveAssetWithMime(path: String): WebResourceResponse? {
        val cleanPath = path.trimStart('/')
        return try {
            val stream = appContext.assets.open(cleanPath)
            val mime = when {
                cleanPath.endsWith(".wasm", ignoreCase = true) -> "application/wasm"
                cleanPath.endsWith(".js", ignoreCase = true) ||
                    cleanPath.endsWith(".mjs", ignoreCase = true) -> "application/javascript"
                cleanPath.endsWith(".html", ignoreCase = true) -> "text/html"
                cleanPath.endsWith(".css", ignoreCase = true) -> "text/css"
                cleanPath.endsWith(".svg", ignoreCase = true) -> "image/svg+xml"
                cleanPath.endsWith(".woff2", ignoreCase = true) -> "font/woff2"
                cleanPath.endsWith(".ttf", ignoreCase = true) -> "font/ttf"
                cleanPath.endsWith(".json", ignoreCase = true) -> "application/json"
                else -> "application/octet-stream"
            }
            val encoding = if (mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json") {
                "utf-8"
            } else {
                null
            }
            WebResourceResponse(
                mime,
                encoding,
                200,
                "OK",
                mapOf("Cache-Control" to "no-cache"),
                stream
            )
        } catch (_: IOException) {
            null
        }
    }

    companion object {
        const val VIEWER_URL = "https://appassets.androidplatform.net/assets/rhwp/viewer.html"
        fun documentUrl(loadId: Long): String =
            "https://appassets.androidplatform.net/doc/current?t=$loadId"
    }
}

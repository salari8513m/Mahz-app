package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.model.CarModel
import java.util.Locale

/** Car models that ship a real 3D model (GLB) in assets/car3d. */
val CarModel.has3DModel: Boolean
    get() = this == CarModel.PEUGEOT_PARS

/**
 * Interactive 3D rear view of the car (drag to rotate), rendered with <model-viewer>
 * inside a transparent WebView, fully offline from the APK assets. Channel 0 lights the
 * left taillight and channel 1 the right one, as seen from behind the car.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun Car3DStage(
    ch0Glow: Float,
    ch1Glow: Float,
    modifier: Modifier = Modifier
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var ready by remember { mutableStateOf(false) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onReady() {
                        post { ready = true }
                    }
                }, "Android")
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest
                    ): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
                }
                // Let the user rotate the car without the screen scrolling away
                setOnTouchListener { v, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                        event.actionMasked == MotionEvent.ACTION_MOVE
                    ) {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    false
                }
                loadUrl("https://appassets.androidplatform.net/assets/car3d/car3d.html")
                webView = this
            }
        },
        onRelease = { it.destroy() }
    )

    LaunchedEffect(ready, ch0Glow, ch1Glow) {
        if (ready) {
            val js = String.format(
                Locale.US, "window.setGlow&&setGlow(%.3f,%.3f);",
                ch0Glow.coerceIn(0f, 1f), ch1Glow.coerceIn(0f, 1f)
            )
            webView?.evaluateJavascript(js, null)
        }
    }
}

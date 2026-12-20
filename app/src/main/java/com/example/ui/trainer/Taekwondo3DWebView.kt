package com.example.ui.trainer

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AnimationTechnique
import com.example.data.ExerciseSide

enum class CameraPreset3D(val jsKey: String, val label: String) {
    THREE_QUARTER("3Q", "3/4"),
    SIDE("SIDE", "Side"),
    FRONT("FRONT", "Front"),
    BACK("BACK", "Back"),
    TOP("TOP", "Top"),
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun Taekwondo3DTrainerView(
    technique: AnimationTechnique,
    side: ExerciseSide,
    beltColor: Color,
    isPlaying: Boolean,
    cycleDurationMs: Int,
    showTargetGuides: Boolean,
    cameraPreset: CameraPreset3D,
    manualPhaseT: Float? = null,
    onTargetImpact: () -> Unit = {},
    onPhaseChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnTargetImpact by rememberUpdatedState(onTargetImpact)
    val currentOnPhaseChanged by rememberUpdatedState(onPhaseChanged)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val htmlContent = remember(context) {
        context.assets.open("tkd_3d_trainer.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    val beltHex = remember(beltColor) {
        val rgb = beltColor.toArgb() and 0x00FFFFFF
        "#%06X".format(rgb)
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var useFallbackRenderer by remember { mutableStateOf(false) }

    fun pushState(webView: WebView) {
        val safeCycleMs = cycleDurationMs.coerceIn(600, 8000)
        val phaseJs = if (manualPhaseT != null) {
            "manualPhaseT: ${manualPhaseT.coerceIn(0f, 1f)},"
        } else ""
        val js = """
            if (window.setTkdState) {
              window.setTkdState({
                technique: "${technique.name}",
                side: "${side.name}",
                beltHex: "$beltHex",
                isPlaying: $isPlaying,
                cycleDurationMs: $safeCycleMs,
                showGuides: $showTargetGuides,
                $phaseJs
                camPreset: "${cameraPreset.jsKey}"
              });
            }
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    LaunchedEffect(pageLoaded, technique, side, beltHex, isPlaying, cycleDurationMs, showTargetGuides, cameraPreset, manualPhaseT) {
        val wv = webViewRef
        if (pageLoaded && wv != null) {
            pushState(wv)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val wv = webViewRef
            webViewRef = null
            if (wv != null) {
                safelyDisposeWebView(wv)
            }
        }
    }

    if (useFallbackRenderer) {
        AnimatedTaekwondoTrainer(
            technique = technique,
            side = side,
            beltColor = beltColor,
            isPlaying = isPlaying,
            cycleDurationMs = cycleDurationMs,
            showTargetGuides = showTargetGuides,
            modifier = modifier,
        )
        return
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                // Let Chromium manage its own compositor surface (forced HW layer causes emulator renderer crashes)
                setBackgroundColor(AndroidColor.rgb(219, 230, 243))
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    setSupportMultipleWindows(false)
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        safeBrowsingEnabled = false
                    }
                }
                // Let user drag/pinch to orbit 3D camera without parent scroll stealing gestures
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean = true

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageLoaded = true
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?,
                    ): Boolean {
                        if (view != null) {
                            (view.parent as? ViewGroup)?.removeView(view)
                            runCatching { view.destroy() }
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                        }
                        useFallbackRenderer = true
                        return true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            useFallbackRenderer = true
                        }
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onTargetImpact() {
                            post {
                                if (currentIsPlaying && !useFallbackRenderer) {
                                    currentOnTargetImpact()
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onPhaseChanged(phaseCode: Int) {
                            val clamped = phaseCode.coerceIn(0, 5)
                            post {
                                if (currentIsPlaying && !useFallbackRenderer) {
                                    currentOnPhaseChanged(clamped)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onWebGlUnavailable() {
                            post {
                                useFallbackRenderer = true
                            }
                        }
                    },
                    IMPACT_BRIDGE_NAME,
                )
                loadDataWithBaseURL(
                    "https://local.strikersdojo.app/",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewRef = this
            }
        },
        update = { wv ->
            webViewRef = wv
        },
    )
}

private fun safelyDisposeWebView(webView: WebView) {
    runCatching {
        webView.evaluateJavascript("if (window.disposeTkdTrainer) { window.disposeTkdTrainer(); }", null)
    }
    runCatching { webView.removeJavascriptInterface(IMPACT_BRIDGE_NAME) }
    runCatching { webView.onPause() }
    runCatching { webView.stopLoading() }
    runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
    runCatching { webView.loadUrl("about:blank") }
    runCatching { webView.removeAllViews() }
    runCatching { webView.destroy() }
}

private const val IMPACT_BRIDGE_NAME = "TkdImpactBridge"

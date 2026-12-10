package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * A robust WebView component with native SwipeRefreshLayout pull-to-refresh.
 *
 * Highlights:
 * - Pull-to-refresh animation via SwipeRefreshLayout.
 * - Refresh works only when the user swipes down at the very top of the page.
 * - Avoids refreshing when the page is scrolled down by utilizing `setOnChildScrollUpCallback`.
 * - Reloads the current page (`webView.reload()`), preserving history, JavaScript, and cookies.
 * - Full support for JavaScript, DOM storage, cookies, zoom, and hardware acceleration.
 * - Preserves back navigation history via Compose BackHandler.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PullToRefreshWebView(
    url: String,
    modifier: Modifier = Modifier,
    onTitleChanged: (String) -> Unit = {},
    onProgressChanged: (Float) -> Unit = {},
    onLoadingStateChanged: (Boolean) -> Unit = {},
    onCanGoBackChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    // Intercept back presses to navigate back in WebView history
    BackHandler(enabled = canGoBack) {
        webViewRef?.let { wv ->
            if (wv.canGoBack()) {
                wv.goBack()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                clearHistory()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxSize()
            .testTag("pull_to_refresh_webview"),
        factory = { ctx ->
            val swipeRefreshLayout = SwipeRefreshLayout(ctx).apply {
                // Color scheme for pull-to-refresh animation matching dark/vibrant theme
                setColorSchemeColors(
                    android.graphics.Color.parseColor("#1DB954"), // Spotify / MPlayer green
                    android.graphics.Color.parseColor("#2ECC71"),
                    android.graphics.Color.parseColor("#00E676")
                )
                setProgressBackgroundColorSchemeColor(android.graphics.Color.parseColor("#1E1E1E"))
            }

            val webView = WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                // Configure WebSettings
                settings.apply {
                    // 1. JavaScript Enabled
                    javaScriptEnabled = true
                    javaScriptCanOpenWindowsAutomatically = true

                    // 2. Storage & Cache (preserves session, auth tokens, local state)
                    domStorageEnabled = true
                    databaseEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT

                    // 3. Viewport & Scaling
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false

                    // 4. Media & Safe Defaults
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }

                // 5. Enable & Preserve Cookies across navigation and reloads
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)

                // 6. Avoid refreshing when the page is scrolled down!
                // SwipeRefreshLayout checks onChildScrollUpCallback to see if child can scroll up.
                // If webView.canScrollVertically(-1) is true (or scrollY > 0), the user is scrolled down,
                // so callback returns TRUE, preventing SwipeRefreshLayout from intercepting the gesture.
                swipeRefreshLayout.setOnChildScrollUpCallback { _, _ ->
                    canScrollVertically(-1) || scrollY > 0
                }

                // 7. Swipe down -> refresh/reload the current page
                // webView.reload() reloads the current URL preserving history, JavaScript, and cookies
                swipeRefreshLayout.setOnRefreshListener {
                    reload()
                }

                // 8. Custom WebViewClient to manage page lifecycle and history
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, pageUrl, favicon)
                        onLoadingStateChanged(true)
                        canGoBack = canGoBack()
                        onCanGoBackChanged(canGoBack)
                    }

                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                        super.onPageFinished(view, pageUrl)
                        swipeRefreshLayout.isRefreshing = false
                        onLoadingStateChanged(false)
                        canGoBack = canGoBack()
                        onCanGoBackChanged(canGoBack)

                        // Persist cookies
                        cookieManager.flush()

                        view?.title?.let { t ->
                            if (t.isNotBlank()) onTitleChanged(t)
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            swipeRefreshLayout.isRefreshing = false
                            onLoadingStateChanged(false)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val requestUrl = request?.url ?: return false
                        val scheme = requestUrl.scheme ?: ""

                        // Normal http / https navigations stay inside the WebView, preserving history
                        if (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) {
                            return false
                        }

                        // Open external schemes (mailto, tel, intent, etc.) in external apps
                        return try {
                            val intent = Intent(Intent.ACTION_VIEW, requestUrl)
                            ctx.startActivity(intent)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    }
                }

                // 9. WebChromeClient for title and progress animation tracking
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        val progressFraction = (newProgress / 100f).coerceIn(0f, 1f)
                        onProgressChanged(progressFraction)
                        if (newProgress >= 100) {
                            swipeRefreshLayout.isRefreshing = false
                        }
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        super.onReceivedTitle(view, title)
                        if (!title.isNullOrBlank()) {
                            onTitleChanged(title)
                        }
                    }
                }

                // Initial page load
                loadUrl(url)
            }

            swipeRefreshLayout.addView(webView)
            webViewRef = webView
            swipeRefreshLayout
        },
        update = { swipeRefreshLayout ->
            // If the requested URL changes to a completely different URL, load it
            val webView = webViewRef
            if (webView != null && webView.url != url && !url.isBlank()) {
                val currentUrl = webView.url
                if (currentUrl == null || !currentUrl.startsWith(url)) {
                    webView.loadUrl(url)
                }
            }
        }
    )
}

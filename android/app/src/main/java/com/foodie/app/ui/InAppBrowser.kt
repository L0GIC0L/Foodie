package com.foodie.app.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

enum class SiteMode { Order, Rewards }

/** One live WebView plus the observable state the UI needs about it. */
class BrowserState(context: Context, private val host: WebViewHost) {
    var mode by mutableStateOf(SiteMode.Order)
    var loading by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var canGoBack by mutableStateOf(false)
    var loadedTarget: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    val webView: WebView = WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowContentAccess = false
        settings.allowFileAccess = false
        settings.setSupportMultipleWindows(false)
        settings.javaScriptCanOpenWindowsAutomatically = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                openExternallyIfNotWeb(view.context, request.url, request.isForMainFrame || request.hasGesture())

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                host.onRenderProcessGone(this@BrowserState)
                return true
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                this@BrowserState.loading = true
            }

            override fun onPageFinished(view: WebView, url: String?) {
                this@BrowserState.loading = false
                this@BrowserState.canGoBack = view.canGoBack()
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                this@BrowserState.canGoBack = view.canGoBack()
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                this@BrowserState.progress = newProgress / 100f
                this@BrowserState.loading = newProgress < 100
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams,
            ): Boolean = host.chooseFile(fileChooserParams.createIntent(), filePathCallback)
        }
    }

    private var destroyed = false

    fun destroy() {
        if (destroyed) return
        destroyed = true
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.destroy()
    }
}

/** Keeps one [BrowserState] per card id so pages stay alive across restaurant switches and folding. */
class WebViewHost {
    /** Least recently shown first; the last entry is the most recently shown. */
    private val states = LinkedHashMap<String, BrowserState>()

    /** Bumped when a state is dropped behind the UI's back so [stateFor] callers recompose. */
    private var generation by mutableIntStateOf(0)

    /** Set by the screen; launches the system file picker and returns false when it cannot. */
    var fileChooser: ((Intent, ValueCallback<Array<Uri>>) -> Boolean)? = null

    fun chooseFile(intent: Intent, callback: ValueCallback<Array<Uri>>): Boolean =
        fileChooser?.invoke(intent, callback) ?: false

    private var visibleId: String? = null
    private var resumed = false

    fun stateFor(context: Context, id: String): BrowserState {
        generation // read so a dropped state is recreated on recomposition
        return states.getOrPut(id) { BrowserState(context, this).also { applyPauseState() } }
    }

    /** The renderer died: drop and destroy that card's state; it is recreated when next shown. */
    fun onRenderProcessGone(state: BrowserState) {
        val id = states.entries.firstOrNull { it.value === state }?.key
        if (id != null) states.remove(id)
        state.destroy()
        generation++
    }

    fun setResumed(value: Boolean) {
        resumed = value
        applyPauseState()
    }

    fun setVisible(id: String) {
        visibleId = id
        states.remove(id)?.let { states[id] = it }
        trimToLimit()
        applyPauseState()
    }

    fun clearVisible(id: String) {
        if (visibleId == id) visibleId = null
        applyPauseState()
    }

    /** Only the shown card's WebView runs, and only while the app is resumed. */
    private fun applyPauseState() {
        states.forEach { (id, s) ->
            if (resumed && id == visibleId) s.webView.onResume() else s.webView.onPause()
        }
    }

    /** Keeps at most [MAX_LIVE] WebViews, destroying the least recently shown; never the visible one. */
    private fun trimToLimit() {
        while (states.size > MAX_LIVE) {
            val victim = states.keys.firstOrNull { it != visibleId } ?: return
            states.remove(victim)?.destroy()
        }
    }

    fun existing(id: String): BrowserState? = states[id]

    fun retainOnly(ids: Set<String>) {
        states.keys.filter { it !in ids }.forEach { states.remove(it)?.destroy() }
        if (visibleId !in ids) visibleId = null
    }

    private companion object {
        const val MAX_LIVE = 4
    }

    fun destroyAll() {
        states.values.forEach { it.destroy() }
        states.clear()
    }
}

/** Returns false (stay in the WebView) for web pages; hands every other scheme to the system. */
private fun openExternallyIfNotWeb(context: Context, uri: Uri, allowExternal: Boolean): Boolean {
    val scheme = uri.scheme?.lowercase()
    if (scheme == null || scheme in setOf("http", "https", "about", "data", "blob", "javascript")) return false
    if (!allowExternal) return true // background subframe/script navigation: block silently
    try {
        val intent = if (scheme == "intent") {
            Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = null
                selector = null
            }
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Couldn't open this link", Toast.LENGTH_SHORT).show()
    }
    return true
}

/** The web content area: a thin progress bar over the card's WebView. */
@Composable
fun InAppBrowser(state: BrowserState, target: String, backEnabled: Boolean, modifier: Modifier = Modifier) {
    LaunchedEffect(state, target) {
        if (target.isNotBlank() && state.loadedTarget != target) {
            state.loadedTarget = target
            state.webView.loadUrl(target)
        }
    }
    BackHandler(enabled = backEnabled && state.canGoBack) { state.webView.goBack() }

    Box(modifier.fillMaxSize().imePadding()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { FrameLayout(it) },
            update = { frame ->
                val wv = state.webView
                if (wv.parent !== frame) {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    frame.removeAllViews()
                    frame.addView(wv)
                }
            },
            onRelease = { it.removeAllViews() },
        )
        if (state.loading) {
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            )
        }
    }
}

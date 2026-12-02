package app.ourdays.ui.games

import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.ourdays.data.AdBlock
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import ourdays.app.R

/**
 * The shared browser (round 7). Our own games, Focus and the YouTube
 * player are gone — the app now embeds third-party sites instead
 * (Watch2Gether, the online study room, the game portals), and they all
 * open here: a plain WebView with a URL bar on top, so a room link can
 * be pasted in and shared back out.
 *
 * Ad blocker: every request passes through [AdBlock] — ad-network hosts
 * get an empty response. Ads a site serves from its own host are not
 * blocked; they are indistinguishable from the site itself.
 *
 * Navigation stays INSIDE the WebView (shouldOverrideUrlLoading returns
 * false) — the old Watch player blocked its own iframe by returning
 * true, and never loaded.
 */
@Composable
fun SiteBrowser(
    title: String,
    homeUrl: String,
    onBack: () -> Unit,
) {
    val lang = rememberGameLang()
    var urlInput by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf(homeUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var fullScreenView by remember { mutableStateOf<View?>(null) }
    var fullScreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    BackHandler {
        val wv = webView
        when {
            fullScreenView != null -> fullScreenCallback?.onCustomViewHidden()
            wv?.canGoBack() == true -> wv.goBack()
            else -> onBack()
        }
    }

    GameScaffold(title, "", lang, onBack) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp)) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(stringResource(R.string.fun_site_url_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GamePink,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        cursorColor = GamePink,
                    ),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Button(
                    onClick = {
                        currentUrl = browserUrlFor(urlInput, homeUrl)
                        urlInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                ) {
                    Text(stringResource(R.string.watch_browser_go))
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = GamePink,
                )
            }
            SiteWebView(
                fullScreenView = fullScreenView,
                onWebView = { webView = it },
                url = currentUrl,
                onProgress = { progress = it },
                onFullScreen = { view, callback ->
                    fullScreenView = view
                    fullScreenCallback = callback
                },
            )
        }
    }
}

/**
 * The WebView itself, with a fullscreen holder on top. The WebView is
 * created once and kept across recompositions; only its URL changes.
 */
@Composable
private fun SiteWebView(
    fullScreenView: View?,
    onWebView: (WebView) -> Unit,
    url: String,
    onProgress: (Int) -> Unit,
    onFullScreen: (View?, WebChromeClient.CustomViewCallback?) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean = false

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): WebResourceResponse? {
                            val requestUrl = request?.url?.toString().orEmpty()
                            return if (AdBlock.isAdUrl(requestUrl)) {
                                WebResourceResponse(
                                    "text/plain",
                                    "UTF-8",
                                    ByteArrayInputStream(ByteArray(0)),
                                )
                            } else {
                                super.shouldInterceptRequest(view, request)
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            onProgress(newProgress)
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            onFullScreen(view, callback)
                        }

                        override fun onHideCustomView() {
                            onFullScreen(null, null)
                        }
                    }
                    loadUrl(url)
                    onWebView(this)
                }
            },
            update = { view ->
                if (view.url != url) view.loadUrl(url)
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (fullScreenView != null) {
            AndroidView(
                factory = { context ->
                    FrameLayout(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        // The custom view already has a parent (the WebView's
                        // decor); detach it before re-attaching here.
                        (fullScreenView.parent as? ViewGroup)?.removeView(fullScreenView)
                        addView(
                            fullScreenView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * What a pasted line means. Pure, so it is unit-tested.
 * Blank → the home page. A full link stays a link. A bare host gets
 * https:// in front. Anything else is a search.
 */
internal fun browserUrlFor(input: String, homeUrl: String): String {
    val text = input.trim()
    if (text.isBlank()) return homeUrl
    if (text.startsWith("http://") || text.startsWith("https://")) return text
    if (text.contains('.') && !text.contains(' ')) return "https://$text"
    return "https://duckduckgo.com/?q=" + URLEncoder.encode(text, "UTF-8")
}

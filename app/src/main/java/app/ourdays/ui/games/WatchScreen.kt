package app.ourdays.ui.games

import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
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
import java.net.URLEncoder
import ourdays.app.R

/**
 * Watch together, round 6: a SIMPLE YouTube browser — his words, after the
 * sync player never loaded and its floating mini-player sat in a corner,
 * unmovable and unresizable.
 *
 * What this is: a plain WebView pointed at YouTube, with a URL bar on top.
 * Paste a link (watch, youtu.be, shorts, embed) or a search, tap Go, and
 * the video plays with YouTube's OWN player and controls — play, pause,
 * seek, volume, fullscreen — because the page IS youtube.com, not an
 * embedded API player wrapped in our own chrome.
 *
 * What this is NOT: no room, no join, no sync, no watchdog, no mini
 * player, no "In sync" line. The people picker is gone for Watch too —
 * a browser needs nobody picked first.
 */
@Composable
fun WatchScreen(onBack: () -> Unit) {
    val lang = rememberGameLang()
    var urlInput by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf(YOUTUBE_HOME) }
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

    GameScaffold(
        stringResource(R.string.game_watch), "", lang, onBack,
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp)) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(stringResource(R.string.watch_url_hint)) },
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
                        currentUrl = youtubeUrlFor(urlInput)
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
            WatchBrowser(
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
 * Navigation stays INSIDE the WebView (shouldOverrideUrlLoading returns
 * false) — the old player blocked its own iframe by returning true.
 */
@Composable
private fun WatchBrowser(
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
                            request: android.webkit.WebResourceRequest?,
                        ): Boolean = false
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

private const val YOUTUBE_HOME = "https://www.youtube.com"

/**
 * What a pasted line means. Pure, so it is unit-tested.
 * Blank → YouTube home. A full link stays a link (youtu.be becomes a watch
 * link). An 11-char video ID becomes a watch link. Anything else is a
 * YouTube search.
 */
internal fun youtubeUrlFor(input: String): String {
    val text = input.trim()
    if (text.isBlank()) return YOUTUBE_HOME
    val withScheme = if (text.startsWith("http://") || text.startsWith("https://")) {
        text
    } else if (text.startsWith("www.") || text.startsWith("youtube.com") || text.startsWith("youtu.be")) {
        "https://$text"
    } else {
        null
    }
    if (withScheme != null) {
        val short = Regex("""youtu\.be/([A-Za-z0-9_-]{11})""").find(withScheme)
        if (short != null) return "https://www.youtube.com/watch?v=${short.groupValues[1]}"
        return withScheme
    }
    if (Regex("""^[A-Za-z0-9_-]{11}$""").matches(text)) {
        return "https://www.youtube.com/watch?v=$text"
    }
    return "https://www.youtube.com/results?search_query=" +
        URLEncoder.encode(text, "UTF-8")
}

package app.ourdays.ui.games

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.ourdays.data.GameSync
import app.ourdays.data.optLongOrNull
import app.ourdays.data.optStringOrNull
import app.ourdays.data.serverNowMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import ourdays.app.R

/**
 * Watch together, native.
 *
 * RTDB node — identical to docs/games/watch/index.html:
 *   rooms/<roomCode>/watch = {videoId, state: "playing"|"paused",
 *                              positionSec, updatedAt: server-ms, by: <uid>}
 * A play / pause / seek on either phone writes the state + position with a
 * server timestamp; the other phone applies it (seeking when more than 3 s
 * out of sync). Volume and speed are local only, like the web page.
 *
 * THE VIDEO SURFACE, stated honestly: YouTube can only be played lawfully
 * through YouTube's own player, so the video surface is the official
 * YouTube IFrame API, embedded chromeless in a WebView that loads ONLY an
 * inline HTML page holding the player div — no docs/games web page, no
 * browser chrome, no URL bar, no YouTube page UI. All chrome, playlist
 * and controls around it are native Compose (play/pause, seek bar, volume,
 * speed, floating mini-player, "watch something else").
 */
@Composable
fun WatchScreen(roomCode: String, onBack: () -> Unit) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var node by remember { mutableStateOf<JSONObject?>(null) }
    var offsetMs by remember { mutableStateOf(0L) }

    LaunchedEffect(roomCode) {
        if (!sync.ensureAuth()) {
            joinState = JoinState.ERROR
            return@LaunchedEffect
        }
        joinState = when (sync.joinRoom(roomCode)) {
            "joined" -> JoinState.JOINED
            "full" -> JoinState.FULL
            else -> JoinState.ERROR
        }
        if (joinState != JoinState.JOINED) return@LaunchedEffect
        offsetMs = sync.serverOffsetMs()
        while (isActive) {
            sync.getNode(roomCode, "watch")?.let { node = it } ?: run { node = null }
            delay(2000L)
        }
    }

    when (joinState) {
        JoinState.LOADING -> GameScaffold(
            stringResource(R.string.game_watch), "", lang, onBack,
        ) { GameLoading(stringResource(R.string.game_joining)) }
        JoinState.ERROR -> GameScaffold(
            stringResource(R.string.game_watch), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_join_failed), onBack) }
        JoinState.FULL -> GameScaffold(
            stringResource(R.string.game_watch), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_room_full), onBack) }
        JoinState.JOINED -> WatchBody(sync, roomCode, node, offsetMs, lang, onBack)
    }
}

@Composable
private fun WatchBody(
    /** Round 5: the parent's already-authenticated sync (a second GameSync
     * here never authenticated, so its uid was null and the "by" field was
     * always "" — the remote-play echo guard never matched). */
    sync: GameSync,
    roomCode: String,
    node: JSONObject?,
    offsetMs: Long,
    lang: GameLangState,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var linkError by remember { mutableStateOf(false) }
    var fbNote by remember { mutableStateOf(false) }
    var currentVideo by remember { mutableStateOf("") }
    var playerReady by remember { mutableStateOf(false) }
    var playerState by remember { mutableIntStateOf(-1) }
    var currentTime by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(0f) }
    var mini by remember { mutableStateOf(false) }
    // Round 4: the player sometimes never reports ready (slow or blocked
    // IFrame API) — after 10 s the screen says so and offers a retry,
    // instead of a black player whose Play button silently does nothing.
    var playerNotReady by remember { mutableStateOf(false) }
    var webViewKey by remember { mutableStateOf(0) }
    var seeking by remember { mutableStateOf(false) }
    var seekPreview by remember { mutableFloatStateOf(0f) }
    var applyingRemote by remember { mutableStateOf(false) }
    // Plain holder, NOT Compose state: writing state from the AndroidView
    // factory (during composition) would be a composition-time state write.
    val webViewRef = remember { arrayOfNulls<WebView>(1) }
    var loadError by remember { mutableStateOf(false) }

    val remoteVideo = node?.optStringOrNull("videoId") ?: ""
    val myUid = sync.uid
    val videoId = currentVideo.ifBlank { remoteVideo }

    fun js(code: String, onResult: ((String?) -> Unit)? = null) {
        webViewRef[0]?.evaluateJavascript(code, onResult)
    }

    fun writeSync(state: String, posSec: Float) {
        scope.launch {
            sync.patchNode(
                roomCode,
                "watch",
                JSONObject()
                    .put("state", state)
                    .put("positionSec", posSec.toInt())
                    .put("updatedAt", JSONObject().put(".sv", "timestamp"))
                    .put("by", myUid ?: ""),
            )
        }
    }

    // Apply the remote state (the other phone's writes). Skips our own
    // writes (by == uid) and never echoes them back.
    LaunchedEffect(node) {
        val watch = node ?: run {
            if (currentVideo.isNotEmpty()) {
                currentVideo = ""
                mini = false
            }
            return@LaunchedEffect
        }
        val videoId = watch.optStringOrNull("videoId") ?: return@LaunchedEffect
        if (watch.optStringOrNull("by") == myUid) return@LaunchedEffect
        if (videoId != currentVideo) {
            currentVideo = videoId
            mini = false
            if (playerReady) {
                applyingRemote = true
                js("loadVideo('$videoId', ${watch.optLongOrNull("positionSec") ?: 0})") {
                    // loadVideoById alone does not always start playback —
                    // say so explicitly when the room is playing.
                    if (watch.optStringOrNull("state") == "playing") js("playVideo()")
                    applyingRemote = false
                }
            }
            return@LaunchedEffect
        }
        if (!playerReady) return@LaunchedEffect
        val state = watch.optStringOrNull("state") ?: "paused"
        val updatedAt = watch.optLongOrNull("updatedAt") ?: serverNowMs(offsetMs)
        val elapsed = ((serverNowMs(offsetMs) - updatedAt) / 1000f).coerceAtLeast(0f)
        val target = (watch.optLongOrNull("positionSec") ?: 0) + if (state == "playing") elapsed else 0f
        if (kotlin.math.abs(target - currentTime) > 3f) {
            applyingRemote = true
            js("seekTo($target)") { applyingRemote = false }
        }
        if (state == "playing" && playerState != 1) {
            applyingRemote = true
            js("playVideo()") { applyingRemote = false }
        } else if (state == "paused" && playerState == 1) {
            applyingRemote = true
            js("pauseVideo()") { applyingRemote = false }
        }
    }

    // Poll the player's clock while playing; heartbeat the sync position.
    LaunchedEffect(playerState, playerReady) {
        var ticks = 0
        while (isActive && playerReady && playerState == 1) {
            js("getTime()") { result ->
                result?.trim()?.toDoubleOrNull()?.let { currentTime = it.toFloat() }
            }
            js("getDuration()") { result ->
                result?.trim()?.toDoubleOrNull()?.let { duration = it.toFloat() }
            }
            ticks++
            if (ticks % 10 == 0) writeSync("playing", currentTime)
            delay(1000L)
        }
    }

    // Player-ready watchdog (round 4): if the IFrame player never reports
    // ready within 10 s of a video being expected, say so instead of
    // silently showing a black player whose Play button does nothing.
    LaunchedEffect(videoId, webViewKey) {
        if (videoId.isEmpty()) return@LaunchedEffect
        playerNotReady = false
        delay(10_000L)
        if (!playerReady) playerNotReady = true
    }

    // JS bridge: the IFrame player reports state changes here.
    val bridge = remember {
        YouTubeBridge(
            onReady = { playerReady = true },
            onState = { state ->
                val wasApplying = applyingRemote
                playerState = state
                if (!wasApplying && !applyingRemote) {
                    when (state) {
                        1 -> writeSync("playing", currentTime)
                        2 -> writeSync("paused", currentTime)
                    }
                }
            },
            onError = { loadError = true },
        )
    }

    GameScaffold(
        stringResource(R.string.game_watch),
        "",
        lang,
        onBack,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (remoteVideo.isEmpty()) {
                    // Paste a link — both phones watch the same video, in sync.
                    Text(
                        stringResource(R.string.watch_paste_hint),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 24.dp, bottom = 16.dp),
                    )
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it; linkError = false; fbNote = false },
                        label = { Text("https://www.youtube.com/watch?v=…", color = Color.White.copy(alpha = 0.5f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GamePink,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            cursorColor = GamePink,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (linkError) {
                        Text(
                            stringResource(R.string.watch_link_error),
                            color = Color(0xFFFF8A8A),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (fbNote) {
                        Text(
                            stringResource(R.string.watch_fb_note),
                            color = Color(0xFFFFD166),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Button(
                        onClick = {
                            if (isFacebookLink(link)) {
                                fbNote = true
                                return@Button
                            }
                            val id = parseVideoId(link)
                            if (id.isEmpty()) {
                                linkError = true
                                return@Button
                            }
                            currentVideo = id
                            loadError = false
                            scope.launch {
                                sync.putNode(
                                    roomCode,
                                    "watch",
                                    JSONObject()
                                        .put("videoId", id)
                                        .put("state", "playing")
                                        .put("positionSec", 0)
                                        .put("updatedAt", JSONObject().put(".sv", "timestamp"))
                                        .put("by", myUid ?: "")
                                        .toString(),
                                )
                            }
                            if (playerReady) {
                                // Round 4: loading alone does not always
                                // start playback — say play out loud.
                                js("loadVideo('$id', 0)")
                                js("playVideo()")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                    ) {
                        Text(stringResource(R.string.watch_go), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    // Space for the player (top, full width) or mini (docked).
                    if (!mini) Spacer(Modifier.aspectRatio(16f / 9f).fillMaxWidth())
                    Text(
                        stringResource(R.string.watch_in_sync),
                        color = Color(0xFFA9E5B0),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        stringResource(R.string.watch_sync_note),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (loadError) {
                        Text(
                            stringResource(R.string.watch_load_error),
                            color = Color(0xFFFF8A8A),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    if (playerNotReady) {
                        Text(
                            stringResource(R.string.watch_load_error),
                            color = Color(0xFFFF8A8A),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Button(
                            onClick = {
                                playerNotReady = false
                                loadError = false
                                playerReady = false
                                playerState = -1
                                webViewKey++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(stringResource(R.string.game_retry), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    // Native controls: play/pause + seek only. Volume and
                    // speed live in the YouTube player and on the phone
                    // already, so the outside buttons are gone (round 4).
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            // Gated on ready: before the player reports
                            // ready the tap used to silently do nothing.
                            if (!playerReady) return@IconButton
                            if (playerState == 1) js("pauseVideo()") else js("playVideo()")
                        }) {
                            Icon(
                                if (playerState == 1) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            formatWatchTime(if (seeking) seekPreview else currentTime),
                            color = Color.White,
                            fontSize = 13.sp,
                        )
                        Slider(
                            value = if (seeking) seekPreview else currentTime,
                            onValueChange = {
                                seeking = true
                                seekPreview = it
                            },
                            onValueChangeFinished = {
                                seeking = false
                                js("seekTo(${seekPreview.toInt()})")
                                writeSync(if (playerState == 1) "playing" else "paused", seekPreview)
                            },
                            valueRange = 0f..duration.coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = GamePink,
                                activeTrackColor = GamePink,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formatWatchTime(duration),
                            color = Color.White,
                            fontSize = 13.sp,
                        )
                        IconButton(onClick = { mini = !mini }) {
                            Icon(
                                if (mini) Icons.Rounded.OpenInFull else Icons.Rounded.CloseFullscreen,
                                contentDescription = stringResource(R.string.watch_float),
                                tint = Color.White,
                            )
                        }
                    }
                    TextButton(onClick = {
                        link = ""
                        currentVideo = ""
                        mini = false
                        scope.launch { sync.deleteNode(roomCode, "watch") }
                    }) {
                        Text(stringResource(R.string.watch_change), color = Color.White)
                    }
                }
            }
            // The video surface itself: ONE WebView, kept in a single slot so
            // minimising never recreates it. Only its size/position changes.
            if (remoteVideo.isNotEmpty() || currentVideo.isNotEmpty()) {
                Box(
                    Modifier
                        .then(
                            if (mini) {
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .size(220.dp, 124.dp)
                            } else {
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            },
                        )
                        .clip(RoundedCornerShape(if (mini) 12.dp else 0.dp))
                        .background(Color.Black),
                ) {
                    // Round 4: keyed so Retry rebuilds the player from
                    // scratch (a stuck IFrame API never recovers in place).
                    androidx.compose.runtime.key(webViewKey) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    // The partner's Play must start playback here.
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: android.webkit.WebResourceRequest?,
                                        ): Boolean {
                                            // Round 5: this used to return true for EVERY
                                            // request — including the <iframe> the
                                            // YouTube IFrame API creates, so the player
                                            // never loaded and onReady never fired. Only
                                            // main-frame navigations are blocked now;
                                            // subframe (iframe) loads go through.
                                            return request?.isForMainFrame ?: true
                                        }
                                    }
                                    addJavascriptInterface(bridge, "Android")
                                    loadDataWithBaseURL(
                                        "https://www.youtube.com",
                                        YOUTUBE_PLAYER_HTML,
                                        "text/html",
                                        "utf-8",
                                        null,
                                    )
                                    webViewRef[0] = this
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (mini) {
                        Row(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = {
                                if (!playerReady) return@IconButton
                                if (playerState == 1) js("pauseVideo()") else js("playVideo()")
                            }) {
                                Icon(
                                    if (playerState == 1) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                stringResource(R.string.watch_mini_title),
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { mini = false }) {
                                Text(
                                    stringResource(R.string.watch_back_main),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
                // Load the video once the player reports ready — and play
                // it when the room does not say paused (a fresh video, or
                // the partner's play). A paused room loads without playing.
                LaunchedEffect(playerReady, videoId) {
                    if (playerReady && videoId.isNotEmpty()) {
                        js("loadVideo('$videoId', ${node?.optLongOrNull("positionSec") ?: 0})")
                        if (node?.optStringOrNull("state") != "paused") js("playVideo()")
                    }
                }
            }
        }
    }
}

/** Bridge from the IFrame player's JS callbacks into Compose state. */
private class YouTubeBridge(
    private val onReady: () -> Unit,
    private val onState: (Int) -> Unit,
    private val onError: (Int) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        main.post { onReady() }
    }

    @JavascriptInterface
    fun onState(state: Int) {
        main.post { onState(state) }
    }

    @JavascriptInterface
    fun onError(code: Int) {
        main.post { onError(code) }
    }
}

/**
 * Inline player page: ONLY the official YouTube IFrame API player, no page
 * chrome, no URL bar, controls off (native Compose controls drive it).
 * Loaded with loadDataWithBaseURL, never from a URL.
 */
private const val YOUTUBE_PLAYER_HTML = """<!DOCTYPE html>
<html><head><meta name="viewport" content="width=device-width, initial-scale=1">
<style>html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}
#player{width:100%;height:100%}</style></head>
<body><div id="player"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player = null;
function onYouTubeIframeAPIReady() {
  player = new YT.Player('player', {
    height: '100%', width: '100%', videoId: '',
    playerVars: { controls: 0, disablekb: 1, fs: 0, modestbranding: 1, rel: 0, playsinline: 1 },
    events: {
      onReady: function() { Android.onReady(); },
      onStateChange: function(e) { Android.onState(e.data); },
      onError: function(e) { Android.onError(e.data); }
    }
  });
}
function loadVideo(id, sec) { if (player) player.loadVideoById({ videoId: id, startSeconds: sec || 0 }); }
function playVideo() { if (player) player.playVideo(); }
function pauseVideo() { if (player) player.pauseVideo(); }
function seekTo(sec) { if (player) player.seekTo(sec, true); }
function setVolume(v) { if (player) player.setVolume(v); }
function setRate(r) { if (player) player.setPlaybackRate(r); }
function getTime() { return player ? player.getCurrentTime() : 0; }
function getDuration() { return player ? player.getDuration() : 0; }
</script></body></html>"""

/** Video ID from watch?v=, youtu.be/, shorts/, embed/, live/ or a bare ID. */
fun parseVideoId(text: String): String {
    val s = text.trim()
    if (Regex("^[A-Za-z0-9_-]{11}$").matches(s)) return s
    return try {
        val url = java.net.URL(if ("://" !in s) "https://$s" else s)
        val host = url.host.lowercase()
        val query = url.query ?: ""
        val v = Regex("[?&]v=([A-Za-z0-9_-]{11})").find("?$query")?.groupValues?.getOrNull(1)
        if (host == "youtu.be") {
            val id = url.path.trimStart('/')
            if (Regex("^[A-Za-z0-9_-]{11}$").matches(id)) id else ""
        } else if (v != null) {
            v
        } else {
            val parts = url.path.split("/").filter { it.isNotEmpty() }
            val i = listOf("shorts", "embed", "live").mapNotNull { parts.indexOf(it).takeIf { it >= 0 } }.firstOrNull()
            val id = if (i != null) parts.getOrNull(i + 1) ?: "" else ""
            if (Regex("^[A-Za-z0-9_-]{11}$").matches(id)) id else ""
        }
    } catch (e: Exception) {
        ""
    }
}

private fun isFacebookLink(text: String): Boolean {
    val host = try {
        java.net.URL(if ("://" !in text.trim()) "https://${text.trim()}" else text.trim()).host.lowercase()
    } catch (e: Exception) {
        ""
    }
    return host == "facebook.com" || host.endsWith(".facebook.com") || "fb.watch" in text
}

private fun formatWatchTime(seconds: Float): String {
    val s = seconds.coerceAtLeast(0f).toInt()
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    else "$m:${sec.toString().padStart(2, '0')}"
}

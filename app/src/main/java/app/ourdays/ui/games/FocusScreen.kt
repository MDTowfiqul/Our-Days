package app.ourdays.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Focus together, native.
 *
 * RTDB protocol — identical to docs/games/focus/index.html:
 *   rooms/<roomCode>/focus    = {start: server-ms, minutes, dead, deadReason}
 *   rooms/<roomCode>/presence/<uid> = {"present": true, "lastSeen": server-ms}
 *   rooms/<roomCode>/players  (join cap, shared.js joinRoom)
 * Forest rule: if anyone gives up or leaves mid-session (20 s grace), the
 * tree dies for both. `start` is a server timestamp ({".sv": "timestamp"}),
 * so both phones agree on the end time; the local clock is never trusted.
 *
 * Presence over REST cannot use onDisconnect, so each phone heartbeats its
 * presence row every 10 s and deletes it when the screen closes; a partner
 * counts as gone when their lastSeen is older than GameSync.PRESENCE_STALE_MS.
 * The web page writes a plain `true` there and reads it as truthy, so the
 * object shape here interoperates with it.
 */
@Composable
fun FocusScreen(roomCode: String, onBack: () -> Unit) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var focus by remember { mutableStateOf<JSONObject?>(null) }
    var presence by remember { mutableStateOf<JSONObject?>(null) }
    var readyMap by remember { mutableStateOf<JSONObject?>(null) }
    var focusLog by remember { mutableStateOf<JSONObject?>(null) }
    var offsetMs by remember { mutableLongStateOf(0L) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var minutes by remember { mutableIntStateOf(25) }
    var giveUpArmed by remember { mutableStateOf(false) }
    var leftSinceMs by remember { mutableStateOf<Long?>(null) }
    var loggedStart by remember { mutableStateOf<Long?>(null) }

    val myUid = sync.uid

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
        // Mark myself present, with a server timestamp the partner can age.
        sync.putNode(
            roomCode,
            "presence/${sync.uid}",
            JSONObject()
                .put("present", true)
                .put("lastSeen", JSONObject().put(".sv", "timestamp"))
                .toString(),
        )
        while (isActive) {
            sync.getNode(roomCode, "focus")?.let { focus = it }
                ?: run { focus = null }
            sync.getNode(roomCode, "presence")?.let { presence = it }
                ?: run { presence = null }
            sync.getNode(roomCode, "ready")?.let { readyMap = it }
                ?: run { readyMap = null }
            sync.getNode(roomCode, "focusLog")?.let { focusLog = it }
                ?: run { focusLog = null }
            delay(2000L)
        }
    }

    // Presence heartbeat (REST has no onDisconnect).
    LaunchedEffect(roomCode, joinState) {
        if (joinState != JoinState.JOINED) return@LaunchedEffect
        while (isActive) {
            delay(10_000L)
            sync.putNode(
                roomCode,
                "presence/${sync.uid}",
                JSONObject()
                    .put("present", true)
                    .put("lastSeen", JSONObject().put(".sv", "timestamp"))
                    .toString(),
            )
        }
    }

    // Remove my presence mark (and my ready mark) when the screen closes.
    // A detached scope: the screen's own scope is cancelled on dispose, so
    // a launch on it never runs — the row used to linger ~50 s and the
    // partner's tree only withered after staleness + grace (round 4).
    DisposableEffect(roomCode) {
        onDispose {
            val uid = sync.uid
            if (uid != null) {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    sync.deleteNode(roomCode, "presence/$uid")
                    sync.deleteNode(roomCode, "ready/$uid")
                }
            }
        }
    }

    // 1 s ticker for the countdown ring. Keyed on the server offset: the
    // offset arrives after joining, and a LaunchedEffect(Unit) block would
    // keep capturing the initial 0.
    LaunchedEffect(offsetMs) {
        while (isActive) {
            nowMs = serverNowMs(offsetMs)
            delay(1000L)
        }
    }

    // Disarm the give-up button 5 s after arming.
    LaunchedEffect(giveUpArmed) {
        if (giveUpArmed) {
            delay(5000L)
            giveUpArmed = false
        }
    }

    val partnerPresent = isPartnerPresent(presence, myUid, nowMs)
    val iAmPresent = isUidPresent(presence, myUid, nowMs)
    val bothPresent = partnerPresent && iAmPresent

    // Ready handshake (round 4): who has tapped Ready, from rooms/<code>/ready.
    val readyUids: Set<String> = readyMap?.let { map ->
        val out = mutableSetOf<String>()
        val keys = map.keys()
        while (keys.hasNext()) {
            val uid = keys.next()
            if (map.optBoolean(uid, false)) out.add(uid)
        }
        out
    } ?: emptySet()
    val myReady = myUid != null && myUid in readyUids
    val partnerReady = readyUids.any { it != myUid }
    val bothReady = myReady && partnerReady

    // Focus record (round 4): minutes + sessions per player, from focusLog.
    val focusTotals: Map<String, Pair<Int, Int>> = focusLogTotals(focusLog)

    val startMs = focus?.optLongOrNull("start")
    val focusMinutes = focus?.optInt("minutes", 25) ?: 25
    val dead = focus?.optBoolean("dead", false) ?: false
    val deadReason = focus?.optStringOrNull("deadReason")
    val totalMs = focusMinutes * 60_000L
    val remainingMs = if (startMs != null) startMs + totalMs - nowMs else totalMs
    val progress = if (startMs != null) {
        (1f - remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
    } else 0f
    val stage = stageFor(progress)

    // Partner-left rule: 20 s grace, then the tree dies for both.
    // Keyed on nowMs as well, so the expiry is checked every second —
    // without it the effect would only run when presence flips.
    LaunchedEffect(bothPresent, startMs, dead, nowMs) {
        if (startMs == null || dead) {
            leftSinceMs = null
            return@LaunchedEffect
        }
        if (bothPresent) {
            leftSinceMs = null
        } else {
            val since = leftSinceMs
            if (since == null) {
                leftSinceMs = nowMs
            } else if (nowMs - since > 20_000L) {
                scope.launch {
                    sync.patchNode(
                        roomCode,
                        "focus",
                        JSONObject().put("dead", true).put("deadReason", "left"),
                    )
                }
            }
        }
    }
    val graceLeftSec = leftSinceMs?.let { ((it + 20_000L - nowMs) / 1000).coerceAtLeast(0) }

    // The record only counts a session I actually sat through: track
    // presence during this session (resets with each new start).
    var wasPresentDuringSession by remember(startMs) { mutableStateOf(false) }
    LaunchedEffect(startMs, iAmPresent) {
        if (startMs != null && iAmPresent) wasPresentDuringSession = true
    }
    // Record the finished session once (round 4): minutes under
    // focusLog/<uid>/<startMs>. A late joiner (session already over on
    // arrival) never logs it — they were not there for it.
    LaunchedEffect(startMs, remainingMs <= 0) {
        if (startMs == null || remainingMs > 0) return@LaunchedEffect
        if (!wasPresentDuringSession || loggedStart == startMs) return@LaunchedEffect
        loggedStart = startMs
        val uid = sync.uid ?: return@LaunchedEffect
        sync.putNode(
            roomCode,
            "focusLog/$uid/$startMs",
            JSONObject()
                .put("minutes", focusMinutes)
                .put("at", JSONObject().put(".sv", "timestamp"))
                .toString(),
        )
    }

    when (joinState) {
        JoinState.LOADING -> GameScaffold(
            stringResource(R.string.game_focus), "", lang, onBack,
        ) { GameLoading(stringResource(R.string.game_joining)) }
        JoinState.ERROR -> GameScaffold(
            stringResource(R.string.game_focus), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_join_failed), onBack) }
        JoinState.FULL -> GameScaffold(
            stringResource(R.string.game_focus), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_room_full), onBack) }
        JoinState.JOINED -> {
            GameScaffold(
                stringResource(R.string.game_focus),
                when {
                    dead -> lang.text("Tree died", "গাছ মরে গেছে")
                    startMs != null && remainingMs <= 0 -> lang.text("Grown!", "বড় হয়েছে!")
                    startMs != null -> lang.text("Focusing…", "মনোযোগ চলছে…")
                    else -> ""
                },
                lang,
                onBack,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TreeScene(stage = stage, wilted = dead, progress = progress)
                    Text(
                        when {
                            dead -> lang.text("Wilted", "Wilted")
                            startMs == null -> lang.text("Seed", "Seed")
                            else -> lang.text(stageName(stage), stageName(stage))
                        },
                        color = if (dead) Color(0xFFD8A08A) else Color(0xFFA9E5B0),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        when {
                            dead -> ""
                            startMs == null -> lang.text("Ready to plant", "Ready to plant")
                            remainingMs <= 0 -> lang.text("100% grown", "100% grown")
                            else -> "${(progress * 100).toInt()}% ${lang.text("grown", "grown")}"
                        },
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                    )
                    Row(
                        Modifier.padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PresencePill(
                            label = lang.text("You", "তুমি"),
                            present = iAmPresent,
                        )
                        PresencePill(
                            label = if (partnerPresent) {
                                lang.text("Partner", "সঙ্গী")
                            } else {
                                lang.text("Partner · away", "Partner · away")
                            },
                            present = partnerPresent,
                        )
                    }
                    when {
                        startMs == null -> {
                            Text(
                                lang.text(
                                    "Plant a tree together and focus until it grows. If anyone gives up, the tree dies.",
                                    "একসাথে গাছ লাগাও আর মনোযোগ দিয়ে বড় হতে দাও। কেউ হাল ছাড়লে গাছ মরে যাবে।",
                                ),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 20.dp),
                            )
                            Text(
                                lang.text("Forest rule: if anyone leaves or gives up mid-session, the tree dies for both of you.", "Forest rule: if anyone leaves or gives up mid-session, the tree dies for both of you."),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                lang.text("Choose a focus length", "মনোযোগের সময় বেছে নাও"),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 20.dp),
                            )
                            // Round 4: custom time — slider (5–180 min) plus
                            // a minutes field, instead of fixed chips.
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Slider(
                                    value = minutes.toFloat(),
                                    onValueChange = { minutes = it.toInt() },
                                    valueRange = 5f..180f,
                                    steps = 34,
                                    colors = SliderDefaults.colors(
                                        thumbColor = GamePink,
                                        activeTrackColor = GamePink,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = minutes.toString(),
                                    onValueChange = { text ->
                                        text.toIntOrNull()?.let { minutes = it.coerceIn(5, 180) }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = GamePink,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                        cursorColor = GamePink,
                                    ),
                                    modifier = Modifier.width(72.dp).padding(start = 8.dp),
                                )
                                Text(
                                    lang.text("min", "মিনিট"),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                            // Focus record (round 4): minutes + sessions per player.
                            if (focusTotals.isNotEmpty()) {
                                Text(
                                    lang.text("Focus record", "মনোযোগের রেকর্ড"),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(top = 20.dp),
                                )
                                focusTotals.forEach { (uid, total) ->
                                    Text(
                                        (if (uid == myUid) lang.text("You", "তুমি") else lang.text("Partner", "সঙ্গী")) +
                                            ": ${total.first} ${lang.text("min", "মিনিট")} · ${total.second} " +
                                            lang.text("sessions", "সেশন"),
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                            if (!bothPresent) {
                                Text(
                                    lang.text("Waiting for your partner to open this page…", "Waiting for your partner to open this page…"),
                                    color = Color(0xFFFFB2B9),
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                            }
                            // Ready handshake (round 4): the tree only starts
                            // when both of you tapped Ready. Until then the
                            // Plant button stays hidden behind the Ready one.
                            if (!bothReady) {
                                Row(
                                    Modifier.padding(top = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PresencePill(
                                        label = if (myReady) lang.text("You · ready", "তুমি · প্রস্তুত") else lang.text("You · not ready", "তুমি · প্রস্তুত নও"),
                                        present = myReady,
                                    )
                                    PresencePill(
                                        label = if (partnerReady) lang.text("Partner · ready", "সঙ্গী · প্রস্তুত") else lang.text("Partner · not ready", "সঙ্গী · প্রস্তুত নয়"),
                                        present = partnerReady,
                                    )
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val uid = myUid ?: return@launch
                                            sync.putNode(roomCode, "ready/$uid", "true")
                                        }
                                    },
                                    enabled = !myReady,
                                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                    modifier = Modifier.padding(top = 16.dp),
                                ) {
                                    Text(
                                        if (myReady) lang.text("Ready ✓", "প্রস্তুত ✓") else lang.text("I'm ready", "আমি প্রস্তুত"),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            } else {
                                Text(
                                    lang.text("Both ready — plant the tree!", "দুজনেই প্রস্তুত — গাছ লাগাও!"),
                                    color = Color(0xFFA9E5B0),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            sync.putNode(
                                                roomCode,
                                                "focus",
                                                JSONObject()
                                                    .put("start", JSONObject().put(".sv", "timestamp"))
                                                    .put("minutes", minutes)
                                                    .put("dead", false)
                                                    .toString(),
                                            )
                                            sync.deleteNode(roomCode, "ready")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                    modifier = Modifier.padding(top = 16.dp),
                                ) {
                                    Text(lang.text("Plant & focus", "গাছ লাগাও"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        dead -> {
                            Text(
                                if (deadReason == "left") {
                                    lang.text(
                                        "Your partner left and didn't come back in time — the tree died for both of you.",
                                        "Your partner left and didn't come back in time — the tree died for both of you.",
                                    )
                                } else {
                                    lang.text("The tree died — someone gave up.", "গাছটি মরে গেছে — কেউ হাল ছেড়ে দিয়েছে।")
                                },
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 24.dp),
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        sync.deleteNode(roomCode, "focus")
                                        sync.deleteNode(roomCode, "ready")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                modifier = Modifier.padding(top = 24.dp),
                            ) {
                                Text(lang.text("Plant another", "আরেকটি লাগাও"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        remainingMs <= 0 -> {
                            Text(
                                lang.text("Your tree grew! You focused together.", "তোমাদের গাছ বড় হয়েছে! একসাথে মনোযোগ দিয়েছ।"),
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 24.dp),
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        sync.deleteNode(roomCode, "focus")
                                        sync.deleteNode(roomCode, "ready")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                modifier = Modifier.padding(top = 24.dp),
                            ) {
                                Text(lang.text("Plant another", "আরেকটি লাগাও"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        else -> {
                            Box(
                                Modifier
                                    .size(190.dp)
                                    .padding(top = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    progress = progress,
                                    modifier = Modifier.size(190.dp),
                                    color = Color(0xFF7BC96F),
                                    trackColor = Color.White.copy(alpha = 0.12f),
                                    strokeWidth = 10.dp,
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        formatFocusTime(remainingMs),
                                        color = Color.White,
                                        fontSize = 42.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        lang.text("remaining", "remaining"),
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                            if (graceLeftSec != null) {
                                Text(
                                    lang.text(
                                        "Your partner left — the tree wilts in ${graceLeftSec}s. Ask them to come back!",
                                        "Your partner left — the tree wilts in ${graceLeftSec}s. Ask them to come back!",
                                    ),
                                    color = Color(0xFFFFD166),
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp),
                                )
                            }
                            Text(
                                lang.text("Stay focused — your tree is growing.", "মনোযোগ ধরে রাখো — তোমাদের গাছ বড় হচ্ছে।"),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                            OutlinedButton(
                                onClick = {
                                    if (!giveUpArmed) {
                                        giveUpArmed = true
                                    } else {
                                        giveUpArmed = false
                                        scope.launch {
                                            sync.patchNode(
                                                roomCode,
                                                "focus",
                                                JSONObject().put("dead", true).put("deadReason", "gaveup"),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.padding(top = 24.dp),
                            ) {
                                Text(
                                    if (giveUpArmed) {
                                        lang.text("Tap again — the tree will die", "Tap again — the tree will die")
                                    } else {
                                        lang.text("Give up", "হাল ছেড়ে দাও")
                                    },
                                    color = Color(0xFFFF8A8A),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Focus record (round 4): minutes + sessions per player, from the
 * `focusLog` node (`{<uid>: {<startMs>: {minutes, at}}}`). A player with
 * no finished session has no entry.
 */
internal fun focusLogTotals(log: JSONObject?): Map<String, Pair<Int, Int>> {
    if (log == null) return emptyMap()
    val out = mutableMapOf<String, Pair<Int, Int>>()
    val uids = log.keys()
    while (uids.hasNext()) {
        val uid = uids.next()
        val sessions = log.optJSONObject(uid) ?: continue
        var mins = 0
        var count = 0
        val starts = sessions.keys()
        while (starts.hasNext()) {
            val entry = sessions.optJSONObject(starts.next()) ?: continue
            mins += entry.optInt("minutes", 0)
            count++
        }
        if (count > 0) out[uid] = mins to count
    }
    return out
}

private fun stageFor(progress: Float): Int = when {
    progress < 0.12f -> 0
    progress < 0.30f -> 1
    progress < 0.55f -> 2
    progress < 0.80f -> 3
    else -> 4
}

private fun stageName(stage: Int): String = when (stage) {
    0 -> "Seed"
    1 -> "Sprout"
    2 -> "Sapling"
    3 -> "Young tree"
    else -> "Full tree"
}

private fun formatFocusTime(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0) / 1000).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

private fun isUidPresent(presence: JSONObject?, uid: String?, nowMs: Long): Boolean {
    if (uid == null || presence == null) return false
    if (!presence.has(uid)) return false
    val value = presence.opt(uid)
    if (value is Boolean) return value
    if (value is JSONObject) {
        val lastSeen = value.optLongOrNull("lastSeen") ?: return true
        return nowMs - lastSeen < GameSync.PRESENCE_STALE_MS
    }
    return false
}

private fun isPartnerPresent(presence: JSONObject?, myUid: String?, nowMs: Long): Boolean {
    if (presence == null) return false
    val keys = presence.keys()
    while (keys.hasNext()) {
        val uid = keys.next()
        if (uid != myUid && isUidPresent(presence, uid, nowMs)) return true
    }
    return false
}

@Composable
private fun PresencePill(label: String, present: Boolean) {
    Row(
        Modifier
            .background(
                if (present) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.03f),
                RoundedCornerShape(999.dp),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(
                    if (present) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.4f),
                    RoundedCornerShape(4.dp),
                ),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = if (present) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** The shared tree, drawn in 5 growth stages (plus a wilted state). */
@Composable
private fun TreeScene(stage: Int, wilted: Boolean, progress: Float) {
    Canvas(Modifier.size(200.dp, 190.dp)) {
        val cx = size.width / 2f
        val groundY = size.height - 14f
        // Sun + ground
        drawCircle(Color(0xFFFFD166).copy(alpha = 0.35f), radius = 9f, center = Offset(size.width - 38f, 34f))
        drawCircle(Color(0xFFFFD166).copy(alpha = 0.22f), radius = 16f, center = Offset(size.width - 38f, 34f))
        drawOval(
            Color(0xFF3D2C22),
            topLeft = Offset(cx - 56f, groundY - 7f),
            size = androidx.compose.ui.geometry.Size(112f, 14f),
        )
        if (wilted) {
            // Bare brown trunk, leaning, with fallen leaves.
            drawLine(
                Color(0xFF6B4A2F),
                Offset(cx, groundY),
                Offset(cx - 12f, groundY - 42f),
                strokeWidth = 12f,
            )
            drawLine(
                Color(0xFF6B4A2F),
                Offset(cx - 6f, groundY - 24f),
                Offset(cx - 24f, groundY - 36f),
                strokeWidth = 5f,
            )
            drawOval(
                Color(0xFF8B5E3C),
                topLeft = Offset(cx - 30f, groundY + 2f),
                size = androidx.compose.ui.geometry.Size(12f, 6f),
            )
            drawOval(
                Color(0xFFA67C52),
                topLeft = Offset(cx + 18f, groundY + 3f),
                size = androidx.compose.ui.geometry.Size(12f, 6f),
            )
            return@Canvas
        }
        val trunkTop = when (stage) {
            0 -> groundY - 8f
            1 -> groundY - 24f
            2 -> groundY - 42f
            3 -> groundY - 58f
            else -> groundY - 62f
        }
        val trunkColor = if (stage < 2) Color(0xFF5DBB63) else Color(0xFF8B5E3C)
        drawLine(trunkColor, Offset(cx, groundY), Offset(cx, trunkTop), strokeWidth = if (stage >= 3) 12f else 6f)
        val green = Color(0xFF5DBB63)
        val lightGreen = Color(0xFF7BC96F)
        val brightGreen = Color(0xFF8FD694)
        when (stage) {
            0 -> {
                // Seed: a sprout with one leaf.
                drawLine(
                    Color(0xFF7BC96F),
                    Offset(cx, groundY - 8f),
                    Offset(cx + 5f, groundY - 17f),
                    strokeWidth = 5f,
                )
                drawOval(
                    lightGreen,
                    topLeft = Offset(cx + 1f, groundY - 22f),
                    size = androidx.compose.ui.geometry.Size(10f, 6f),
                )
            }
            1 -> {
                drawOval(lightGreen, topLeft = Offset(cx - 12f, groundY - 32f), size = androidx.compose.ui.geometry.Size(16f, 9f))
                drawOval(brightGreen, topLeft = Offset(cx + 2f, groundY - 38f), size = androidx.compose.ui.geometry.Size(16f, 9f))
                drawCircle(Color(0xFFA9E5B0), radius = 4f, center = Offset(cx, groundY - 30f))
            }
            2 -> {
                drawOval(lightGreen, topLeft = Offset(cx - 18f, groundY - 48f), size = androidx.compose.ui.geometry.Size(18f, 11f))
                drawOval(brightGreen, topLeft = Offset(cx + 4f, groundY - 54f), size = androidx.compose.ui.geometry.Size(18f, 11f))
                drawOval(green, topLeft = Offset(cx - 8f, groundY - 60f), size = androidx.compose.ui.geometry.Size(16f, 10f))
            }
            3 -> {
                drawCircle(green, radius = 16f, center = Offset(cx - 18f, groundY - 62f))
                drawCircle(lightGreen, radius = 16f, center = Offset(cx + 18f, groundY - 62f))
                drawCircle(Color(0xFF6FCF7A), radius = 19f, center = Offset(cx, groundY - 76f))
                drawCircle(Color(0xFF4CAF50), radius = 15f, center = Offset(cx, groundY - 56f))
                drawCircle(Color(0xFFFFD166), radius = 2f, center = Offset(cx - 8f, groundY - 70f))
                drawCircle(Color(0xFFFFD166), radius = 2f, center = Offset(cx + 10f, groundY - 74f))
            }
            else -> {
                drawCircle(Color(0xFF4CAF50), radius = 20f, center = Offset(cx - 24f, groundY - 74f))
                drawCircle(green, radius = 20f, center = Offset(cx + 24f, groundY - 74f))
                drawCircle(Color(0xFF6FCF7A), radius = 24f, center = Offset(cx, groundY - 94f))
                drawCircle(lightGreen, radius = 20f, center = Offset(cx, groundY - 70f))
                drawCircle(brightGreen, radius = 14f, center = Offset(cx - 12f, groundY - 86f))
                drawCircle(brightGreen, radius = 14f, center = Offset(cx + 12f, groundY - 86f))
                drawCircle(Color(0xFFFFD166), radius = 2.5f, center = Offset(cx - 16f, groundY - 76f))
                drawCircle(Color(0xFFFFD166), radius = 2.5f, center = Offset(cx + 4f, groundY - 98f))
                drawCircle(Color(0xFFFFB2B9), radius = 2.5f, center = Offset(cx + 20f, groundY - 82f))
            }
        }
        // Fireflies
        drawCircle(Color(0xFFFFD166).copy(alpha = 0.6f), radius = 2.5f, center = Offset(cx - 42f, groundY - 56f))
        drawCircle(Color(0xFFFFD166).copy(alpha = 0.6f), radius = 2f, center = Offset(cx + 46f, groundY - 78f))
    }
}

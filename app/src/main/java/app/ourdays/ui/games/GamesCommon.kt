package app.ourdays.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ourdays.data.GameSync
import app.ourdays.data.optStringOrNull
import app.ourdays.data.optLongOrNull
import org.json.JSONObject
import ourdays.app.R

/** Dark game background, same as the web games (#0F0C20). */
val GameBg = Color(0xFF0F0C20)
val GameSurface = Color(0xFF17142B)
val GameSurface2 = Color(0xFF1E1938)
val GamePink = Color(0xFFFF4D8D)
val GameGold = Color(0xFFFFB703)

/** Top option card (wouldyourather.app red/pink) and bottom card (blue). */
val OptionGradientA = Brush.verticalGradient(listOf(Color(0xFFFF2E63), Color(0xFFFF6B35)))
val OptionGradientB = Brush.verticalGradient(listOf(Color(0xFF00B4DB), Color(0xFF2196F3)))

@Composable
fun rememberGameSync(): GameSync {
    val context = LocalContext.current
    return remember(context) { GameSync(context.applicationContext) }
}

/** "en" / "bn" toggle, like the web pages' language button (local only). */
class GameLangState {
    var lang by mutableStateOf("en")
        private set

    fun toggle() {
        lang = if (lang == "bn") "en" else "bn"
    }

    fun text(en: String, bn: String): String = if (lang == "bn") bn else en
}

@Composable
fun rememberGameLang(): GameLangState = remember { GameLangState() }

/** Back arrow + title + round label + language toggle, clear of the notch. */
@Composable
fun GameTopBar(
    title: String,
    roundLabel: String,
    lang: GameLangState,
    onBack: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                stringResource(R.string.back),
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            if (roundLabel.isNotBlank()) {
                Text(
                    roundLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
        TextButton(onClick = { lang.toggle() }) {
            Text(
                if (lang.lang == "bn") "English" else "বাংলা",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** Full-screen dark game scaffold with a thin progress bar. */
@Composable
fun GameScaffold(
    title: String,
    roundLabel: String,
    lang: GameLangState,
    onBack: () -> Unit,
    progress: Float? = null,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(GameBg)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GameTopBar(title, roundLabel, lang, onBack)
        if (progress != null) {
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                color = GamePink,
                trackColor = Color.White.copy(alpha = 0.12f),
            )
        }
        // The content gets the remaining height (weight), so a fillMaxSize
        // content column measures against the space below the top bar —
        // without this the reveal block / Next button would be pushed
        // off the bottom of the screen.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun GameLoading(text: String) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = GamePink)
        Spacer(Modifier.height(16.dp))
        Text(text, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
    }
}

@Composable
fun GameMessage(text: String, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
        ) { Text(stringResource(R.string.back)) }
    }
}

/**
 * One big pick card.
 *
 * SECRET-REVEAL RULE (enforced here, in one place): when [revealed] is
 * false the card shows ONLY the option text — no fill, no %, no highlight,
 * and both cards look identical. [isMyPick] only adds a neutral "picked"
 * outline plus the waiting line below; it never shows the partner's pick.
 * Percentages, fills and mine/theirs colours are rendered ONLY when
 * [revealed] is true, i.e. both picks exist in RTDB.
 */
@Composable
fun PickCard(
    text: String,
    gradient: Brush,
    letter: String,
    enabled: Boolean,
    revealed: Boolean,
    isMyPick: Boolean,
    pickPercent: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .background(
                if (!revealed && isMyPick) Color.White.copy(alpha = 0.18f) else Color.Transparent,
            ),
    ) {
        // Fill bar + % exist ONLY after the reveal.
        if (revealed && pickPercent != null) {
            Box(
                Modifier
                    .fillMaxWidth(pickPercent / 100f)
                    .height(168.dp)
                    .background(Color.White.copy(alpha = 0.22f)),
            )
        }
        androidx.compose.material3.TextButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 27.sp,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (revealed && pickPercent != null) {
                    Text(
                        "$pickPercent%",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * Send failure (round 4): every game write goes through a putNode whose
 * Boolean result used to be ignored — a tap that failed left the button
 * dead with no feedback, which is exactly the "games don't respond" bug.
 * Callers set their error flag on `false` and show this line; the tap
 * itself stays enabled, so tapping again retries the send.
 */
@Composable
fun SendErrorLine(lang: GameLangState) {
    Text(
        lang.text(
            "Couldn't send — check your connection, then tap again.",
            "পাঠানো যায়নি — সংযোগ দেখে আবার চাপো।",
        ),
        color = Color(0xFFFF8A8A),
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    )
}

/**
 * Live presence (round 6) — the `players` node never forgets, so it cannot
 * say whether the partner is here RIGHT NOW. Presence can: each phone
 * heartbeats its row (Focus pattern) and a heartbeat older than
 * [GameSync.PRESENCE_STALE_MS] counts as gone. Moved here from FocusScreen.
 */
internal fun isUidPresent(presence: JSONObject?, uid: String?, nowMs: Long): Boolean {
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

internal fun isPartnerPresent(presence: JSONObject?, myUid: String?, nowMs: Long): Boolean {
    if (presence == null) return false
    val keys = presence.keys()
    while (keys.hasNext()) {
        val uid = keys.next()
        if (uid != myUid && isUidPresent(presence, uid, nowMs)) return true
    }
    return false
}

/**
 * Marks this phone present in the room (Focus pattern): write the row once,
 * heartbeat it every 10 s, delete it when the screen closes. A detached
 * scope for the delete — the composition scope is cancelled on dispose.
 */
@Composable
fun PresenceHeartbeat(sync: GameSync, roomCode: String, active: Boolean) {
    LaunchedEffect(roomCode, active) {
        if (!active) return@LaunchedEffect
        val body = JSONObject()
            .put("present", true)
            .put("lastSeen", JSONObject().put(".sv", "timestamp"))
            .toString()
        sync.putNode(roomCode, "presence/${sync.uid}", body)
        while (isActive) {
            delay(10_000L)
            sync.putNode(roomCode, "presence/${sync.uid}", body)
        }
    }
    DisposableEffect(roomCode, active) {
        onDispose {
            val uid = sync.uid
            if (active && uid != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    sync.deleteNode(roomCode, "presence/$uid")
                }
            }
        }
    }
}

/**
 * "Play together or alone?" — partner-aware (round 6). When the partner is
 * here right now, Play together is the big button. When she is not, Play
 * alone is the big button and Play together becomes an invite + a wait.
 * The screen re-reads presence every poll, so it flips live when she joins.
 */
@Composable
fun ModeChoiceScreen(
    title: String,
    lang: GameLangState,
    partnerPresent: Boolean,
    roomCode: String,
    onBack: () -> Unit,
    onPlayTogether: () -> Unit,
    onPlayAlone: () -> Unit,
) {
    val context = LocalContext.current
    GameScaffold(title, "", lang, onBack) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                lang.text("Play together or alone?", "একসাথে নাকি একা খেলবে?"),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                lang.text(
                    "Together needs your partner in the same room. Alone plays right here, on this phone.",
                    "একসাথে খেলতে সঙ্গীকে একই রুমে থাকতে হবে। একা খেললে এই ফোনেই খেলা যাবে।",
                ),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            Text(
                if (partnerPresent) {
                    lang.text("● Your partner is here right now", "● তোমার সঙ্গী এখন এখানে আছে")
                } else {
                    lang.text("○ Your partner isn't here right now", "○ তোমার সঙ্গী এখন এখানে নেই")
                },
                color = if (partnerPresent) Color(0xFF81C784) else Color.White.copy(alpha = 0.6f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp),
            )
            if (partnerPresent) {
                Button(
                    onClick = onPlayTogether,
                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(lang.text("Play together", "একসাথে খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onPlayAlone,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(lang.text("Play alone", "একা খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            } else {
                Button(
                    onClick = onPlayAlone,
                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(lang.text("Play alone", "একা খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { shareGameInvite(context, roomCode, title, lang) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(lang.text("Invite partner", "সঙ্গীকে ডাকো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onPlayTogether) {
                    Text(lang.text("Wait for partner", "সঙ্গীর জন্য অপেক্ষা করো"), color = Color.White)
                }
            }
        }
    }
}

/** Shares an invite so the partner opens the same game on their phone. */
private fun shareGameInvite(context: android.content.Context, roomCode: String, title: String, lang: GameLangState) {
    val text = lang.text(
        "Play $title with me in Our Days! Open the game on your phone — same room ($roomCode).",
        "আমার সাথে Our Days-এ $title খেলো! তোমার ফোনে গেমটা খোলো — একই রুম ($roomCode)।",
    )
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
    context.startActivity(
        android.content.Intent.createChooser(send, title).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/**
 * The partner's pick from a polled `answers` node — the pick of any UID that
 * is not mine. The literal key "null" is ignored: an old build wrote answers
 * under "null" (its GameSync had never authenticated, so uid was null), and
 * that phantom pick must never count as the partner's.
 */
fun theirPickFromAnswers(answers: JSONObject?, myUid: String?): String? {
    if (answers == null) return null
    val uids = answers.keys()
    while (uids.hasNext()) {
        val u = uids.next()
        if (u != myUid && u != "null") return answers.optStringOrNull(u)
    }
    return null
}

/**
 * Waiting for the partner (round 4): the old screens showed only a bare
 * spinner here. Now the wait is named, and an Invite button shares the
 * room so the partner can open the same game on their phone.
 */
@Composable
fun GameWaitingForPartner(
    roomCode: String,
    title: String,
    lang: GameLangState,
    onBack: () -> Unit,
    /** Round 5: lets the wait end in solo play instead of a dead end. */
    onPlayAlone: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = GamePink)
        Spacer(Modifier.height(16.dp))
        Text(
            lang.text("Waiting for your partner to join…", "সঙ্গীর যোগ দেওয়ার অপেক্ষায়…"),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { shareGameInvite(context, roomCode, title, lang) },
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
        ) {
            Text(lang.text("Invite partner", "সঙ্গীকে ডাকো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        if (onPlayAlone != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onPlayAlone,
                modifier = Modifier.fillMaxWidth(0.7f),
            ) {
                Text(lang.text("Play alone instead", "একা খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.back), color = Color.White)
        }
    }
}

/** "You picked — waiting for your partner…" — the ONLY thing shown pre-reveal. */
@Composable
fun WaitingLine(text: String) {
    Text(
        text,
        color = Color(0xFFFFB2B9),
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
    )
}

/**
 * Waiting with a way out (round 5): after a pick, the partner may never
 * come — so the wait names the partner, offers an Invite, and lets the
 * player switch to solo play instead of sitting on a frozen screen.
 */
@Composable
fun WaitingActions(
    roomCode: String,
    title: String,
    lang: GameLangState,
    onPlayAlone: () -> Unit,
) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = { shareGameInvite(context, roomCode, title, lang) },
            modifier = Modifier.weight(1f),
        ) {
            Text(lang.text("Invite partner", "সঙ্গীকে ডাকো"), color = Color.White)
        }
        Button(
            onClick = onPlayAlone,
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
            modifier = Modifier.weight(1f),
        ) {
            Text(lang.text("Play alone instead", "একা খেলো"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * The reveal block — rendered ONLY when both picks exist (the caller gates
 * it on `revealed`). Shows match text, both picks by name, vote count and
 * the Next button. Nothing in here is reachable before the reveal.
 */
@Composable
fun RevealBlock(
    match: Boolean,
    lang: GameLangState,
    youLabel: String,
    youPick: String,
    partnerLabel: String,
    partnerPick: String,
    votesText: String,
    onNext: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (match) lang.text("💖 You match!", "💖 তোমরা মিলে গেলে!") else lang.text("Different picks — fun!", "আলাদা পছন্দ — মজা!"),
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            "$youLabel $youPick",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "$partnerLabel $partnerPick",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            votesText,
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
            modifier = Modifier.padding(top = 20.dp),
        ) {
            Text(lang.text("Next →", "পরেরটি →"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** End-of-game score screen (matches / points), with Play again. */
@Composable
fun GameDoneScreen(
    scoreText: String,
    onPlayAgain: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🎉", fontSize = 44.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            scoreText,
            color = GameGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onPlayAgain,
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
        ) { Text(stringResource(R.string.game_play_again), fontSize = 18.sp) }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.game_back_to_games), color = Color.White)
        }
    }
}

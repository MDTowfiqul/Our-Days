package app.ourdays.ui.games

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ourdays.data.optLongOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import ourdays.app.R

/**
 * Two Truths and a Lie, native.
 *
 * RTDB node (same as docs/games/two-truths/index.html):
 *   rooms/<roomCode>/tt = {round, "<round>": {"statements": [s1, s2, s3],
 *                           "lie": Int, "guess": Int}}
 *   rooms/<roomCode>/players (sorted UIDs; round r is told by players[(r-1) % 2]).
 * 6 rounds, 3 each as storyteller. The guesser scores +1 per correct spot.
 *
 * SECRET REVEAL: the lie index travels inside the shared `tt/<round>` node
 * (the web protocol requires it — the node is one object), but it is NEVER
 * rendered until `lie != null && guess != null`, both read from the polled
 * node. The guess buttons show no lie/wrong marks before that gate, and the
 * storyteller's "this is the lie" pick is visible only on their own phone.
 */
@Composable
fun TwoTruthsScreen(roomCode: String, onBack: () -> Unit) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var node by remember { mutableStateOf<JSONObject?>(null) }
    var players by remember { mutableStateOf<List<String>>(emptyList()) }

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
        while (isActive) {
            sync.getNode(roomCode, "tt")?.let { node = it }
            players = sync.players(roomCode)
            delay(2000L)
        }
    }

    val rounds = 6
    val round = node?.optInt("round", 1) ?: 1

    when (joinState) {
        JoinState.LOADING -> GameScaffold(
            stringResource(R.string.game_tt), "", lang, onBack,
        ) { GameLoading(stringResource(R.string.game_joining)) }
        JoinState.ERROR -> GameScaffold(
            stringResource(R.string.game_tt), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_join_failed), onBack) }
        JoinState.FULL -> GameScaffold(
            stringResource(R.string.game_tt), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_room_full), onBack) }
        JoinState.JOINED -> {
            if (players.size < 2) {
                GameScaffold(stringResource(R.string.game_tt), "", lang, onBack) {
                    GameWaitingForPartner(roomCode, stringResource(R.string.game_tt), lang, onBack)
                }
            } else if (round > rounds) {
                val pts = ttScores(node, players)
                val myUid = sync.uid
                val other = players.firstOrNull { it != myUid }
                val mine = pts[myUid] ?: 0
                val theirs = pts[other] ?: 0
                val winner = when {
                    mine == theirs -> lang.text("It's a tie! 🤝", "ড্র হয়েছে! 🤝")
                    mine > theirs -> lang.text("You win! 🏆", "তুমি জিতেছ! 🏆")
                    else -> lang.text("Your partner wins! 🏆", "তোমার সঙ্গী জিতেছে! 🏆")
                }
                GameScaffold(stringResource(R.string.game_tt), "", lang, onBack) {
                    GameDoneScreen(
                        scoreText = lang.text("You: $mine  ·  Partner: $theirs", "তুমি: $mine  ·  সঙ্গী: $theirs") + "\n$winner",
                        onPlayAgain = {
                            scope.launch {
                                sync.putNode(roomCode, "tt", JSONObject().put("round", 1).toString())
                            }
                        },
                        onBack = onBack,
                    )
                }
            } else {
                val tellerUid = players[(round - 1) % 2]
                val iAmTeller = tellerUid == sync.uid
                val roundNode = node?.optJSONObject(round.toString())
                val statements = roundNode?.optJSONArray("statements")?.let { arr ->
                    (0 until arr.length()).map { arr.optString(it) }
                }
                val lie = roundNode?.optLongOrNull("lie")?.toInt()
                val guess = roundNode?.optLongOrNull("guess")?.toInt()
                // THE render gate: the lie is marked only after the guess lands.
                val revealed = lie != null && guess != null
                var sendError by remember(round) { mutableStateOf(false) }

                GameScaffold(
                    stringResource(R.string.game_tt),
                    "${lang.text("Round ", "রাউন্ড ")} $round / $rounds",
                    lang,
                    onBack,
                    progress = (round - 1).toFloat() / rounds,
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(top = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (iAmTeller) {
                            if (statements == null) {
                                TellerWrite(
                                    round = round,
                                    lang = lang,
                                    sendError = sendError,
                                    onSend = { vals, liePick ->
                                        sendError = false
                                        scope.launch {
                                            val body = JSONObject()
                                                .put("statements", JSONArray(vals))
                                                .put("lie", liePick)
                                            val ok = sync.putNode(roomCode, "tt/$round", body.toString())
                                            if (!ok) sendError = true
                                        }
                                    },
                                )
                            } else {
                                Text(
                                    lang.text("Waiting for your partner to spot the lie…", "সঙ্গী মিথ্যাটা খুঁজছে…"),
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 17.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 32.dp),
                                )
                                if (revealed) {
                                    TtReveal(
                                        lang = lang,
                                        statements = statements,
                                        lie = lie!!,
                                        guess = guess!!,
                                        round = round,
                                        roomCode = roomCode,
                                    )
                                }
                            }
                        } else {
                            if (statements == null) {
                                Text(
                                    lang.text("Your partner's turn — get ready to spot the lie.", "তোমার সঙ্গীর পালা — মিথ্যাটা ধরার জন্য তৈরি থাকো।"),
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 17.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 32.dp),
                                )
                            } else {
                                Text(
                                    lang.text("Which one is the lie?", "কোনটা মিথ্যা?"),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                                )
                                statements.forEachIndexed { i, s ->
                                    val bg = when {
                                        revealed && i == lie && i == guess -> Color(0xFF2E7D32)
                                        revealed && i == lie -> Color(0xFF8D6E00)
                                        revealed && i == guess -> Color(0xFF6D1B2E)
                                        else -> GameSurface2
                                    }
                                    val border = if (!revealed && guess == i) GamePink else Color.Transparent
                                    Button(
                                        onClick = {
                                            sendError = false
                                            scope.launch {
                                                val ok = sync.putNode(roomCode, "tt/$round/guess", i.toString())
                                                if (!ok) sendError = true
                                            }
                                        },
                                        enabled = guess == null,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = bg,
                                            disabledContainerColor = bg,
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp)
                                            .border(2.dp, border, RoundedCornerShape(16.dp)),
                                    ) {
                                        Text(
                                            s,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        )
                                    }
                                }
                                if (sendError) SendErrorLine(lang)
                                if (guess != null && !revealed) {
                                    WaitingLine(lang.text("You guessed — waiting for the reveal…", "তুমি অনুমান করেছ — ফলাফলের অপেক্ষায়…"))
                                }
                                if (revealed) {
                                    TtReveal(
                                        lang = lang,
                                        statements = statements,
                                        lie = lie!!,
                                        guess = guess!!,
                                        round = round,
                                        roomCode = roomCode,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TellerWrite(round: Int, lang: GameLangState, sendError: Boolean = false, onSend: (List<String>, Int) -> Unit) {
    val drafts = remember(round) { mutableStateListOf("", "", "") }
    var liePick by remember(round) { mutableIntStateOf(-1) }
    Text(
        lang.text("Your turn — write two truths and a lie.", "তোমার পালা — দুটি সত্য আর একটি মিথ্যা লেখো।"),
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(bottom = 16.dp),
    )
    drafts.forEachIndexed { i, draft ->
        OutlinedTextField(
            value = draft,
            onValueChange = { drafts[i] = it },
            label = { Text(lang.text("Statement ${i + 1}", "বাক্য ${i + 1}"), color = Color.White.copy(alpha = 0.6f)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = GamePink,
                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                cursorColor = GamePink,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
        )
        TextButton(onClick = { liePick = i }) {
            Text(
                if (liePick == i) lang.text("★ This is the lie", "★ এটাই মিথ্যা") else lang.text("This is the lie", "এটাই মিথ্যা"),
                color = if (liePick == i) GameGold else Color.White.copy(alpha = 0.7f),
                fontWeight = if (liePick == i) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = { onSend(drafts.toList(), liePick) },
        enabled = drafts.all { it.isNotBlank() } && liePick >= 0,
        colors = ButtonDefaults.buttonColors(containerColor = GamePink),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(lang.text("Send", "পাঠাও"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
    if (sendError) SendErrorLine(lang)
}

@Composable
private fun TtReveal(
    lang: GameLangState,
    statements: List<String>,
    lie: Int,
    guess: Int,
    round: Int,
    roomCode: String,
) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    var sendError by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (lie == guess) {
                lang.text("🎉 You spotted the lie! +1 point", "🎉 তুমি মিথ্যাটা ধরেছ! +১ পয়েন্ট")
            } else {
                lang.text("Not quite — the lie was #${lie + 1}.", "হয়নি — মিথ্যাটা ছিল #${lie + 1}।")
            },
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            lang.text("The lie was: ", "মিথ্যাটা ছিল: ") + statements[lie],
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(
            onClick = {
                scope.launch {
                    val ok = sync.putNode(roomCode, "tt/round", (round + 1).toString())
                    if (!ok) sendError = true
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
            modifier = Modifier.padding(top = 20.dp),
        ) {
            Text(lang.text("Next →", "পরেরটি →"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        if (sendError) SendErrorLine(lang)
    }
}

private fun ttScores(node: JSONObject?, players: List<String>): Map<String, Int> {
    val pts = mutableMapOf<String, Int>()
    if (node == null) return pts
    val keys = node.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "round") continue
        val roundNode = node.optJSONObject(key) ?: continue
        val lie = roundNode.optLongOrNull("lie") ?: continue
        val guess = roundNode.optLongOrNull("guess") ?: continue
        val r = key.toIntOrNull() ?: continue
        if (players.size < 2) continue
        val teller = players[(r - 1) % 2]
        val guesser = players.firstOrNull { it != teller } ?: continue
        if (lie == guess) pts[guesser] = (pts[guesser] ?: 0) + 1
    }
    return pts
}

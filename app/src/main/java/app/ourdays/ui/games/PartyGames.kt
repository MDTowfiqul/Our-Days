package app.ourdays.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import app.ourdays.data.GameQuestions
import app.ourdays.data.GameSync
import app.ourdays.data.optStringOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import ourdays.app.R

/**
 * Never Have I Ever + This or That, native, sharing one screen.
 *
 * RTDB nodes (same as the web pages):
 *   rooms/<roomCode>/nhie = {round, "<round>": {"answers": {<uid>: "have"|"never"}}}
 *   rooms/<code>/tot  = {round, "<round>": {"answers": {<uid>: "a"|"b"}}}
 *
 * The prompt/pair order is the seeded shuffle from the web pages
 * (GameQuestions.seededShuffle, seeds "<room>-nhie" / "<room>-tot"), so
 * both phones show the same prompt on the same round.
 *
 * SECRET REVEAL: identical invariant to Would You Rather — `myPick` /
 * `theirPick` come only from the polled node, `revealed` needs both, and
 * % / match / names render only inside `if (revealed)`.
 */
@Composable
fun NeverHaveIEverScreen(roomCode: String, onBack: () -> Unit) {
    val prompts = remember(roomCode) {
        GameQuestions.seededShuffle(GameQuestions.nhiePrompts, "$roomCode-nhie", 10)
    }
    // Resolved here, in @Composable scope: displayFor is a plain
    // (String, Int) -> String lambda, so it cannot call stringResource itself.
    val haveText = stringResource(R.string.game_nhie_have)
    val neverText = stringResource(R.string.game_nhie_never)
    SyncPickGame(
        roomCode = roomCode,
        nodeName = "nhie",
        title = stringResource(R.string.game_nhie),
        rounds = 10,
        promptText = stringResource(R.string.game_nhie_prompt),
        promptForRound = { round -> prompts[round - 1] },
        optionAText = stringResource(R.string.game_nhie_have),
        optionBText = stringResource(R.string.game_nhie_never),
        optionAValue = "have",
        optionBValue = "never",
        displayFor = { value, _ ->
            if (value == "have") haveText else neverText
        },
        doneText = { matches, played ->
            "You matched on $matches of $played confessions!"
        },
        onBack = onBack,
    )
}

@Composable
fun ThisOrThatScreen(roomCode: String, onBack: () -> Unit) {
    val pairs = remember(roomCode) {
        GameQuestions.seededShuffle(GameQuestions.totPairs, "$roomCode-tot", 10)
    }
    SyncPickGame(
        roomCode = roomCode,
        nodeName = "tot",
        title = stringResource(R.string.game_tot),
        rounds = 10,
        promptText = stringResource(R.string.game_tot_prompt),
        promptForRound = { _ -> "" },
        optionAText = "",
        optionBText = "",
        optionAValue = "a",
        optionBValue = "b",
        displayFor = { value, round ->
            val pair = pairs[round - 1]
            if (value == "a") pair.first else pair.second
        },
        doneText = { matches, played ->
            "You matched on $matches of $played picks!"
        },
        onBack = onBack,
        pairForRound = { round -> pairs[round - 1] },
    )
}

@Composable
private fun SyncPickGame(
    roomCode: String,
    nodeName: String,
    title: String,
    rounds: Int,
    promptText: String,
    promptForRound: (Int) -> String,
    optionAText: String,
    optionBText: String,
    optionAValue: String,
    optionBValue: String,
    displayFor: (String, Int) -> String,
    doneText: (Int, Int) -> String,
    onBack: () -> Unit,
    pairForRound: ((Int) -> Pair<String, String>)? = null,
) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var node by remember { mutableStateOf<JSONObject?>(null) }
    // Solo mode (round 4): play alone on this phone, no partner needed.
    var solo by remember { mutableStateOf(false) }
    var soloRound by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    var modeChosen by remember { mutableStateOf(false) }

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
            sync.getNode(roomCode, nodeName)?.let { node = it }
            delay(2000L)
        }
    }

    val round = if (solo) soloRound else node?.optInt("round", 1) ?: 1

    when (joinState) {
        JoinState.LOADING -> GameScaffold(title, "", lang, onBack) {
            GameLoading(stringResource(R.string.game_joining))
        }
        JoinState.ERROR -> GameScaffold(title, "", lang, onBack) {
            GameMessage(stringResource(R.string.game_join_failed), onBack)
        }
        JoinState.FULL -> GameScaffold(title, "", lang, onBack) {
            GameMessage(stringResource(R.string.game_room_full), onBack)
        }
        JoinState.JOINED -> {
            if (!modeChosen) {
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
                            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                        )
                        Button(
                            onClick = { modeChosen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(lang.text("Play together", "একসাথে খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { solo = true; modeChosen = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(lang.text("Play alone", "একা খেলো"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            } else if (round > rounds) {
                val score = if (solo) 0 to 0 else countPickMatches(node)
                GameScaffold(title, "", lang, onBack) {
                    GameDoneScreen(
                        scoreText = if (solo) {
                            lang.text(
                                "You played all $rounds rounds!",
                                "তুমি সব $rounds রাউন্ড খেলেছ!",
                            )
                        } else {
                            doneText(score.first, score.second)
                        },
                        onPlayAgain = {
                            if (solo) {
                                soloRound = 1
                            } else {
                                scope.launch {
                                    sync.putNode(roomCode, nodeName, JSONObject().put("round", 1).toString())
                                }
                            }
                        },
                        onBack = onBack,
                    )
                }
            } else {
                val pair = pairForRound?.invoke(round)
                val textA = pair?.first ?: optionAText
                val textB = pair?.second ?: optionBText
                val prompt = promptForRound(round)
                SyncPickRound(
                    sync = sync,
                    roomCode = roomCode,
                    nodeName = nodeName,
                    title = title,
                    round = round,
                    total = rounds,
                    promptText = promptText,
                    prompt = prompt,
                    textA = textA,
                    textB = textB,
                    valueA = optionAValue,
                    valueB = optionBValue,
                    displayFor = { value -> displayFor(value, round) },
                    node = if (solo) null else node,
                    lang = lang,
                    onBack = onBack,
                    solo = solo,
                    onSoloNext = { soloRound++ },
                    // Round 5: waiting for a partner who never comes must
                    // not be a dead end — switch to solo on this round.
                    onPlayAlone = { soloRound = round; solo = true },
                )
            }
        }
    }
}

private fun countPickMatches(node: JSONObject?): Pair<Int, Int> {
    var matches = 0
    var played = 0
    if (node == null) return 0 to 0
    val keys = node.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "round") continue
        val answers = node.optJSONObject(key)?.optJSONObject("answers") ?: continue
        val values = mutableListOf<String>()
        val uids = answers.keys()
        // The literal "null" key is a stale write from the old bug — never a player.
        while (uids.hasNext()) { val u = uids.next(); if (u != "null") values.add(answers.optString(u)) }
        if (values.size >= 2) {
            played++
            if (values[0] == values[1]) matches++
        }
    }
    return matches to played
}

@Composable
private fun SyncPickRound(
    /** Round 5: the parent's already-authenticated sync — see WouldYouRatherPlay. */
    sync: GameSync,
    roomCode: String,
    nodeName: String,
    title: String,
    round: Int,
    total: Int,
    promptText: String,
    prompt: String,
    textA: String,
    textB: String,
    valueA: String,
    valueB: String,
    displayFor: (String) -> String,
    node: JSONObject?,
    lang: GameLangState,
    onBack: () -> Unit,
    solo: Boolean = false,
    onSoloNext: () -> Unit = {},
    onPlayAlone: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var pickSent by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf(false) }
    // Solo mode: the pick stays on this phone and reveals at once.
    var soloPick by remember(round) { mutableStateOf<String?>(null) }
    LaunchedEffect(round) { pickSent = false }

    // Picks come ONLY from the polled RTDB node — never from local tap state.
    // (Solo mode is the exception: there is no partner, so the local pick
    // is the whole game.)
    val answers = node?.optJSONObject(round.toString())?.optJSONObject("answers")
    val myUid = sync.uid
    val myPick: String? = if (solo) soloPick else if (myUid != null) answers?.optStringOrNull(myUid) else null
    val theirPick: String? = if (solo) null else theirPickFromAnswers(answers, myUid)
    // THE render gate: nothing of the partner's pick is shown until both exist.
    // Solo: the reveal happens on my own pick.
    val revealed = if (solo) myPick != null else myPick != null && theirPick != null
    val picksA = if (solo) {
        if (myPick == valueA) 1 else 0
    } else {
        (if (myPick == valueA) 1 else 0) + (if (theirPick == valueA) 1 else 0)
    }
    val pctA = if (revealed) (if (solo) picksA * 100 else picksA * 50) else null
    val pctB = if (revealed) (if (solo) (1 - picksA) * 100 else (2 - picksA) * 50) else null

    GameScaffold(
        title,
        "${lang.text("Round ", "রাউন্ড ")} $round / $total",
        lang,
        onBack,
        progress = (round - 1).toFloat() / total,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (promptText.isNotBlank()) {
                Text(
                    promptText,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            if (prompt.isNotBlank()) {
                Text(
                    prompt,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            PickCard(
                text = textA,
                gradient = OptionGradientA,
                letter = "A",
                enabled = if (solo) soloPick == null else myPick == null && !pickSent,
                revealed = revealed,
                isMyPick = myPick == valueA,
                pickPercent = pctA,
                onClick = {
                    if (solo) {
                        soloPick = valueA
                    } else if (myUid == null) {
                        // No uid yet — never write under the literal key "null".
                        sendError = true
                    } else {
                        pickSent = true
                        sendError = false
                        scope.launch {
                            val ok = sync.putNode(roomCode, "$nodeName/$round/answers/$myUid", "\"$valueA\"")
                            if (!ok) { pickSent = false; sendError = true }
                        }
                    }
                },
            )
            Text(
                "— ${lang.text("or", "বা")} —",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            PickCard(
                text = textB,
                gradient = OptionGradientB,
                letter = "B",
                enabled = if (solo) soloPick == null else myPick == null && !pickSent,
                revealed = revealed,
                isMyPick = myPick == valueB,
                pickPercent = pctB,
                onClick = {
                    if (solo) {
                        soloPick = valueB
                    } else if (myUid == null) {
                        sendError = true
                    } else {
                        pickSent = true
                        sendError = false
                        scope.launch {
                            val ok = sync.putNode(roomCode, "$nodeName/$round/answers/$myUid", "\"$valueB\"")
                            if (!ok) { pickSent = false; sendError = true }
                        }
                    }
                },
            )
            if (sendError) SendErrorLine(lang)
            if (myPick != null && !revealed && !solo) {
                WaitingLine(lang.text("You answered — waiting for your partner…", "তুমি উত্তর দিয়েছ — সঙ্গীর উত্তরের অপেক্ষায়…"))
                WaitingActions(roomCode, title, lang, onPlayAlone)
            }
            if (revealed && solo) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "${lang.text("You picked: ", "তুমি বেছে নিয়েছ: ")}${displayFor(myPick!!)}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                    Button(
                        onClick = onSoloNext,
                        colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                        modifier = Modifier.padding(top = 20.dp),
                    ) {
                        Text(lang.text("Next →", "পরেরটি →"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (revealed && !solo) {
                RevealBlock(
                    match = myPick == theirPick,
                    lang = lang,
                    youLabel = lang.text("You: ", "তুমি: "),
                    youPick = displayFor(myPick!!),
                    partnerLabel = lang.text("Partner: ", "সঙ্গী: "),
                    partnerPick = displayFor(theirPick!!),
                    votesText = stringResource(R.string.game_votes_two),
                    onNext = {
                        scope.launch {
                            val ok = sync.putNode(roomCode, "$nodeName/round", (round + 1).toString())
                            if (!ok) sendError = true
                        }
                    },
                )
            }
        }
    }
}

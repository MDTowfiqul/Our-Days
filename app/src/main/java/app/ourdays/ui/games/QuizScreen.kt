package app.ourdays.ui.games

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import app.ourdays.data.optLongOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import ourdays.app.R

/**
 * "How well do you know me?", native.
 *
 * RTDB node (same as docs/games/quiz/index.html):
 *   rooms/<roomCode>/quiz = {round, "<round>": {"answer": Int, "guess": Int}}
 *   rooms/<roomCode>/players = {<uid>: {joinedAt}} (sorted UIDs decide who
 *   each round is about: round r is about players[(r-1) % 2]).
 * The "about" person taps their true answer; the partner guesses it.
 * No fixed right answer exists in the data — the about-person's pick IS
 * the right answer for that round.
 *
 * SECRET REVEAL: `answer` / `guess` come only from the polled node, and
 * the right-answer (green) / wrong-guess (amber) marks, the result text
 * and the both-answers lines render ONLY when both are non-null. Before
 * that, the tapper sees only their own pick as a neutral outline + the
 * waiting line — the partner's pick is never shown early.
 */
@Composable
fun QuizScreen(roomCode: String, onBack: () -> Unit) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var node by remember { mutableStateOf<JSONObject?>(null) }
    var players by remember { mutableStateOf<List<String>>(emptyList()) }
    // Solo mode (round 5): play alone on this phone, no partner needed.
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
            sync.getNode(roomCode, "quiz")?.let { node = it }
            players = sync.players(roomCode)
            delay(2000L)
        }
    }

    val rounds = 10
    val round = if (solo) soloRound else node?.optInt("round", 1) ?: 1

    when (joinState) {
        JoinState.LOADING -> GameScaffold(
            stringResource(R.string.game_quiz), "", lang, onBack,
        ) { GameLoading(stringResource(R.string.game_joining)) }
        JoinState.ERROR -> GameScaffold(
            stringResource(R.string.game_quiz), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_join_failed), onBack) }
        JoinState.FULL -> GameScaffold(
            stringResource(R.string.game_quiz), "", lang, onBack,
        ) { GameMessage(stringResource(R.string.game_room_full), onBack) }
        JoinState.JOINED -> {
            if (!modeChosen) {
                GameScaffold(stringResource(R.string.game_quiz), "", lang, onBack) {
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
            } else if (solo && soloRound > rounds) {
                GameScaffold(stringResource(R.string.game_quiz), "", lang, onBack) {
                    GameDoneScreen(
                        scoreText = lang.text(
                            "You answered all $rounds questions!",
                            "তুমি সব ${rounds}টি প্রশ্নের উত্তর দিয়েছ!",
                        ),
                        onPlayAgain = { soloRound = 1 },
                        onBack = onBack,
                    )
                }
            } else if (!solo && players.size < 2) {
                GameScaffold(
                    stringResource(R.string.game_quiz),
                    "",
                    lang,
                    onBack,
                ) {
                    GameWaitingForPartner(
                        roomCode,
                        stringResource(R.string.game_quiz),
                        lang,
                        onBack,
                        onPlayAlone = { solo = true; modeChosen = true },
                    )
                }
            } else if (round > rounds) {
                val pts = quizScores(node, players)
                val myUid = sync.uid
                val other = players.firstOrNull { it != myUid }
                val mine = pts[myUid] ?: 0
                val theirs = pts[other] ?: 0
                val winner = when {
                    mine == theirs -> lang.text("It's a tie! 🤝", "ড্র হয়েছে! 🤝")
                    mine > theirs -> lang.text("You win! 🏆", "তুমি জিতেছ! 🏆")
                    else -> lang.text("Your partner wins! 🏆", "তোমার সঙ্গী জিতেছে! 🏆")
                }
                GameScaffold(stringResource(R.string.game_quiz), "", lang, onBack) {
                    GameDoneScreen(
                        scoreText = lang.text("You: $mine  ·  Partner: $theirs", "তুমি: $mine  ·  সঙ্গী: $theirs") + "\n$winner",
                        onPlayAgain = {
                            scope.launch {
                                sync.putNode(roomCode, "quiz", JSONObject().put("round", 1).toString())
                            }
                        },
                        onBack = onBack,
                    )
                }
            } else {
                val question = GameQuestions.quizQuestions[round - 1]
                // Solo: there is no partner and no node — every round is
                // just "pick your answer" on this phone.
                val aboutUid = if (solo) sync.uid else players.getOrNull((round - 1) % 2)
                val iAmAbout = solo || aboutUid == sync.uid
                val roundNode = if (solo) null else node?.optJSONObject(round.toString())
                val answer = roundNode?.optLongOrNull("answer")?.toInt()
                val guess = roundNode?.optLongOrNull("guess")?.toInt()
                var soloPick by remember(round) { mutableStateOf<Int?>(null) }
                // THE render gate: both values must exist before anything is revealed.
                // Solo: the reveal happens on my own pick.
                val revealed = if (solo) soloPick != null else answer != null && guess != null
                val myPick = if (solo) soloPick else if (iAmAbout) answer else guess
                var pickSent by remember(round) { mutableStateOf(false) }
                var sendError by remember(round) { mutableStateOf(false) }
                val dataQ = lang.text(question.enQ, question.bnQ)
                val options = if (lang.lang == "bn") question.bnOptions else question.enOptions

                GameScaffold(
                    stringResource(R.string.game_quiz),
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
                        Text(
                            if (iAmAbout) {
                                lang.text(
                                    "This one is about you — tap your true answer.",
                                    "এটা তোমার সম্পর্কে — তোমার আসল উত্তরটি চাপো।",
                                )
                            } else {
                                lang.text(
                                    "This one is about your partner — guess their answer.",
                                    "এটা তোমার সঙ্গীর সম্পর্কে — তাদের উত্তর অনুমান করো।",
                                )
                            },
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            dataQ,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 16.dp, bottom = 20.dp),
                        )
                        options.forEachIndexed { i, opt ->
                            val isMine = myPick == i
                            // Pre-reveal: only my own pick gets a neutral outline.
                            // Post-reveal: the true answer goes green, a wrong guess amber.
                            val bg = when {
                                revealed && i == answer -> Color(0xFF2E7D32)
                                revealed && i == guess -> Color(0xFF8D6E00)
                                else -> GameSurface2
                            }
                            val border = if (!revealed && isMine) GamePink else Color.Transparent
                            Button(
                                onClick = {
                                    if (solo) {
                                        soloPick = i
                                    } else {
                                        pickSent = true
                                        sendError = false
                                        scope.launch {
                                            val field = if (iAmAbout) "answer" else "guess"
                                            val ok = sync.putNode(roomCode, "quiz/$round/$field", i.toString())
                                            if (!ok) { pickSent = false; sendError = true }
                                        }
                                    }
                                },
                                enabled = myPick == null && !pickSent,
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
                                    opt,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = if (isMine) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                )
                            }
                        }
                        if (sendError) SendErrorLine(lang)
                        if (myPick != null && !revealed && !solo) {
                            WaitingLine(
                                lang.text(
                                    "Waiting for the other answer…",
                                    "অন্য উত্তরের অপেক্ষায়…",
                                ),
                            )
                            WaitingActions(roomCode, stringResource(R.string.game_quiz), lang) { solo = true }
                        }
                        if (revealed && solo) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    "${lang.text("You picked: ", "তুমি বেছে নিয়েছ: ")}${options[myPick!!]}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 17.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 20.dp),
                                )
                                Button(
                                    onClick = { soloRound++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                    modifier = Modifier.padding(top = 20.dp),
                                ) {
                                    Text(lang.text("Next →", "পরেরটি →"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (revealed && !solo) {
                            val correct = answer == guess
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    if (correct) {
                                        lang.text("✅ Correct! +1 point", "✅ ঠিক! +১ পয়েন্ট")
                                    } else {
                                        lang.text("Not quite this time!", "এবার হয়নি!")
                                    },
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 20.dp),
                                )
                                Text(
                                    (if (iAmAbout) lang.text("Your answer: ", "তোমার উত্তর: ") else lang.text("Partner's answer: ", "সঙ্গীর উত্তর: ")) +
                                        options[answer!!],
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                Text(
                                    (if (iAmAbout) lang.text("Partner guessed: ", "সঙ্গী অনুমান করেছে: ") else lang.text("You guessed: ", "তুমি অনুমান করেছ: ")) +
                                        options[guess!!],
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val ok = sync.putNode(roomCode, "quiz/round", (round + 1).toString())
                                            if (!ok) sendError = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                                    modifier = Modifier.padding(top = 20.dp),
                                ) {
                                    Text(lang.text("Next →", "পরেরটি →"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun quizScores(node: JSONObject?, players: List<String>): Map<String, Int> {
    val pts = mutableMapOf<String, Int>()
    if (node == null) return pts
    val keys = node.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "round") continue
        val roundNode = node.optJSONObject(key) ?: continue
        val answer = roundNode.optLongOrNull("answer") ?: continue
        val guess = roundNode.optLongOrNull("guess") ?: continue
        val r = key.toIntOrNull() ?: continue
        if (players.size < 2) continue
        val about = players[(r - 1) % 2]
        val guesser = players.firstOrNull { it != about } ?: continue
        if (answer == guess) pts[guesser] = (pts[guesser] ?: 0) + 1
    }
    return pts
}

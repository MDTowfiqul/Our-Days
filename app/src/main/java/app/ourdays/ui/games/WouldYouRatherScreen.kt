package app.ourdays.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import app.ourdays.data.optStringOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import ourdays.app.R
import kotlin.random.Random

/**
 * Would You Rather, native.
 *
 * RTDB node (same as the web page docs/games/would-you-rather/index.html):
 *   rooms/<roomCode>/wyr = {round, genre, "<round>": {"answers": {<uid>: "a"|"b"}}}
 *
 * SECRET-REVEAL INVARIANT — by construction, in [WouldYouRatherPlay]:
 *  - `myPick` and `theirPick` are read ONLY from the polled RTDB node
 *    (never from a local tap variable).
 *  - `revealed = myPick != null && theirPick != null`.
 *  - The % numbers, the fill bars, the match text and the You/Partner lines
 *    are rendered ONLY inside `if (revealed)` (see [PickCard] and
 *    [RevealBlock] in GamesCommon.kt). Before that, both cards show only
 *    their option text and look identical.
 *  - A local tap only writes to RTDB and sets `pickSent` (which merely
 *    disables the buttons); it renders nothing about the partner.
 */
@Composable
fun WouldYouRatherScreen(roomCode: String, onBack: () -> Unit) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    val lang = rememberGameLang()
    var joinState by remember { mutableStateOf(JoinState.LOADING) }
    var node by remember { mutableStateOf<JSONObject?>(null) }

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
            sync.getNode(roomCode, "wyr")?.let { node = it }
            delay(2000L)
        }
    }

    val genreId = node?.optStringOrNull("genre")
    val genre = GameQuestions.wyrGenres.firstOrNull { it.id == genreId }
    val round = node?.optInt("round", 1) ?: 1

    when (joinState) {
        JoinState.LOADING -> GameScaffold(
            stringResource(R.string.game_wyr),
            "",
            lang,
            onBack,
        ) { GameLoading(stringResource(R.string.game_joining)) }
        JoinState.ERROR -> GameScaffold(
            stringResource(R.string.game_wyr),
            "",
            lang,
            onBack,
        ) { GameMessage(stringResource(R.string.game_join_failed), onBack) }
        JoinState.FULL -> GameScaffold(
            stringResource(R.string.game_wyr),
            "",
            lang,
            onBack,
        ) { GameMessage(stringResource(R.string.game_room_full), onBack) }
        JoinState.JOINED -> {
            if (genre == null) {
                WouldYouRatherGenres(lang, onBack) { picked ->
                    scope.launch {
                        sync.putNode(
                            roomCode,
                            "wyr",
                            JSONObject().put("round", 1).put("genre", picked).toString(),
                        )
                    }
                }
            } else if (round > genre.questions.size) {
                val score = countWyrMatches(node)
                GameScaffold(
                    stringResource(R.string.game_wyr),
                    "",
                    lang,
                    onBack,
                ) {
                    GameDoneScreen(
                        scoreText = lang.text(
                            "You matched on ${score.first} of ${score.second} questions!",
                            "তোমরা ${score.second}টি প্রশ্নের মধ্যে ${score.first}টিতে মিলেছ!",
                        ),
                        onPlayAgain = {
                            scope.launch {
                                sync.putNode(roomCode, "wyr", JSONObject().put("round", 1).toString())
                            }
                        },
                        onBack = onBack,
                    )
                }
            } else {
                WouldYouRatherPlay(
                    roomCode = roomCode,
                    genreId = genre.id,
                    genreName = lang.text(genre.nameEn, genre.nameEn),
                    round = round,
                    total = genre.questions.size,
                    question = genre.questions[round - 1],
                    node = node,
                    lang = lang,
                    onBack = onBack,
                )
            }
        }
    }
}

private fun countWyrMatches(node: JSONObject?): Pair<Int, Int> {
    var matches = 0
    var played = 0
    if (node == null) return 0 to 0
    val keys = node.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "round" || key == "genre") continue
        val answers = node.optJSONObject(key)?.optJSONObject("answers") ?: continue
        val values = mutableListOf<String>()
        val uids = answers.keys()
        while (uids.hasNext()) values.add(answers.optString(uids.next()))
        if (values.size >= 2) {
            played++
            if (values[0] == values[1]) matches++
        }
    }
    return matches to played
}

@Composable
private fun WouldYouRatherGenres(
    lang: GameLangState,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    GameScaffold(
        stringResource(R.string.game_wyr),
        "",
        lang,
        onBack,
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                lang.text("Pick a genre", "একটি ধরন বেছে নাও"),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                lang.text("10 questions each — pick one together, or let fate decide.", "প্রতিটিতে ১০টি প্রশ্ন — একসাথে বেছে নাও, বা ভাগ্যের হাতে ছেড়ে দাও।"),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(GameQuestions.wyrGenres) { genre ->
                    Card(
                        onClick = { onPick(genre.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GameSurface2),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(genre.icon, fontSize = 24.sp)
                            Text(
                                genre.nameEn,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                            Text(
                                stringResource(R.string.game_genre_count),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val genres = GameQuestions.wyrGenres
                    onPick(genres[Random.nextInt(genres.size)].id)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GamePink),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                Text(lang.text("🎲 Surprise me", "🎲 Surprise me"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WouldYouRatherPlay(
    roomCode: String,
    genreId: String,
    genreName: String,
    round: Int,
    total: Int,
    question: app.ourdays.data.WyrQuestion,
    node: JSONObject?,
    lang: GameLangState,
    onBack: () -> Unit,
) {
    val sync = rememberGameSync()
    val scope = rememberCoroutineScope()
    var pickSent by remember { mutableStateOf(false) }
    LaunchedEffect(round, genreId) { pickSent = false }

    // Picks come ONLY from the polled RTDB node — never from local tap state.
    val answers = node?.optJSONObject(round.toString())?.optJSONObject("answers")
    val myUid = sync.uid
    val myPick: String? = if (myUid != null) answers?.optStringOrNull(myUid) else null
    var theirPick: String? = null
    if (answers != null) {
        val uids = answers.keys()
        while (uids.hasNext()) {
            val u = uids.next()
            if (u != myUid) theirPick = answers.optStringOrNull(u)
        }
    }
    // THE render gate: nothing of the partner's pick is shown until both exist.
    val revealed = myPick != null && theirPick != null
    val picksA = (if (myPick == "a") 1 else 0) + (if (theirPick == "a") 1 else 0)
    val pctA = if (revealed) picksA * 50 else null
    val pctB = if (revealed) (2 - picksA) * 50 else null

    val textA = lang.text(question.enA, question.bnA)
    val textB = lang.text(question.enB, question.bnB)

    GameScaffold(
        stringResource(R.string.game_wyr),
        "$genreName · ${lang.text("Question ", "প্রশ্ন ")} $round / $total",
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
            Text(
                lang.text("Would you rather…", "তুমি কোনটা চাও…"),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PickCard(
                text = textA,
                gradient = OptionGradientA,
                letter = "A",
                enabled = myPick == null && !pickSent,
                revealed = revealed,
                isMyPick = myPick == "a",
                pickPercent = pctA,
                onClick = {
                    pickSent = true
                    scope.launch {
                        sync.putNode(roomCode, "wyr/$round/answers/$myUid", "\"a\"")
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
                enabled = myPick == null && !pickSent,
                revealed = revealed,
                isMyPick = myPick == "b",
                pickPercent = pctB,
                onClick = {
                    pickSent = true
                    scope.launch {
                        sync.putNode(roomCode, "wyr/$round/answers/$myUid", "\"b\"")
                    }
                },
            )
            if (myPick != null && !revealed) {
                WaitingLine(lang.text("You picked — waiting for your partner…", "তুমি বেছে নিয়েছ — সঙ্গীর উত্তরের অপেক্ষায়…"))
            }
            if (revealed) {
                RevealBlock(
                    match = myPick == theirPick,
                    lang = lang,
                    youLabel = lang.text("You: ", "তুমি: "),
                    youPick = if (myPick == "a") textA else textB,
                    partnerLabel = lang.text("Partner: ", "সঙ্গী: "),
                    partnerPick = if (theirPick == "a") textA else textB,
                    votesText = stringResource(R.string.game_votes_two),
                    onNext = {
                        scope.launch {
                            sync.putNode(roomCode, "wyr/round", (round + 1).toString())
                        }
                    },
                )
            }
        }
    }
}

enum class JoinState { LOADING, JOINED, FULL, ERROR }

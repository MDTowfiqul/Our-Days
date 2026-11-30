package app.ourdays.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ourdays.app.R

/** Which native game is open from the games list. */
enum class NativeGame {
    WOULD_YOU_RATHER,
    QUIZ,
    NEVER_HAVE_I_EVER,
    THIS_OR_THAT,
    TWO_TRUTHS,
}

private data class GameEntry(
    val game: NativeGame,
    val icon: String,
    val titleRes: Int,
    val subRes: Int,
)

/**
 * Native games list — replaces the hosted games index page
 * (docs/games/index.html), which only ever listed two games. All five
 * games here are native Compose; nothing loads from the web.
 */
@Composable
fun GamesListScreen(onBack: () -> Unit, onPick: (NativeGame) -> Unit) {
    val lang = rememberGameLang()
    val entries = listOf(
        GameEntry(NativeGame.WOULD_YOU_RATHER, "🤔", R.string.game_wyr, R.string.game_wyr_sub),
        GameEntry(NativeGame.QUIZ, "🧠", R.string.game_quiz, R.string.game_quiz_sub),
        GameEntry(NativeGame.NEVER_HAVE_I_EVER, "🙋", R.string.game_nhie, R.string.game_nhie_sub),
        GameEntry(NativeGame.THIS_OR_THAT, "⚖️", R.string.game_tot, R.string.game_tot_sub),
        GameEntry(NativeGame.TWO_TRUTHS, "🕵️", R.string.game_tt, R.string.game_tt_sub),
    )
    GameScaffold(
        stringResource(R.string.game_list_title),
        "",
        lang,
        onBack,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.game_list_title),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.game_list_sub),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(entries) { entry ->
                    Card(
                        onClick = { onPick(entry.game) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = GameSurface2),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(entry.icon, fontSize = 28.sp)
                            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                                Text(
                                    stringResource(entry.titleRes),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    stringResource(entry.subRes),
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 14.sp,
                                )
                            }
                            Text(
                                "›",
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

package app.ourdays.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ourdays.app.R

/**
 * Shared shell for the Fun web screens (round 7). The native games are
 * gone — Would You Rather, Quiz, Two Truths, Never Have I Ever, This or
 * That, the native Focus tree and the native Watch player all lived and
 * died here — so what is left is only what the shared browser
 * ([SiteBrowser]) and the games hub still need: the dark background, the
 * pink accent, the en/bn toggle and the top bar + scaffold.
 */

/** Dark game background, same as the web games (#0F0C20). */
val GameBg = Color(0xFF0F0C20)
val GamePink = Color(0xFFFF4D8D)
val GameGold = Color(0xFFFFB703)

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
        // content column measures against the space below the top bar.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}

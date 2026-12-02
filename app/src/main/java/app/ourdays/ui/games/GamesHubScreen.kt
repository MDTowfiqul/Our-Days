package app.ourdays.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ourdays.data.GameSite
import app.ourdays.data.GameSiteCategory
import app.ourdays.ui.FunBox
import app.ourdays.ui.SurpriseTopBar
import ourdays.app.R

/**
 * Our games, round 7: our own games are gone — they never worked
 * reliably — so the hub is two kinds of third-party sites instead.
 *
 * ONLINE is long distance: each player on their own phone, joined by a
 * room link or code the site hands out. TOGETHER is close by: one phone
 * or one screen. Tapping a site opens it in the shared browser; the
 * quick-chat button (FunTab) stays over it for sharing the room link.
 * No people picker, no pairing — the site handles the room.
 */
@Composable
fun GamesHubScreen(onBack: () -> Unit) {
    var category by remember { mutableStateOf<GameSiteCategory?>(null) }
    var site by remember { mutableStateOf<GameSite?>(null) }

    BackHandler(enabled = category != null || site != null) {
        when {
            site != null -> site = null
            category != null -> category = null
        }
    }

    when {
        site != null -> {
            val open = site
            if (open != null) {
                SiteBrowser(
                    title = open.name,
                    homeUrl = open.url,
                    onBack = { site = null },
                )
            }
        }
        category != null -> {
            val picked = category
            if (picked != null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    SurpriseTopBar(stringResource(picked.titleRes), onBack = { category = null })
                    Spacer(Modifier.height(16.dp))
                    picked.sites.forEach { gameSite ->
                        FunBox(
                            Icons.Rounded.SportsEsports,
                            gameSite.name,
                            stringResource(gameSite.descriptionRes),
                            iconTint = app.ourdays.ui.FunBoxAccent,
                            onClick = { site = gameSite },
                        )
                    }
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
        else -> {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                SurpriseTopBar(stringResource(R.string.fun_hub_games), onBack)
                Spacer(Modifier.height(16.dp))
                FunBox(
                    Icons.Rounded.Public,
                    stringResource(GameSiteCategory.ONLINE.titleRes),
                    stringResource(GameSiteCategory.ONLINE.subtitleRes),
                    iconTint = app.ourdays.ui.FunBoxAccent,
                    onClick = { category = GameSiteCategory.ONLINE },
                )
                FunBox(
                    Icons.Rounded.Group,
                    stringResource(GameSiteCategory.TOGETHER.titleRes),
                    stringResource(GameSiteCategory.TOGETHER.subtitleRes),
                    iconTint = app.ourdays.ui.FunBoxAccent,
                    onClick = { category = GameSiteCategory.TOGETHER },
                )
                Spacer(Modifier.height(72.dp))
            }
        }
    }
}

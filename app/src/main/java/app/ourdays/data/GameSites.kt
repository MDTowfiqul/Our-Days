package app.ourdays.data

import androidx.annotation.StringRes
import ourdays.app.R

/**
 * Third-party two-player game sites (round 7). Our own games are gone —
 * they never worked reliably — so the app embeds these instead.
 *
 * ONLINE: long distance, each player on their own phone. Every site
 * hands out a room link or code to share with the partner; no account
 * unless noted. TOGETHER: close by, one phone or one screen.
 */
data class GameSite(
    val name: String,
    val url: String,
    @StringRes val descriptionRes: Int,
)

enum class GameSiteCategory(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val sites: List<GameSite>,
) {
    ONLINE(
        R.string.fun_games_online_title,
        R.string.fun_games_online_sub,
        listOf(
            GameSite(
                "Pair2Play",
                "https://www.pair2play.com/",
                R.string.fun_game_site_pair2play,
            ),
            GameSite(
                "Lichess",
                "https://lichess.org/",
                R.string.fun_game_site_lichess,
            ),
            GameSite(
                "Skribbl.io",
                "https://skribbl.io/",
                R.string.fun_game_site_skribbl,
            ),
            GameSite(
                "Movmash",
                "https://movmash.com/",
                R.string.fun_game_site_movmash,
            ),
            GameSite(
                "1v1.LOL",
                "https://1v1.lol/",
                R.string.fun_game_site_1v1lol,
            ),
        ),
    ),
    TOGETHER(
        R.string.fun_games_together_title,
        R.string.fun_games_together_sub,
        listOf(
            GameSite(
                "Poki — 2 player",
                "https://poki.com/en/two-player",
                R.string.fun_game_site_poki,
            ),
            GameSite(
                "CrazyGames — 2 player",
                "https://www.crazygames.com/multiplayer?tab=2-player",
                R.string.fun_game_site_crazygames,
            ),
            GameSite(
                "2 Player Games",
                "https://2player-online.github.io/",
                R.string.fun_game_site_2player_online,
            ),
        ),
    ),
}

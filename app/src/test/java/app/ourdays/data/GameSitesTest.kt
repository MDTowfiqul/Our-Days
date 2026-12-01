package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 7: every game site in the hub must be a real, distinct https link. */
class GameSitesTest {

    @Test
    fun bothCategoriesHaveSites() {
        assertTrue(GameSiteCategory.ONLINE.sites.isNotEmpty())
        assertTrue(GameSiteCategory.TOGETHER.sites.isNotEmpty())
    }

    @Test
    fun everySiteIsAnHttpsLinkWithAName() {
        GameSiteCategory.entries.flatMap { it.sites }.forEach { site ->
            assertTrue(site.name.isNotBlank())
            assertTrue(site.url.startsWith("https://"))
        }
    }

    @Test
    fun noSiteAppearsTwice() {
        val urls = GameSiteCategory.entries.flatMap { it.sites }.map { it.url }
        assertEquals(urls.size, urls.toSet().size)
    }

    @Test
    fun onlineSitesAreTheOnesHePicked() {
        val urls = GameSiteCategory.ONLINE.sites.map { it.url }
        assertTrue(urls.any { it.contains("pair2play.com") })
        assertTrue(urls.any { it.contains("lichess.org") })
        assertTrue(urls.any { it.contains("skribbl.io") })
        assertTrue(urls.any { it.contains("movmash.com") })
        assertTrue(urls.any { it.contains("1v1.lol") })
    }

    @Test
    fun togetherSitesAreTheOnesHePicked() {
        val urls = GameSiteCategory.TOGETHER.sites.map { it.url }
        assertTrue(urls.any { it.contains("poki.com") })
        assertTrue(urls.any { it.contains("crazygames.com") })
        assertTrue(urls.any { it.contains("2player-online.github.io") })
    }
}

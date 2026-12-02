package app.ourdays.ui.games

import org.junit.Assert.assertEquals
import org.junit.Test

/** Round 7: the shared browser's URL bar — blank, link, host, or search. */
class SiteBrowserUrlTest {

    private val home = "https://w2g.tv/en/"

    @Test
    fun blankGoesHome() {
        assertEquals(home, browserUrlFor("", home))
        assertEquals(home, browserUrlFor("   ", home))
    }

    @Test
    fun fullLinkStaysALink() {
        assertEquals(
            "https://w2g.tv/rooms/abc123",
            browserUrlFor("https://w2g.tv/rooms/abc123", home),
        )
    }

    @Test
    fun bareHostGetsHttps() {
        assertEquals("https://w2g.tv/en/", browserUrlFor("w2g.tv/en/", home))
        assertEquals("https://www.pair2play.com/", browserUrlFor("www.pair2play.com/", home))
    }

    @Test
    fun plainTextBecomesASearch() {
        assertEquals(
            "https://duckduckgo.com/?q=two+player+games",
            browserUrlFor("two player games", home),
        )
    }
}

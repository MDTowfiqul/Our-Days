package app.ourdays.ui.games

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WatchUrlTest {

    @Test
    fun blankGoesToYouTubeHome() {
        assertEquals("https://www.youtube.com", youtubeUrlFor(""))
        assertEquals("https://www.youtube.com", youtubeUrlFor("   "))
    }

    @Test
    fun fullWatchLinkStays() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            youtubeUrlFor("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
        )
    }

    @Test
    fun shortLinkBecomesWatchLink() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            youtubeUrlFor("https://youtu.be/dQw4w9WgXcQ"),
        )
    }

    @Test
    fun bareVideoIdBecomesWatchLink() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            youtubeUrlFor("dQw4w9WgXcQ"),
        )
    }

    @Test
    fun plainTextBecomesSearch() {
        assertEquals(
            "https://www.youtube.com/results?search_query=nasheed",
            youtubeUrlFor("nasheed"),
        )
    }
}

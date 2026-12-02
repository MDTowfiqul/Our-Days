package app.ourdays.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 7: the ad blocker must catch ad hosts and leave real sites alone. */
class AdBlockTest {

    @Test
    fun blocksKnownAdHosts() {
        assertTrue(AdBlock.isAdUrl("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(AdBlock.isAdUrl("https://securepubads.g.doubleclick.net/tag/js/gpt.js"))
        assertTrue(AdBlock.isAdUrl("https://www.googleadservices.com/pagead/conversion.js"))
        assertTrue(AdBlock.isAdUrl("https://a.amazon-adsystem.com/aax2/apstag.js"))
        assertTrue(AdBlock.isAdUrl("https://cdn.taboola.com/libtrc.js"))
        assertTrue(AdBlock.isAdUrl("https://ib.adnxs.com/ttj?id=123"))
    }

    @Test
    fun allowsRealSites() {
        assertFalse(AdBlock.isAdUrl("https://w2g.tv/en/"))
        assertFalse(AdBlock.isAdUrl("https://pomodoro-focus-timer.io/online-study-room"))
        assertFalse(AdBlock.isAdUrl("https://www.pair2play.com/"))
        assertFalse(AdBlock.isAdUrl("https://poki.com/en/two-player"))
        assertFalse(AdBlock.isAdUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(AdBlock.isAdUrl("https://mdtowfiqul.github.io/Our-Days/surprise/"))
    }

    @Test
    fun similarHostNamesDoNotMatch() {
        // A host that merely contains an ad host's name is not an ad host.
        assertFalse(AdBlock.isAdUrl("https://notdoubleclick.net.example.com/x.js"))
        assertFalse(AdBlock.isAdUrl("https://doubleclick.net.example.com/x.js"))
    }

    @Test
    fun garbageUrlsAreNotBlocked() {
        assertFalse(AdBlock.isAdUrl(""))
        assertFalse(AdBlock.isAdUrl("not a url"))
    }
}

package app.ourdays.ui.games

import app.ourdays.data.GameSync
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric wegen org.json
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PresenceTest {

    private fun presence(vararg rows: Pair<String, Any>): JSONObject {
        val root = JSONObject()
        for ((uid, value) in rows) root.put(uid, value)
        return root
    }

    private fun row(lastSeen: Long): JSONObject =
        JSONObject().put("present", true).put("lastSeen", lastSeen)

    @Test
    fun partnerWithFreshHeartbeatIsHere() {
        val now = 1_700_000_000_000L
        val p = presence("me" to row(now - 5_000), "her" to row(now - 5_000))
        assertTrue(isPartnerPresent(p, "me", now))
    }

    @Test
    fun partnerWithStaleHeartbeatIsGone() {
        val now = 1_700_000_000_000L
        val p = presence("me" to row(now - 5_000), "her" to row(now - GameSync.PRESENCE_STALE_MS - 1_000))
        assertFalse(isPartnerPresent(p, "me", now))
    }

    @Test
    fun onlyMePresentMeansNoPartner() {
        val now = 1_700_000_000_000L
        val p = presence("me" to row(now - 5_000))
        assertFalse(isPartnerPresent(p, "me", now))
    }

    @Test
    fun nullPresenceMeansNoPartner() {
        assertFalse(isPartnerPresent(null, "me", 1_700_000_000_000L))
    }

    @Test
    fun booleanTrueWebValueCountsAsPresent() {
        val now = 1_700_000_000_000L
        val p = presence("me" to true, "her" to true)
        assertTrue(isPartnerPresent(p, "me", now))
    }

    @Test
    fun rowWithoutLastSeenCountsAsPresent() {
        val now = 1_700_000_000_000L
        val p = presence("me" to row(now), "her" to JSONObject().put("present", true))
        assertTrue(isPartnerPresent(p, "me", now))
    }
}

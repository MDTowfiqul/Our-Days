package app.ourdays.ui.games

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Round 4: the Focus record sums minutes + sessions per player. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FocusLogTest {

    private fun log(vararg entries: Pair<String, List<Pair<Long, Int>>>): JSONObject {
        val root = JSONObject()
        for ((uid, sessions) in entries) {
            val node = JSONObject()
            for ((start, minutes) in sessions) {
                node.put(start.toString(), JSONObject().put("minutes", minutes))
            }
            root.put(uid, node)
        }
        return root
    }

    @Test
    fun totalsSumMinutesAndSessions() {
        val totals = focusLogTotals(
            log(
                "uid-a" to listOf(1000L to 25, 2000L to 45),
                "uid-b" to listOf(1500L to 10),
            ),
        )
        assertEquals(70 to 2, totals["uid-a"])
        assertEquals(10 to 1, totals["uid-b"])
    }

    @Test
    fun emptyAndMissingLogGiveNoTotals() {
        assertTrue(focusLogTotals(null).isEmpty())
        assertTrue(focusLogTotals(JSONObject()).isEmpty())
        assertTrue(focusLogTotals(log("uid-a" to emptyList())).isEmpty())
    }
}

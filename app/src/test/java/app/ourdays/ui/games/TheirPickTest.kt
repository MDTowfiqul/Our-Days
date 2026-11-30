package app.ourdays.ui.games

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric wegen org.json
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TheirPickTest {

    @Test
    fun returnsPartnersPick() {
        val answers = JSONObject().put("uid-mine", "a").put("uid-theirs", "b")
        assertEquals("b", theirPickFromAnswers(answers, "uid-mine"))
    }

    @Test
    fun ignoresStaleNullKey() {
        // Round 5: an old build wrote answers under the literal key "null"
        // (its GameSync had never authenticated). That phantom pick must
        // never count as the partner's — otherwise a frozen game would
        // reveal against a partner who never played.
        val answers = JSONObject().put("null", "a")
        assertNull(theirPickFromAnswers(answers, "uid-mine"))
        val mixed = JSONObject().put("null", "a").put("uid-theirs", "b")
        assertEquals("b", theirPickFromAnswers(mixed, "uid-mine"))
    }

    @Test
    fun nullWhenOnlyMyPick() {
        val answers = JSONObject().put("uid-mine", "a")
        assertNull(theirPickFromAnswers(answers, "uid-mine"))
    }

    @Test
    fun nullWhenNoAnswers() {
        assertNull(theirPickFromAnswers(null, "uid-mine"))
        assertNull(theirPickFromAnswers(JSONObject(), "uid-mine"))
    }
}

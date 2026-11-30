package app.ourdays.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Round 4: the widget connection switcher cycles relationships. */
class WidgetSwitcherTest {

    private val ids = listOf("main", "r2", "r3")

    @Test
    fun cyclesForwardAndWraps() {
        assertEquals("r2", nextRelationshipId(ids, "main"))
        assertEquals("r3", nextRelationshipId(ids, "r2"))
        assertEquals("main", nextRelationshipId(ids, "r3"))
    }

    @Test
    fun unknownCurrentStartsAtFirst() {
        assertEquals("r2", nextRelationshipId(ids, "gone"))
        assertEquals("r2", nextRelationshipId(ids, null))
    }

    @Test
    fun singleRelationshipHasNoNext() {
        assertNull(nextRelationshipId(listOf("main"), "main"))
        assertNull(nextRelationshipId(emptyList(), null))
    }
}

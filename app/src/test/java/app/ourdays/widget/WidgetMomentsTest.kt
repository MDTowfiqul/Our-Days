package app.ourdays.widget

import app.ourdays.data.Moment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WidgetMomentsTest {
    private val old = Moment("old", "First date", LocalDate.of(2025, 1, 10))
    private val mid = Moment("mid", "Holiday", LocalDate.of(2026, 6, 15), photoPaths = listOf("moments/a.jpg"))
    private val newest = Moment("new", "Anniversary dinner", LocalDate.of(2026, 11, 1), photoPaths = listOf("moments/b.jpg"))

    @Test
    fun recentIsNewestFirst() {
        assertEquals(listOf("new", "mid", "old"), MomentsWidget.recent(listOf(old, newest, mid)).map { it.id })
    }

    @Test
    fun recentRespectsCount() {
        assertEquals(listOf("new", "mid"), MomentsWidget.recent(listOf(old, newest, mid), count = 2).map { it.id })
    }

    @Test
    fun recentEmpty() {
        assertTrue(MomentsWidget.recent(emptyList()).isEmpty())
    }

    @Test
    fun specialKeepsOnlyPhotoMomentsNewestFirst() {
        assertEquals(listOf("new", "mid"), SpecialMomentsWidget.special(listOf(old, newest, mid)).map { it.id })
    }

    @Test
    fun specialRespectsCount() {
        assertEquals(listOf("new"), SpecialMomentsWidget.special(listOf(old, newest, mid), count = 1).map { it.id })
    }

    @Test
    fun specialEmptyWithoutPhotos() {
        assertTrue(SpecialMomentsWidget.special(listOf(old)).isEmpty())
        assertTrue(SpecialMomentsWidget.special(emptyList()).isEmpty())
    }
}

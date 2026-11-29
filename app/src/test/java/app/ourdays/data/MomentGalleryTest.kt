package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MomentGalleryTest {
    private fun moment(id: String, date: LocalDate, vararg photos: String) =
        Moment(id, "M $id", date, photoPaths = photos.toList())

    @Test
    fun mapsEachPhotoToItsMoment() {
        val a = moment("a", LocalDate.of(2026, 11, 5), "p1", "p2")
        val b = moment("b", LocalDate.of(2026, 11, 12), "p3")
        val photos = MomentGallery.photos(listOf(a, b))
        assertEquals(listOf("p1", "p2", "p3"), photos.map { it.path })
        assertEquals(listOf(a, a, b), photos.map { it.moment })
    }

    @Test
    fun momentsWithoutPhotosAreSkipped() {
        val a = moment("a", LocalDate.of(2026, 11, 5))
        val b = moment("b", LocalDate.of(2026, 11, 6), "p1")
        assertEquals(listOf("p1"), MomentGallery.photos(listOf(a, b)).map { it.path })
    }

    @Test
    fun sortsOldestFirstByDefaultAndNewestFirstOnRequest() {
        val old = moment("old", LocalDate.of(2026, 1, 1), "p-old")
        val new = moment("new", LocalDate.of(2026, 11, 29), "p-new")
        assertEquals(listOf("p-old", "p-new"), MomentGallery.photos(listOf(new, old)).map { it.path })
        assertEquals(listOf("p-new", "p-old"), MomentGallery.photos(listOf(old, new), newestFirst = true).map { it.path })
    }

    @Test
    fun photosOfOneMomentStayTogether() {
        val a = moment("a", LocalDate.of(2026, 11, 5), "p1", "p2")
        val b = moment("b", LocalDate.of(2026, 11, 6), "p3")
        assertEquals(
            listOf("p3", "p1", "p2"),
            MomentGallery.photos(listOf(a, b), newestFirst = true).map { it.path },
        )
    }

    @Test
    fun emptyInEmptyOut() {
        assertTrue(MomentGallery.photos(emptyList()).isEmpty())
    }
}

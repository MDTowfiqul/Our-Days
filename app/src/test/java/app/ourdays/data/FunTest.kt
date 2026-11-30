package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Robolectric wegen org.json
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FunTest {

    @Test
    fun surpriseCodecRoundTrip() {
        val list = listOf(
            Surprise(relationshipId = "main", occasion = SurpriseOccasions.PROPOSAL, message = "Will you marry me?", from = "a", createdAt = 1000L),
            Surprise(relationshipId = "main", occasion = SurpriseOccasions.EID, message = "Eid Mubarak!", from = null, createdAt = 2000L, revealed = true),
        )
        assertEquals(list, SurpriseCodec.decode(SurpriseCodec.encode(list)))
    }

    @Test
    fun surpriseCodecKeepsCustomOccasion() {
        val custom = Surprise(relationshipId = "main", occasion = "Graduation", message = "You did it!", from = "a")
        val decoded = SurpriseCodec.decode(SurpriseCodec.encode(listOf(custom)))
        assertEquals(1, decoded.size)
        assertEquals("Graduation", decoded[0].occasion)
        // und nach einem zweiten Durchlauf immer noch
        assertEquals("Graduation", SurpriseCodec.decode(SurpriseCodec.encode(decoded))[0].occasion)
    }

    @Test
    fun surpriseCodecDecodeNullOccasionFallsBack() {
        // "occasion":null in der Datei darf nicht als Text "null" angezeigt werden
        val decoded = SurpriseCodec.decode(
            """[{"id":"x","relationship":"main","occasion":null,"message":"Hi"}]""",
        )
        assertEquals(1, decoded.size)
        assertEquals(SurpriseOccasions.JUST_BECAUSE, decoded[0].occasion)
    }

    @Test
    fun surpriseCodecIgnoresGarbage() {
        assertTrue(SurpriseCodec.decode(null).isEmpty())
        assertTrue(SurpriseCodec.decode("kein json").isEmpty())
        assertTrue(SurpriseCodec.decode("[]").isEmpty())
        // ohne Nachricht oder ohne Beziehung fällt der Eintrag weg
        assertTrue(SurpriseCodec.decode("""[{"id":"x","relationship":"main","occasion":"birthday","message":"  "}]""").isEmpty())
        // ein eigener Anlass bleibt erhalten (kein fester Anlass mehr nötig)
        val one = SurpriseCodec.decode("""[{"id":"x","relationship":"main","occasion":"falsch","message":"Hi"}]""")
        assertEquals(1, one.size)
        assertEquals("falsch", one[0].occasion)
    }

    @Test
    fun mapCodecsRoundTrip() {
        val longs = mapOf("main" to 20330L, "r2" to 20000L)
        assertEquals(longs, LongMapCodec.decode(LongMapCodec.encode(longs)))
        val ints = mapOf("main" to 3, "r2" to 12)
        assertEquals(ints, IntMapCodec.decode(IntMapCodec.encode(ints)))
        assertTrue(LongMapCodec.decode("kaputt").isEmpty())
        assertTrue(IntMapCodec.decode(null).isEmpty())
    }

    @Test
    fun missSpanCountsDaysHoursMinutesSeconds() {
        val span = missSpan(LocalDate.of(2026, 11, 15), LocalDateTime.of(2026, 11, 18, 10, 30, 45))
        assertEquals(3L, span.days)
        assertEquals(10L, span.hours)
        assertEquals(30L, span.minutes)
        assertEquals(45L, span.seconds)
    }

    @Test
    fun missSpanNeverNegative() {
        val span = missSpan(LocalDate.of(2026, 11, 20), LocalDateTime.of(2026, 11, 18, 0, 0, 0))
        assertEquals(MissSpan(0, 0, 0, 0), span)
    }

    @Test
    fun planLinkDateEncodesAllParams() {
        val link = buildPlanLink(
            kind = "date",
            names = "Towfiqul & Ainon",
            date = LocalDate.of(2026, 11, 21),
            time = LocalTime.of(19, 30),
            menu = "Kacchi Biryani, Falooda",
            destination = null,
        )
        assertTrue(link.startsWith("$PLAN_PAGE_BASE_URL?"))
        assertTrue(link.contains("kind=date"))
        assertTrue(link.contains("names=Towfiqul+%26+Ainon"))
        assertTrue(link.contains("date=2026-11-21"))
        assertTrue(link.contains("time=19%3A30"))
        assertTrue(link.contains("menu=Kacchi+Biryani%2C+Falooda"))
        assertTrue(!link.contains("dest="))
    }

    @Test
    fun planLinkTripOmitsEmptyMenuAndTime() {
        val link = buildPlanLink(
            kind = "trip",
            names = "Towfiqul & Ainon",
            date = LocalDate.of(2026, 12, 25),
            time = null,
            menu = null,
            destination = "Cox's Bazar",
        )
        assertTrue(link.contains("kind=trip"))
        assertTrue(link.contains("dest=Cox%27s+Bazar"))
        assertTrue(!link.contains("menu="))
        assertTrue(!link.contains("time="))
    }

    @Test
    fun planLinkOmitsBlankNames() {
        val link = buildPlanLink("date", "   ", LocalDate.of(2026, 11, 21), null, "Falooda", null)
        assertTrue(!link.contains("names="))
        assertTrue(link.contains("menu=Falooda"))
    }

    @Test
    fun planLinkHintsBecomeHintParams() {
        // Round 4: the partner-chooses box carries up to 3 unlock hints;
        // blanks are skipped, a 4th hint is dropped, and no date means the
        // partner picks it on the page.
        val link = buildPlanLink(
            kind = "date",
            names = "Towfiqul & Ainon",
            date = null,
            time = null,
            menu = null,
            destination = null,
            message = "A surprise for you!",
            hints = listOf("It is sweet", "", "Think pink", "Fourth is dropped"),
        )
        assertTrue(link.contains("msg=A+surprise+for+you%21"))
        assertTrue(link.contains("hint1=It+is+sweet"))
        assertTrue(link.contains("hint2=Think+pink"))
        assertTrue(link.contains("hint3=Fourth+is+dropped"))
        assertTrue(!link.contains("hint4="))
        assertTrue(!link.contains("date="))
        val capped = buildPlanLink(
            kind = "trip",
            names = "Towfiqul & Ainon",
            date = null, time = null, menu = null, destination = null,
            hints = listOf("One", "Two", "Three", "Four"),
        )
        assertTrue(capped.contains("hint3=Three"))
        assertTrue(!capped.contains("hint4="))
    }

    @Test
    fun syncCodecKeepsSurprises() {
        val data = SyncData(
            people = emptyList(),
            relationships = emptyList(),
            moments = emptyList(),
            deleted = emptyMap(),
            from = "a",
            surprises = listOf(
                Surprise(relationshipId = "main", occasion = "birthday", message = "Happy birthday!", from = "a"),
            ),
        )
        assertEquals(data.surprises, SyncCodec.decode(SyncCodec.encode(data)).surprises)
        // alte Datei ohne Überraschungen
        val old = SyncCodec.decode("""{"app":"app.ourdays","format":1,"people":[],"relationships":[],"moments":[],"deleted":{}}""")
        assertTrue(old.surprises.isEmpty())
        // der Absender steht in der Datei und füllt leere „from“ bei Überraschungen
        val withFrom = SyncCodec.decode(
            """{"app":"app.ourdays","format":1,"from":"a","people":[],"relationships":[],"moments":[],"deleted":{},"surprises":[{"id":"s1","relationship":"main","occasion":"birthday","message":"Happy!","from":null}]}""",
        )
        assertEquals("a", withFrom.surprises.firstOrNull()?.from)
    }

    @Test
    fun syncMergeUnionsSurprises() {
        val local = Surprise(relationshipId = "main", occasion = "eid", message = "Eid Mubarak", from = "a", createdAt = 1000L)
        val remote = local.copy(revealed = true)
        val other = Surprise(relationshipId = "main", occasion = "birthday", message = "Happy!", from = "b", createdAt = 2000L)
        val result = SyncMerge.merge(
            people = emptyList(),
            relationships = emptyList(),
            moments = emptyList(),
            deleted = emptyMap(),
            remote = SyncData(emptyList(), emptyList(), emptyList(), emptyMap(), "b", surprises = listOf(remote, other)),
            surprises = listOf(local),
        )
        assertEquals(2, result.surprises.size)
        // geöffnet ist geöffnet, egal auf welchem Handy
        assertTrue(result.surprises.first { it.id == local.id }.revealed)
        assertEquals(listOf(local.id, other.id), result.surprises.map { it.id })
    }

    @Test
    fun roomCodeIsStable() {
        // Derselbe Schlüssel gibt immer denselben 6-stelligen Code (beide Handys)
        assertEquals(roomCodeFor("test-key-123"), roomCodeFor("test-key-123"))
        assertEquals(6, roomCodeFor("test-key-123").length)
        assertTrue(roomCodeFor("test-key-123").all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun roomCodeDiffersPerKey() {
        assertTrue(roomCodeFor("key-one") != roomCodeFor("key-two"))
    }

    @Test
    fun gameUrlHasRoomAndVersion() {
        assertEquals(
            "https://mdtowfiqul.github.io/Our-Days/games/would-you-rather/?room=abc123&v=1",
            gameUrl("would-you-rather", "abc123"),
        )
    }

    @Test
    fun focusAndWatchUrlsHaveRoomAndVersion() {
        assertEquals(
            "https://mdtowfiqul.github.io/Our-Days/games/focus/?room=abc123&v=1",
            focusUrl("abc123"),
        )
        assertEquals(
            "https://mdtowfiqul.github.io/Our-Days/games/watch/?room=abc123&v=1",
            watchUrl("abc123"),
        )
    }

    @Test
    fun surpriseLinkCarriesOccasionMessageHintsAndFrom() {
        // Round 5: the partner opens this link, plays the fun tricks, and
        // sets a date or plans a trip there.
        val link = buildSurpriseLink(
            occasion = SurpriseOccasions.BIRTHDAY,
            message = "Happy birthday, my love!",
            hints = listOf("It is sweet", "", "Think pink", "Fourth is dropped"),
            fromName = "Towfiqul",
        )
        assertTrue(link.startsWith("https://mdtowfiqul.github.io/Our-Days/surprise/?"))
        assertTrue(link.contains("occasion=birthday"))
        assertTrue(link.contains("msg=Happy+birthday%2C+my+love%21"))
        assertTrue(link.contains("from=Towfiqul"))
        assertTrue(link.contains("hint1=It+is+sweet"))
        assertTrue(link.contains("hint2=Think+pink"))
        assertTrue(link.contains("hint3=Fourth+is+dropped"))
        assertTrue(!link.contains("hint4="))
    }

    @Test
    fun surpriseLinkOmitsBlankMessageAndFrom() {
        val link = buildSurpriseLink("missyou", "   ", emptyList(), null)
        assertTrue(link.contains("occasion=missyou"))
        assertTrue(!link.contains("msg="))
        assertTrue(!link.contains("from="))
    }
}

package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumTest {
    @Test
    fun freeLimitsAreThreePeopleAndTwoRelationships() {
        assertEquals(3, Premium.FREE_MAX_PEOPLE)
        assertEquals(2, Premium.FREE_MAX_RELATIONSHIPS)
    }

    @Test
    fun canAddPerson() {
        assertTrue(Premium.canAddPerson(0, false))
        assertTrue(Premium.canAddPerson(2, false))
        assertFalse(Premium.canAddPerson(3, false))
        assertFalse(Premium.canAddPerson(6, false))
        assertTrue(Premium.canAddPerson(6, true))
        assertTrue(Premium.canAddPerson(8, true))
    }

    @Test
    fun canAddRelationship() {
        assertTrue(Premium.canAddRelationship(0, false))
        assertTrue(Premium.canAddRelationship(1, false))
        assertFalse(Premium.canAddRelationship(2, false))
        assertFalse(Premium.canAddRelationship(3, false))
        assertTrue(Premium.canAddRelationship(3, true))
        assertTrue(Premium.canAddRelationship(12, true))
    }

    @Test
    fun normalizeCode() {
        assertEquals("FAMILY-2026", RedeemCode.normalize(" family-2026 "))
        assertEquals("ABC123", RedeemCode.normalize("abc123"))
        assertEquals("OUR-Q64H-TCAY", RedeemCode.normalize(" our-q64h-tcay "))
        assertEquals("-", RedeemCode.normalize(" - "))
    }

    @Test
    fun parseCode() {
        val parsed = RedeemCode.parse("""{"maxUses":5,"usedCount":2,"expiresAtMillis":1790000000000,"note":"family"}""")
        assertEquals(5, parsed?.maxUses)
        assertEquals(2, parsed?.usedCount)
        assertEquals(1790000000000L, parsed?.expiresAtMillis)
        assertEquals("family", parsed?.note)

        val noExpiry = RedeemCode.parse("""{"maxUses":1,"usedCount":0}""")
        assertEquals(1, noExpiry?.maxUses)
        assertEquals(0, noExpiry?.usedCount)
        assertNull(noExpiry?.expiresAtMillis)
        assertNull(noExpiry?.note)
    }

    @Test
    fun parseMissingOrBrokenCodeIsNull() {
        assertNull(RedeemCode.parse(null))
        assertNull(RedeemCode.parse("null"))
        assertNull(RedeemCode.parse(""))
        assertNull(RedeemCode.parse("{kein json"))
        assertNull(RedeemCode.parse("""{"maxUses":0,"usedCount":0}"""))
        assertNull(RedeemCode.parse("""{"maxUses":5,"usedCount":-1}"""))
        assertNull(RedeemCode.parse("""{"usedCount":0}"""))
    }

    @Test
    fun entitlementCodecRoundtripAndBadInput() {
        val original = PremiumEntitlement("GPA.1234-5678", 1723456789000, "play")
        assertEquals(original, PremiumEntitlementCodec.decode(PremiumEntitlementCodec.encode(original)))
        assertNull(PremiumEntitlementCodec.decode(null))
        assertNull(PremiumEntitlementCodec.decode(""))
        assertNull(PremiumEntitlementCodec.decode("kein json"))
        assertNull(PremiumEntitlementCodec.decode("""{"at":5,"src":"play"}"""))
        val code = PremiumEntitlement("code:ABCD-1234", 1000, "code")
        assertEquals(code, PremiumEntitlementCodec.decode(PremiumEntitlementCodec.encode(code)))
    }

    @Test
    fun funDailyAllowed() {
        // Never used, or used on another day: free users may use it
        assertTrue(Premium.funDailyAllowed(null, "2026-12-01", false))
        assertTrue(Premium.funDailyAllowed("2026-11-30", "2026-12-01", false))
        // Used today already: free users are blocked, premium is not
        assertFalse(Premium.funDailyAllowed("2026-12-01", "2026-12-01", false))
        assertTrue(Premium.funDailyAllowed("2026-12-01", "2026-12-01", true))
        assertTrue(Premium.funDailyAllowed(null, "2026-12-01", true))
    }

    @Test
    fun parseCodeWithDurationDays() {
        val timed = RedeemCode.parse("""{"maxUses":1,"usedCount":0,"durationDays":30,"note":"Batch 2"}""")
        assertEquals(30, timed?.durationDays)
        val lifetime = RedeemCode.parse("""{"maxUses":1,"usedCount":0}""")
        assertNull(lifetime?.durationDays)
        // Zero or negative durations are not durations at all
        assertNull(RedeemCode.parse("""{"maxUses":1,"usedCount":0,"durationDays":0}""")?.durationDays)
        assertNull(RedeemCode.parse("""{"maxUses":1,"usedCount":0,"durationDays":-5}""")?.durationDays)
    }

    @Test
    fun isPremiumActive() {
        val now = 1_700_000_000_000L
        // Not redeemed at all
        assertFalse(Premium.isPremiumActive(false, null, now))
        assertFalse(Premium.isPremiumActive(false, now + 1_000, now))
        // Lifetime premium (no expiry)
        assertTrue(Premium.isPremiumActive(true, null, now))
        // 30-day code: active before the end, gone once it passes
        assertTrue(Premium.isPremiumActive(true, now + 30L * 24 * 60 * 60 * 1000, now))
        assertTrue(Premium.isPremiumActive(true, now + 1, now))
        assertFalse(Premium.isPremiumActive(true, now, now))
        assertFalse(Premium.isPremiumActive(true, now - 1_000, now))
    }

    @Test
    fun isUsable() {
        val now = 1_700_000_000_000L
        assertTrue(RedeemCode(5, 0).isUsable(now))
        assertTrue(RedeemCode(5, 4).isUsable(now))
        assertFalse(RedeemCode(5, 5).isUsable(now))
        assertFalse(RedeemCode(1, 1).isUsable(now))
        assertTrue(RedeemCode(5, 0, expiresAtMillis = now + 1_000).isUsable(now))
        assertFalse(RedeemCode(5, 0, expiresAtMillis = now).isUsable(now))
        assertFalse(RedeemCode(5, 0, expiresAtMillis = now - 1_000).isUsable(now))
    }
}

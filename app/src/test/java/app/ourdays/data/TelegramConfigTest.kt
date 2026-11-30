package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-logic tests for Our Chat: config validation, phone/username
 * normalization, QR parsing, and the allowlist codec. No TDLib, no network,
 * no Android framework — plain JUnit like PremiumTest.
 */
class TelegramConfigTest {

    @Test
    fun placeholderConfigIsNotConfigured() {
        assertFalse(TelegramConfig.isConfigured())
        assertFalse(TelegramConfig.isConfigured(0, "somehash"))
        assertFalse(TelegramConfig.isConfigured(123456, ""))
        assertFalse(TelegramConfig.isConfigured(123456, TelegramConfig.PLACEHOLDER_API_HASH))
        assertFalse(TelegramConfig.isConfigured(123456, "   "))
    }

    @Test
    fun realConfigIsConfigured() {
        assertTrue(TelegramConfig.isConfigured(123456, "0123456789abcdef0123456789abcdef"))
    }

    @Test
    fun normalizePhoneNumber() {
        assertEquals("+8801712345678", TelegramConfig.normalizePhoneNumber("+880 1712-345 678"))
        assertEquals("+8801712345678", TelegramConfig.normalizePhoneNumber("(880) 1712 345678"))
        assertEquals("+1712345678", TelegramConfig.normalizePhoneNumber("1712345678"))
        assertEquals("", TelegramConfig.normalizePhoneNumber("  "))
        assertEquals("", TelegramConfig.normalizePhoneNumber("abc"))
    }

    @Test
    fun isValidPhoneNumber() {
        assertTrue(TelegramConfig.isValidPhoneNumber("+8801712345678"))
        assertTrue(TelegramConfig.isValidPhoneNumber("+11234567"))
        assertFalse(TelegramConfig.isValidPhoneNumber("8801712345678"))
        assertFalse(TelegramConfig.isValidPhoneNumber("+880"))
        assertFalse(TelegramConfig.isValidPhoneNumber("+012345678"))
        assertFalse(TelegramConfig.isValidPhoneNumber(""))
        assertFalse(TelegramConfig.isValidPhoneNumber("+88017123456789012"))
    }

    @Test
    fun looksLikePhoneNumber() {
        assertTrue(TelegramConfig.looksLikePhoneNumber("+8801712345678"))
        assertTrue(TelegramConfig.looksLikePhoneNumber("01712345678"))
        assertFalse(TelegramConfig.looksLikePhoneNumber("@alice"))
        assertFalse(TelegramConfig.looksLikePhoneNumber("alice"))
        assertFalse(TelegramConfig.looksLikePhoneNumber(""))
        assertFalse(TelegramConfig.looksLikePhoneNumber("+880 12"))
    }

    @Test
    fun normalizeUsername() {
        assertEquals("alice", TelegramConfig.normalizeUsername("@Alice"))
        assertEquals("alice_1", TelegramConfig.normalizeUsername("https://t.me/Alice_1"))
        assertEquals("bob", TelegramConfig.normalizeUsername("t.me/bob?start=xyz"))
        assertEquals("carol", TelegramConfig.normalizeUsername("  Carol "))
        assertEquals("dave", TelegramConfig.normalizeUsername("http://telegram.me/dave/"))
    }

    @Test
    fun isValidUsername() {
        assertTrue(TelegramConfig.isValidUsername("alice"))
        assertTrue(TelegramConfig.isValidUsername("a".repeat(32)))
        assertFalse(TelegramConfig.isValidUsername("bob"))
        assertFalse(TelegramConfig.isValidUsername("1alice"))
        assertFalse(TelegramConfig.isValidUsername("alice!"))
        assertFalse(TelegramConfig.isValidUsername("a".repeat(33)))
        assertFalse(TelegramConfig.isValidUsername(""))
    }

    @Test
    fun extractUsernameFromQr() {
        assertEquals("alice", TelegramConfig.extractUsernameFromQr("https://t.me/alice"))
        assertEquals("alice", TelegramConfig.extractUsernameFromQr("https://t.me/alice?start=abc"))
        assertEquals("bob123", TelegramConfig.extractUsernameFromQr("tg://resolve?domain=bob123"))
        assertEquals("carol1", TelegramConfig.extractUsernameFromQr("@carol1"))
        assertEquals("dave1", TelegramConfig.extractUsernameFromQr("dave1"))
        assertNull(TelegramConfig.extractUsernameFromQr("not a username!!!"))
        assertNull(TelegramConfig.extractUsernameFromQr("https://example.com/alice"))
        assertNull(TelegramConfig.extractUsernameFromQr(""))
        assertNull(TelegramConfig.extractUsernameFromQr("https://t.me/ab"))
    }

    @Test
    fun allowlistCodecRoundTrip() {
        val contacts = listOf(
            TelegramContact(123L, "Ainon", "ainon", 456L),
            TelegramContact(789L, "Tariqul Islam", null, 0L),
            TelegramContact(999L, "Tab\tName\nHere", "tabname", 111L),
        )
        val decoded = decodeAllowedContacts(encodeAllowedContacts(contacts))
        assertEquals(3, decoded.size)
        assertEquals(TelegramContact(123L, "Ainon", "ainon", 456L), decoded[0])
        assertEquals(TelegramContact(789L, "Tariqul Islam", null, 0L), decoded[1])
        // Tabs and newlines in display names are sanitized, never break a line
        assertEquals("Tab Name Here", decoded[2].displayName)
        assertEquals(encodeAllowedContacts(contacts), encodeAllowedContacts(decoded))
    }

    @Test
    fun allowlistCodecSkipsMalformedLines() {
        val raw = "not-a-line\n" +
            "0\t0\tZero\tzero\n" +
            "55\t66\tValid\tvaliduser\n" +
            "55\t77\tDuplicate\tother\n" +
            "abc\t1\tBad\tbad\n" +
            "77\t88\t\tno-name\n"
        val decoded = decodeAllowedContacts(raw)
        assertEquals(listOf(TelegramContact(55L, "Valid", "validuser", 66L)), decoded)
    }

    @Test
    fun allowlistCodecEmpty() {
        assertTrue(decodeAllowedContacts(null).isEmpty())
        assertTrue(decodeAllowedContacts("").isEmpty())
        assertTrue(decodeAllowedContacts("   ").isEmpty())
        assertEquals("", encodeAllowedContacts(emptyList()))
    }
}

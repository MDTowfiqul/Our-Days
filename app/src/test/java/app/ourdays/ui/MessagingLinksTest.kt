package app.ourdays.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ourdays.app.R

/**
 * Pure-logic tests for the shared messaging-link helpers (WhatsApp /
 * Messenger / Telegram URLs) used by SendViaLinks and the contacts page.
 * No Android framework — plain JUnit.
 */
class MessagingLinksTest {

    @Test
    fun whatsappKeepsDigitsOnly() {
        assertEquals(
            "https://wa.me/8801712345678",
            messagingUrl("whatsapp", "+880 1712-345678"),
        )
    }

    @Test
    fun whatsappBlankValueIsNull() {
        assertNull(messagingUrl("whatsapp", "   "))
        assertNull(messagingUrl("whatsapp", "abc"))
    }

    @Test
    fun whatsappWithTextAppendsEncodedText() {
        assertEquals(
            "https://wa.me/8801712345678?text=Hello+there",
            messagingUrl("whatsapp", "8801712345678", "Hello there"),
        )
    }

    @Test
    fun messengerStripsLeadingAt() {
        assertEquals("https://m.me/someone", messagingUrl("messenger", "@someone"))
        assertEquals("https://m.me/someone", messagingUrl("messenger", "someone"))
    }

    @Test
    fun messengerBlankValueIsNull() {
        assertNull(messagingUrl("messenger", "  "))
    }

    @Test
    fun telegramStripsLeadingAtAndHasNoTextParamWhenEmpty() {
        assertEquals("https://t.me/someone", messagingUrl("telegram", "@someone"))
    }

    @Test
    fun telegramWithTextAppendsEncodedText() {
        assertEquals(
            "https://t.me/someone?text=Hi",
            messagingUrl("telegram", "someone", "Hi"),
        )
    }

    @Test
    fun telegramBlankValueIsNull() {
        assertNull(messagingUrl("telegram", ""))
    }

    @Test
    fun unknownLabelIsNull() {
        assertNull(messagingUrl("signal", "123"))
    }

    @Test
    fun labelResolvesToAppNames() {
        assertEquals(R.string.fun_send_whatsapp, messagingLabelRes("whatsapp"))
        assertEquals(R.string.fun_send_messenger, messagingLabelRes("messenger"))
        assertEquals(R.string.fun_send_telegram, messagingLabelRes("telegram"))
        assertEquals(R.string.fun_send_share, messagingLabelRes("other"))
    }
}

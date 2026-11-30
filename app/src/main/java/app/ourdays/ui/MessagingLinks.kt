package app.ourdays.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Message
import androidx.compose.ui.graphics.vector.ImageVector
import ourdays.app.R

/**
 * Messaging-Links (WhatsApp / Messenger / Telegram), geteilt von SendViaLinks
 * (FunScreen.kt) und der Kontakte-Seite (ContactsScreen.kt): ein gespeicherter
 * Link ist eine Nummer (WhatsApp) oder ein @Benutzername (Messenger, Telegram).
 * [text] hängt als Nachricht an — leer heißt: einfach den Chat öffnen.
 */
internal fun messagingUrl(label: String, value: String, text: String = ""): String? {
    val suffix = if (text.isBlank()) "" else "?text=${java.net.URLEncoder.encode(text, "UTF-8")}"
    return when (label) {
        "whatsapp" -> {
            val digits = value.filter { it.isDigit() }
            if (digits.isBlank()) null else "https://wa.me/$digits$suffix"
        }
        "messenger" -> "https://m.me/${value.trim().trimStart('@')}".takeIf { value.isNotBlank() }
        "telegram" -> if (value.isBlank()) null
            else "https://t.me/${value.trim().trimStart('@')}$suffix"
        else -> null
    }
}

internal fun openMessagingLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
    } catch (_: Exception) {
        // Keine App für den Link — der Nutzer wählt dann das Teilen-Menü.
    }
}

@StringRes
internal fun messagingLabelRes(label: String): Int = when (label) {
    "whatsapp" -> R.string.fun_send_whatsapp
    "messenger" -> R.string.fun_send_messenger
    "telegram" -> R.string.fun_send_telegram
    else -> R.string.fun_send_share
}

/** Icon je Messaging-App für die Knöpfe (WhatsApp = Sprechblase, Messenger = Nachricht, Telegram = Papierflieger). */
internal fun messagingIcon(label: String): ImageVector = when (label) {
    "whatsapp" -> Icons.Rounded.Chat
    "messenger" -> Icons.Rounded.Message
    "telegram" -> Icons.AutoMirrored.Rounded.Send
    else -> Icons.AutoMirrored.Rounded.Send
}

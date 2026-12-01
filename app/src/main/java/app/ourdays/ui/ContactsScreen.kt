package app.ourdays.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ourdays.data.LoveSettings
import app.ourdays.data.Person
import ourdays.app.R

/**
 * Our Chat ist jetzt eine Kontakte-Seite (TDLib entfernt): alle Menschen
 * aus den Einstellungen, das eigene Profil oben als „Du". Antippen zeigt,
 * über welche App man die Person anschreiben will — WhatsApp, Messenger
 * oder Telegram, je nach den Links, die in ihrem Profil stehen. Ohne Link:
 * Hinweis, ihn im Profil zu ergänzen (Einstellungen → Personen).
 */
@Composable
fun OurContactsScreen(settings: LoveSettings, onBack: () -> Unit) {
    var selected by remember { mutableStateOf<Person?>(null) }
    val ordered = settings.people.sortedWith(compareByDescending { it.isUser })
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(R.string.fun_contacts_title), onBack)
        Spacer(Modifier.height(16.dp))
        ordered.forEach { person ->
            MissYouPersonCard(person, onPick = { id -> selected = settings.person(id) }, showCover = false)
        }
        Spacer(Modifier.height(72.dp))
    }
    val person = selected
    if (person != null) {
        ContactMessageDialog(person, onDismiss = { selected = null })
    }
}

/** „Womit anschreiben?" — ein Knopf je gespeicherten Messaging-Link. */
@Composable
private fun ContactMessageDialog(person: Person, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(context.getString(R.string.fun_contacts_message_title, person.name))
        },
        text = {
            if (person.messagingLinks.isEmpty()) {
                Text(
                    context.getString(R.string.fun_send_no_links, person.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Column(Modifier.fillMaxWidth()) {
                    person.messagingLinks.forEach { (label, value) ->
                        val url = messagingUrl(label, value)
                        if (url != null) {
                            OutlinedButton(
                                onClick = { openMessagingLink(context, url); onDismiss() },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            ) {
                                Icon(
                                    messagingIcon(label),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(messagingLabelRes(label)))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Schwebender Kontakte-Knopf über einem Spiel / Focus / Watch. */
@Composable
fun ContactsFab(onClick: () -> Unit) {
    SmallFloatingActionButton(onClick = onClick) {
        Icon(Icons.Rounded.ChatBubble, stringResource(R.string.fun_contacts_title))
    }
}

/**
 * Quick chat (round 5): the floating button over a game / Focus / Watch
 * opens the partner's messaging apps directly — WhatsApp, Messenger,
 * Telegram — instead of the full contacts page. The partner is the first
 * non-user member of the relationship the activity runs with.
 */
@Composable
fun QuickChatDialog(settings: LoveSettings, relationshipId: String, onDismiss: () -> Unit) {
    val rel = settings.relationships.firstOrNull { it.id == relationshipId }
        ?: settings.relationship
    val partner = rel.members.mapNotNull { settings.person(it) }.firstOrNull { !it.isUser }
    if (partner != null) {
        ContactMessageDialog(person = partner, onDismiss = onDismiss)
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.fun_quick_chat_no_partner)) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

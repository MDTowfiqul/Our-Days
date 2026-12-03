@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package app.ourdays.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.ourdays.data.FunFeature
import app.ourdays.data.LoveSettings
import app.ourdays.data.Surprise
import app.ourdays.data.SurpriseOccasions
import app.ourdays.data.buildPlanLink
import app.ourdays.data.buildSurpriseLink
import app.ourdays.data.missSpan
import kotlinx.coroutines.delay
import ourdays.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

/** Aktionen der Spaß-Seite, kommen aus dem ViewModel (in Tests leer) */
data class FunActions(
    val onSetLastMet: (LocalDate, String) -> Unit = { _, _ -> },
    val onSendKiss: (String) -> Unit = {},
    val onSetMissLevel: (Int, String) -> Unit = { _, _ -> },
    val onSendSurprise: (Surprise, String) -> Unit = { _, _ -> },
    val onMarkSurpriseRevealed: (String) -> Unit = {},
    val onDeleteSurprise: (String) -> Unit = {},
)

/** Text über das Teilen-Menü verschicken (z. B. per Messenger) */
private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(
        Intent.createChooser(send, context.getString(R.string.share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/**
 * „Send via" (rund 4): nach einer Überraschung oder einer Plan-Box die
 * Messaging-Links der Menschen dieser Beziehung anbieten — WhatsApp,
 * Messenger, Telegram — damit die Überraschung direkt bei der Person
 * ankommt. Ohne gespeicherte Links: Hinweis, sie im Profil zu ergänzen.
 */
@Composable
private fun SendViaLinks(settings: LoveSettings, relationshipId: String, text: String, onSend: () -> Unit = {}) {
    val context = LocalContext.current
    val rel = settings.relationships.firstOrNull { it.id == relationshipId } ?: settings.relationship
    val recipients = rel.members.mapNotNull { settings.person(it) }.filter { !it.isUser }
    val withLinks = recipients.filter { it.messagingLinks.isNotEmpty() }
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(stringResource(R.string.fun_send_via), style = MaterialTheme.typography.titleMedium)
        if (withLinks.isEmpty()) {
            Text(
                context.getString(
                    R.string.fun_send_no_links,
                    recipients.firstOrNull()?.name ?: rel.members.mapNotNull { settings.person(it)?.name }.firstOrNull().orEmpty(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            withLinks.forEach { person ->
                Text(
                    person.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    person.messagingLinks.forEach { (label, value) ->
                        val url = messagingUrl(label, value, text)
                        if (url != null) {
                            OutlinedButton(onClick = { onSend(); openMessagingLink(context, url) }) {
                                Text(stringResource(messagingLabelRes(label)))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDate(date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(date)

private fun formatTime(time: LocalTime): String =
    DateTimeFormatter.ofPattern("h:mm a").format(time)

/** Spaß-Seite: die Miss-You-Seite — Themen-Karte, Pläne und empfangene Überraschungen.
 * „Send a surprise" lebt nur in der Überraschungs-Sektion (SurpriseComposer),
 * nicht hier (rund 3, Item 7). */
@Composable
fun FunScreen(
    settings: LoveSettings,
    actions: FunActions = FunActions(),
    now: LocalDateTime? = null,
    funType: FunType = FunType.COUPLE,
    /** Beziehung, um die es geht; null = die gerade gezeigte Beziehung */
    relationshipId: String? = null,
    /** Name der vermissten Person aus dem Miss-You-Ablauf, null = kein Ablauf */
    missPersonName: String? = null,
    /** null = kein Zurück-Knopf (alter Aufruf aus der Übersicht) */
    onBack: (() -> Unit)? = null,
) {
    val relId = relationshipId ?: settings.relationship.id
    var showDateWizard by remember { mutableStateOf(false) }
    var showTripWizard by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf<Surprise?>(null) }
    // Once-a-day free gate for plan-a-date / plan-a-trip (premium work, Dec 1).
    val funGate = rememberFunGate()
    // Round 5: send the miss-you as a link the partner opens.
    var showMissYouLink by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val surprises = settings.surprisesFor(relId)
    val unrevealed = surprises.filter { !it.revealed }
    val revealed = surprises.filter { it.revealed }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        if (onBack != null) {
            Row(
                Modifier.padding(top = 8.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), modifier = Modifier.size(24.dp))
                }
                Text(stringResource(R.string.fun_miss_you_title), style = MaterialTheme.typography.titleLarge)
            }
            if (missPersonName != null) {
                Text(
                    stringResource(R.string.fun_miss_you_person, missPersonName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 52.dp, top = 4.dp),
                )
            }
        }
        MissYouCard(settings, relId, actions, now, funType, onSent = { funGate.markSent(FunFeature.MISS) })
        OutlinedButton(
            onClick = { showMissYouLink = true },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            Text(stringResource(R.string.fun_miss_you_send_link))
        }
        if (showMissYouLink) {
            val level = settings.missLevelFor(relId) ?: 3
            val missTexts = listOf(
                R.string.fun_miss_1, R.string.fun_miss_2, R.string.fun_miss_3,
                R.string.fun_miss_4, R.string.fun_miss_5,
            )
            val linkMsg = "${stringResource(missTexts[(level - 1).coerceIn(0, 4)])} — " +
                stringResource(funType.notes.first())
            val fromName = settings.people.firstOrNull { it.isUser }?.name
            val missYouLink = buildSurpriseLink("missyou", linkMsg, emptyList(), fromName)
            Text(
                missYouLink,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                stringResource(R.string.fun_surprise_link_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            SendViaLinks(
                settings,
                relId,
                context.getString(R.string.fun_surprise_share_link, missYouLink),
                onSend = { funGate.markSent(FunFeature.MISS) },
            )
        }
        Text(
            stringResource(R.string.fun_plan_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
        )
        FunActionCard(Icons.Rounded.CalendarMonth, stringResource(funType.planDate), stringResource(R.string.fun_r3_plan_date_sub)) { funGate.tryOpen(FunFeature.DATE) { showDateWizard = true } }
        FunActionCard(Icons.Rounded.FlightTakeoff, stringResource(R.string.fun_plan_trip), stringResource(R.string.fun_r3_plan_trip_sub)) { funGate.tryOpen(FunFeature.TRIP) { showTripWizard = true } }
        if (unrevealed.isNotEmpty()) {
            Text(
                stringResource(R.string.fun_surprise_for_you),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            unrevealed.forEach { s ->
                FunActionCard(Icons.Rounded.Mail, stringResource(R.string.fun_reveal_title), occasionTitle(s.occasion)) { reveal = s }
            }
        }
        if (revealed.isNotEmpty()) {
            Text(
                stringResource(R.string.fun_surprise_keepsakes),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            revealed.forEach { s ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FunBoxColor),
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                occasionTitle(s.occasion),
                                color = Color.Black,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                s.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black.copy(alpha = 0.75f),
                            )
                        }
                        IconButton(onClick = { actions.onDeleteSurprise(s.id) }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }
    if (showDateWizard) DateWizard(settings, preselectedRelationshipId = relId, onSent = { funGate.markSent(FunFeature.DATE) }) { showDateWizard = false }
    if (showTripWizard) TripWizard(settings, preselectedRelationshipId = relId, onSent = { funGate.markSent(FunFeature.TRIP) }) { showTripWizard = false }
    FunUpsellDialog(funGate) { feature ->
        if (feature == FunFeature.DATE) showDateWizard = true else showTripWizard = true
    }
    reveal?.let { s ->
        SurpriseReveal(
            surprise = s,
            settings = settings,
            onKeep = { actions.onMarkSurpriseRevealed(s.id); reveal = null },
            onDismiss = { reveal = null },
        )
    }
}

@Composable
internal fun occasionTitle(occasion: String): String = when (occasion) {
    SurpriseOccasions.PROPOSAL -> stringResource(R.string.fun_occasion_proposal)
    SurpriseOccasions.BIRTHDAY -> stringResource(R.string.fun_occasion_birthday)
    SurpriseOccasions.EID -> stringResource(R.string.fun_occasion_eid)
    SurpriseOccasions.ANNIVERSARY -> stringResource(R.string.fun_occasion_anniversary)
    SurpriseOccasions.CUSTOM -> stringResource(R.string.fun_occasion_custom)
    SurpriseOccasions.JUST_BECAUSE -> stringResource(R.string.fun_occasion_just_because)
    // Eigener Anlass: der getippte Name steht so da
    else -> occasion
}

/** Eine Fun-Box im POUCH-Design — die eine Box-Form der Fun-Sektion,
 * siehe [FunBox] in FunHub.kt. */
@Composable
internal fun FunActionCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    FunBox(icon, title, subtitle, onClick = onClick)
}

/** Dunkle Karte im Stil der „Ich vermisse dich“-Seite: Foto, Zähler, Schieberegler, Küsse, Notizen */
@Composable
private fun MissYouCard(settings: LoveSettings, relId: String, actions: FunActions, now: LocalDateTime? = null, funType: FunType = FunType.COUPLE, onSent: () -> Unit = {}) {
    val lastMet = settings.lastMetFor(relId)
    val kisses = settings.kissesFor(relId)
    val savedLevel = settings.missLevelFor(relId) ?: 3
    var current by remember { mutableStateOf(now ?: LocalDateTime.now()) }
    LaunchedEffect(lastMet, now) {
        if (lastMet == null || now != null) return@LaunchedEffect
        while (true) {
            current = LocalDateTime.now()
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    var sliderLevel by remember(savedLevel) { mutableStateOf(savedLevel) }
    var noteIndex by remember { mutableStateOf(0) }
    var kissBurst by remember { mutableStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    val notes = funType.notes
    val missTexts = listOf(
        R.string.fun_miss_1, R.string.fun_miss_2, R.string.fun_miss_3, R.string.fun_miss_4, R.string.fun_miss_5,
    )
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0F0C20)),
    ) {
        CouplePhoto(
            settings,
            Modifier
                .matchParentSize()
                .blur(28.dp)
                .alpha(0.5f),
            photoPath = settings.photoFor(relId),
        )
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)))
        Box(Modifier.matchParentSize()) { FloatingHearts() }
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(funType.missTitle),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(funType.missSubtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (lastMet == null) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.padding(top = 20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                ) {
                    Text(stringResource(R.string.fun_miss_set_date), color = Color.White)
                }
            } else {
                val span = missSpan(lastMet, current)
                Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimerBox(span.days.toString(), R.string.fun_miss_days)
                    TimerBox(span.hours.toString().padStart(2, '0'), R.string.fun_miss_hours)
                    TimerBox(span.minutes.toString().padStart(2, '0'), R.string.fun_miss_mins)
                    TimerBox(span.seconds.toString().padStart(2, '0'), R.string.fun_miss_secs)
                }
                TextButton(onClick = { showDatePicker = true }) {
                    Text(
                        stringResource(R.string.fun_miss_last_met, formatDate(lastMet)),
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
            Text(
                stringResource(R.string.fun_miss_how_much),
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp),
            )
            Slider(
                value = sliderLevel.toFloat(),
                onValueChange = { sliderLevel = it.roundToInt().coerceIn(1, 5) },
                onValueChangeFinished = { actions.onSetMissLevel(sliderLevel, relId) },
                valueRange = 1f..5f,
                steps = 3,
                colors = SliderDefaults.colors(thumbColor = funType.accent, activeTrackColor = funType.accent),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                stringResource(missTexts[(sliderLevel - 1).coerceIn(0, 4)]),
                color = funType.accent,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            // White text fails on the light family/friends accents (amber, teal),
            // so the label goes dark there; rose and violet keep white.
            val onAccent = if (funType.accent.luminance() > 0.35f) Color(0xFF0F0C20) else Color.White
            Button(
                onClick = { actions.onSendKiss(relId); onSent(); kissBurst++ },
                modifier = Modifier.padding(top = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = funType.accent),
            ) {
                Icon(Icons.Rounded.Favorite, null, tint = onAccent, modifier = Modifier.size(18.dp))
                Text(stringResource(funType.sendLabel), color = onAccent, modifier = Modifier.padding(start = 8.dp))
            }
            Text(
                pluralStringResource(if (funType.sendIsKiss) R.plurals.fun_kisses else R.plurals.fun_loves, kisses, kisses),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(notes[noteIndex % notes.size]),
                color = Color.White.copy(alpha = 0.85f),
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .clickable { noteIndex = (noteIndex + 1) % notes.size },
            )
            Text(
                stringResource(R.string.fun_note_hint),
                color = Color.White.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (kissBurst > 0) ConfettiBurst(kissBurst, modifier = Modifier.matchParentSize())
    }
    if (showDatePicker) {
        FunDatePickerDialog(
            current = lastMet ?: LocalDate.now().minusDays(2),
            title = R.string.fun_miss_set_date,
            onDismiss = { showDatePicker = false },
            onSave = { actions.onSetLastMet(it, relId); showDatePicker = false },
        )
    }
}

@Composable
private fun TimerBox(value: String, @StringRes label: Int) {
    Column(
        Modifier
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .width(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
        )
    }
}

/** Datumsauswahl wie in den Einstellungen (der DatePicker rechnet in UTC-Millisekunden) */
@Composable
private fun FunDatePickerDialog(
    current: LocalDate,
    @StringRes title: Int,
    onDismiss: () -> Unit,
    onSave: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onSave(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(state = state, title = { Text(stringResource(title), Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

/** Frage mit Ja und einem Nein-Knopf, der erst fleht und ab dem dritten Nein ausweicht */
@Composable
private fun AskStep(
    @StringRes question: Int,
    pleading: List<Int>,
    onYes: () -> Unit,
) {
    var noCount by remember { mutableStateOf(0) }
    var dodgeX by remember { mutableStateOf(0f) }
    var dodgeY by remember { mutableStateOf(0f) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(question),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        if (noCount > 0) {
            Text(
                stringResource(pleading[(noCount - 1).coerceAtMost(pleading.size - 1)]),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onYes) { Text(stringResource(R.string.fun_wizard_yes)) }
            Button(
                onClick = {
                    noCount++
                    if (noCount >= 3) {
                        dodgeX = (-100..100).random().toFloat()
                        dodgeY = (-28..28).random().toFloat()
                    }
                },
                modifier = Modifier.offset(x = dodgeX.dp, y = dodgeY.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.fun_wizard_no)) }
        }
    }
}

@Composable
private fun WizardDialog(@StringRes title: Int, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(24.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel)) }
                }
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun WizardNav(canNext: Boolean, onBack: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.fun_wizard_back)) }
        Button(onClick = onNext, enabled = canNext) { Text(stringResource(R.string.fun_wizard_next)) }
    }
}

private val pleadingLines = listOf(
    R.string.fun_no_1, R.string.fun_no_2, R.string.fun_no_3, R.string.fun_no_4, R.string.fun_no_5,
)

private val whoForOptions = listOf(
    "partner" to R.string.fun_who_partner,
    "family" to R.string.fun_who_family,
    "friends" to R.string.fun_who_friends,
    "others" to R.string.fun_who_others,
)

/** Namen der gewählten Beziehung für die Plan-Seite und die Überraschung */
private fun namesOf(settings: LoveSettings, relationshipId: String): String {
    val r = settings.relationships.firstOrNull { it.id == relationshipId } ?: settings.relationship
    return settings.namesOf(r)
}

/** Erster Schritt aller Spaß-Abläufe: für wen ist das — dann welche Beziehung */
@Composable
private fun WhoForStep(
    settings: LoveSettings,
    category: String?,
    onCategory: (String) -> Unit,
    relationshipId: String,
    onRelationship: (String) -> Unit,
) {
    Text(stringResource(R.string.fun_who_title), style = MaterialTheme.typography.titleMedium)
    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        whoForOptions.forEach { (id, label) ->
            FilterChip(
                selected = category == id,
                onClick = { onCategory(id) },
                label = { Text(stringResource(label)) },
            )
        }
    }
    if (settings.relationships.size > 1) {
        Text(
            stringResource(R.string.fun_who_pick),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 20.dp),
        )
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            settings.relationships.forEach { r ->
                FilterChip(
                    selected = relationshipId == r.id,
                    onClick = { onRelationship(r.id) },
                    label = { Text(settings.namesOf(r)) },
                )
            }
        }
    }
}

/** Uhrzeit frei wählen (Material3 TimePicker im Dialog) */
@Composable
private fun TimePickerDialog(initial: LocalTime?, onDismiss: () -> Unit, onSave: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initial?.hour ?: 19,
        initialMinute = initial?.minute ?: 30,
        is24Hour = false,
    )
    Dialog(onDismissRequest = onDismiss) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.fun_wizard_pick_time), style = MaterialTheme.typography.titleLarge)
                TimePicker(state = state, modifier = Modifier.padding(top = 16.dp))
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = { onSave(LocalTime.of(state.hour, state.minute)) }) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}
/** Date planen (rund 4): der Absender stellt nur die Überraschungs-Box
 * zusammen — Nachricht + bis zu 3 Freischalt-Hinweise — und schickt sie.
 * Datum, Uhrzeit und Essen wählt der Partner auf der Plan-Seite, wenn er
 * den Link öffnet (docs/plan/index.html, Link aus [buildPlanLink]). Der
 * Absender wählt hier NICHTS mehr selbst. */
@Composable
internal fun DateWizard(
    settings: LoveSettings,
    /** Beziehung schon gewählt (aus der Überraschungs-Seite): dann ohne „Für wen“-Schritt */
    preselectedRelationshipId: String? = null,
    onSent: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var stage by remember { mutableStateOf(if (preselectedRelationshipId != null) 0 else -1) }
    var category by remember { mutableStateOf<String?>(null) }
    var forRelId by remember { mutableStateOf(preselectedRelationshipId ?: settings.relationship.id) }
    var message by remember { mutableStateOf("") }
    var hints by remember { mutableStateOf(listOf("", "", "")) }
    val context = LocalContext.current
    WizardDialog(R.string.fun_plan_date, onDismiss) {
        when (stage) {
            -1 -> {
                WhoForStep(settings, category, { category = it }, forRelId, { forRelId = it })
                WizardNav(canNext = category != null, onBack = onDismiss, onNext = { stage = 0 })
            }
            0 -> {
                Text(stringResource(R.string.fun_box_message), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(stringResource(R.string.fun_box_message_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    minLines = 2,
                    maxLines = 4,
                )
                Text(
                    stringResource(R.string.fun_box_hints),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                hints.forEachIndexed { i, hint ->
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { value ->
                            hints = hints.toMutableList().also { list -> list[i] = value }
                        },
                        label = { Text(context.getString(R.string.fun_box_hint, i + 1)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                    )
                }
                Text(
                    stringResource(R.string.fun_r3_plan_date_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 12.dp),
                )
                WizardNav(
                    canNext = true,
                    onBack = { if (preselectedRelationshipId != null) onDismiss() else stage = -1 },
                    onNext = { stage = 1 },
                )
            }
            else -> {
                val link = buildPlanLink(
                    "date",
                    namesOf(settings, forRelId),
                    null, null, null, null,
                    message.trim().takeIf { it.isNotBlank() },
                    hints,
                )
                val shareMessage = context.getString(R.string.fun_date_share_link, link)
                val hintCount = hints.count { it.isNotBlank() }
                Card(
                    colors = CardDefaults.cardColors(containerColor = FunBoxColor),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(
                            stringResource(R.string.fun_wizard_summary),
                            color = Color.Black,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            context.getString(R.string.fun_box_for, namesOf(settings, forRelId)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Black.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        if (message.isNotBlank()) {
                            Text(
                                "“$message”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black.copy(alpha = 0.75f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        if (hintCount > 0) {
                            Text(
                                context.getString(R.string.fun_box_hints_count, hintCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black.copy(alpha = 0.75f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Text(
                            link,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Text(
                            stringResource(R.string.fun_r3_plan_partner_chooses),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.fun_wizard_done)) }
                    Button(
                        onClick = { shareText(context, shareMessage); onSent() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(R.string.fun_wizard_share),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                SendViaLinks(settings, forRelId, shareMessage, onSend = onSent)
            }
        }
    }
}

/** Reise planen (rund 4): wie [DateWizard] — der Absender stellt nur die
 * Überraschungs-Box zusammen (Nachricht + Hinweise) und schickt sie. Ort
 * und Datum wählt der Partner auf der Plan-Seite. Der Absender wählt hier
 * NICHTS mehr selbst. */
@Composable
internal fun TripWizard(
    settings: LoveSettings,
    /** Beziehung schon gewählt (aus der Überraschungs-Seite): dann ohne „Für wen“-Schritt */
    preselectedRelationshipId: String? = null,
    onSent: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var stage by remember { mutableStateOf(if (preselectedRelationshipId != null) 0 else -1) }
    var category by remember { mutableStateOf<String?>(null) }
    var forRelId by remember { mutableStateOf(preselectedRelationshipId ?: settings.relationship.id) }
    var message by remember { mutableStateOf("") }
    var hints by remember { mutableStateOf(listOf("", "", "")) }
    val context = LocalContext.current
    WizardDialog(R.string.fun_plan_trip, onDismiss) {
        when (stage) {
            -1 -> {
                WhoForStep(settings, category, { category = it }, forRelId, { forRelId = it })
                WizardNav(canNext = category != null, onBack = onDismiss, onNext = { stage = 0 })
            }
            0 -> {
                Text(stringResource(R.string.fun_box_message), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(stringResource(R.string.fun_box_message_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    minLines = 2,
                    maxLines = 4,
                )
                Text(
                    stringResource(R.string.fun_box_hints),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                hints.forEachIndexed { i, hint ->
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { value ->
                            hints = hints.toMutableList().also { list -> list[i] = value }
                        },
                        label = { Text(context.getString(R.string.fun_box_hint, i + 1)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                    )
                }
                Text(
                    stringResource(R.string.fun_r3_plan_trip_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 12.dp),
                )
                WizardNav(
                    canNext = true,
                    onBack = { if (preselectedRelationshipId != null) onDismiss() else stage = -1 },
                    onNext = { stage = 1 },
                )
            }
            else -> {
                val link = buildPlanLink(
                    "trip",
                    namesOf(settings, forRelId),
                    null, null, null, null,
                    message.trim().takeIf { it.isNotBlank() },
                    hints,
                )
                val shareMessage = context.getString(R.string.fun_trip_share_link, link)
                val hintCount = hints.count { it.isNotBlank() }
                Card(
                    colors = CardDefaults.cardColors(containerColor = FunBoxColor),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(
                            stringResource(R.string.fun_wizard_summary),
                            color = Color.Black,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            context.getString(R.string.fun_box_for, namesOf(settings, forRelId)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Black.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        if (message.isNotBlank()) {
                            Text(
                                "“$message”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black.copy(alpha = 0.75f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        if (hintCount > 0) {
                            Text(
                                context.getString(R.string.fun_box_hints_count, hintCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black.copy(alpha = 0.75f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Text(
                            link,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Text(
                            stringResource(R.string.fun_r3_plan_partner_chooses),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.fun_wizard_done)) }
                    Button(
                        onClick = { shareText(context, shareMessage); onSent() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(R.string.fun_wizard_share),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                SendViaLinks(settings, forRelId, shareMessage, onSend = onSent)
            }
        }
    }
}

/** Überraschung schreiben: für wen → Anlass wählen, Nachricht schreiben, an das andere Handy schicken */
@Composable
internal fun SurpriseComposer(
    settings: LoveSettings,
    pairedIds: Set<String>,
    actions: FunActions,
    /** Beziehung schon gewählt (aus der Überraschungs-Seite): dann ohne „Für wen“-Schritt */
    preselectedRelationshipId: String? = null,
    /** Anlass schon gewählt (aus der Überraschungs-Seite): dann schon vorausgewählt */
    preselectedOccasion: String? = null,
    onSent: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var stage by remember { mutableStateOf(if (preselectedRelationshipId != null) 0 else -1) }
    var category by remember { mutableStateOf<String?>(null) }
    var forRelId by remember { mutableStateOf(preselectedRelationshipId ?: settings.relationship.id) }
    var occasion by remember { mutableStateOf(preselectedOccasion ?: SurpriseOccasions.JUST_BECAUSE) }
    var customOccasion by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    // Round 5: unlock hints for the surprise page, like the plan wizards.
    var hints by remember { mutableStateOf(listOf("", "", "")) }
    var sent by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isPaired = pairedIds.contains(forRelId)
    WizardDialog(R.string.fun_surprise_send, onDismiss) {
        when (stage) {
            -1 -> {
                WhoForStep(settings, category, { category = it }, forRelId, { forRelId = it })
                WizardNav(canNext = category != null, onBack = onDismiss, onNext = { stage = 0 })
            }
            else -> if (sent) {
                // Round 5: the partner opens a LINK, plays the fun tricks
                // there, and sets a date or plans a trip — so the sent text
                // is the surprise link, not the plain message.
                val finalOccasion = if (occasion == SurpriseOccasions.CUSTOM) {
                    customOccasion.trim().take(40).ifBlank { SurpriseOccasions.JUST_BECAUSE }
                } else {
                    occasion
                }
                val fromName = settings.people.firstOrNull { it.isUser }?.name
                val link = buildSurpriseLink(finalOccasion, message.trim(), hints, fromName)
                Text(
                    stringResource(R.string.fun_surprise_sent),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    link,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    stringResource(R.string.fun_surprise_link_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                val shareMessage = context.getString(R.string.fun_surprise_share_link, link)
                SendViaLinks(settings, forRelId, shareMessage)
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { shareText(context, shareMessage) },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.fun_send_share)) }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fun_wizard_done))
                    }
                }
            } else {
                Text(stringResource(R.string.fun_surprise_occasion), style = MaterialTheme.typography.titleMedium)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (SurpriseOccasions.ALL + SurpriseOccasions.CUSTOM).forEach { occ ->
                        FilterChip(
                            selected = occasion == occ,
                            onClick = { occasion = occ },
                            label = { Text(occasionTitle(occ)) },
                        )
                    }
                }
                if (occasion == SurpriseOccasions.CUSTOM) {
                    OutlinedTextField(
                        value = customOccasion,
                        onValueChange = { if (it.length <= 40) customOccasion = it },
                        label = { Text(stringResource(R.string.fun_surprise_custom_occasion)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 500) message = it },
                    label = { Text(stringResource(R.string.fun_surprise_message)) },
                    placeholder = { Text(stringResource(R.string.fun_surprise_message_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    minLines = 3,
                )
                Text(
                    stringResource(R.string.fun_box_hints),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                hints.forEachIndexed { i, hint ->
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { value ->
                            hints = hints.toMutableList().also { list -> list[i] = value }
                        },
                        label = { Text(context.getString(R.string.fun_box_hint, i + 1)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                    )
                }
                if (!isPaired) {
                    Text(
                        stringResource(R.string.fun_surprise_not_paired),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Button(
                    onClick = {
                        val finalOccasion = if (occasion == SurpriseOccasions.CUSTOM) {
                            customOccasion.trim().take(40).ifBlank { SurpriseOccasions.JUST_BECAUSE }
                        } else {
                            occasion
                        }
                        actions.onSendSurprise(
                            Surprise(relationshipId = forRelId, occasion = finalOccasion, message = message.trim(), from = null),
                            forRelId,
                        )
                        onSent()
                        sent = true
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                ) { Text(stringResource(R.string.fun_surprise_send_button)) }
            }
        }
    }
}

/** Empfangene Überraschung öffnen: erst spielen, dann die Nachricht — mit Konfetti */
@Composable
private fun SurpriseReveal(surprise: Surprise, settings: LoveSettings, onKeep: () -> Unit, onDismiss: () -> Unit) {
    var opened by remember { mutableStateOf(false) }
    var burst by remember { mutableStateOf(0) }
    val fromName = surprise.from?.let { settings.person(it)?.name }
    Dialog(onDismissRequest = onDismiss) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🎁", style = MaterialTheme.typography.displayMedium)
                    Text(
                        stringResource(R.string.fun_reveal_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (fromName != null) {
                        Text(
                            stringResource(R.string.fun_reveal_from, fromName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (!opened) {
                        AskStep(R.string.fun_reveal_q, pleadingLines) { opened = true; burst++ }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(FunBoxColor),
                        ) {
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                                Text(
                                    occasionTitle(surprise.occasion),
                                    color = Color.Black,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    surprise.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.Black.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                        Button(onClick = onKeep, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                            Text(stringResource(R.string.fun_reveal_keep))
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.cancel))
                }
                if (burst > 0) ConfettiBurst(burst, modifier = Modifier.matchParentSize())
            }
        }
    }
}

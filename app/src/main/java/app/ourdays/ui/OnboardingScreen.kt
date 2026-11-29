package app.ourdays.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import ourdays.app.R
import app.ourdays.data.Texts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ourdays.data.LoveSettings
import app.ourdays.data.MAX_PEOPLE
import app.ourdays.data.Premium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.IconButton
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private const val STEPS = 5

/** Einrichtung beim ersten Start: Namen, Datum, Foto, Mitteilungen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    onNames: (List<String>) -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onPickPhoto: () -> Unit,
    onAdjustPhoto: () -> Unit,
    onPreset: (Int) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onNotifyTime: (Int, Int) -> Unit,
    onFinish: () -> Unit,
    onStartTime: (LocalTime?) -> Unit,
    step: Int,
    onStep: (Int) -> Unit,
    /** Daten aus einer Sicherungsdatei laden, z. B. auf einem neuen Handy */
    onRestoreBackup: (() -> Unit)? = null,
    /** Sicherung aus Google Drive wiederherstellen (eigene Seite mit Anmeldung) */
    onRestoreFromDrive: (() -> Unit)? = null,
    /** Mit einem Partner verbinden, der die App schon eingerichtet hat (Koppeln + Abgleich-Datei öffnen) */
    onSyncWithPartner: (() -> Unit)? = null,
) {
    // Alle Namen; mit „Weitere Person“ kommen Felder dazu (Poly-Modus)
    var names by rememberSaveable { mutableStateOf(ArrayList(settings.people.map { it.name })) }
    var restoreChoice by rememberSaveable { mutableStateOf(false) }
    var presets by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Kostenlose Grenze auch schon beim ersten Einrichten: höchstens 3 Namen
    val premiumFlow = remember(context) { Premium.isPremiumFlow(context) }
    val isPremium by premiumFlow.collectAsState(initial = false)
    var premiumLimit by remember { mutableStateOf(false) }
    val date = rememberDatePickerState(
        initialSelectedDateMillis = settings.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )

    BackHandler(enabled = step > 0) { onStep(step - 1) }

    fun next() {
        when (step) {
            1 -> onNames(names)
            2 -> date.selectedDateMillis?.let {
                onStartDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
            }
        }
        if (step == STEPS - 1) onFinish() else onStep(step + 1)
    }

    val progress by animateFloatAsState((step + 1f) / STEPS, label = "progress")

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        if (step > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { dir * it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -dir * it / 3 } + fadeOut())
            },
            label = "step",
            modifier = Modifier.weight(1f),
        ) { s ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (s) {
                    0 -> Welcome()
                    1 -> Step(stringResource(R.string.ob_names_title), stringResource(R.string.ob_names_sub)) {
                        val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                        names.forEachIndexed { i, name ->
                            if (i > 0) Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                name,
                                { value -> names = ArrayList(names).apply { set(i, value) } },
                                label = { Text(stringResource(R.string.name_n, i + 1)) },
                                singleLine = true,
                                keyboardOptions = caps,
                                trailingIcon = if (i >= 2) {
                                    {
                                        IconButton(onClick = { names = ArrayList(names).apply { removeAt(i) } }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.remove))
                                        }
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (names.size < MAX_PEOPLE) {
                            TextButton(
                                onClick = {
                                    if (Premium.canAddPerson(names.size, isPremium)) {
                                        names = ArrayList(names).apply { add("") }
                                    } else {
                                        premiumLimit = true
                                    }
                                },
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Icon(Icons.Rounded.PersonAdd, null)
                                Text(stringResource(R.string.add_person), Modifier.padding(start = 8.dp))
                            }
                        }
                        Text(
                            stringResource(R.string.ob_names_poly_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    2 -> Step(stringResource(R.string.ob_date_title), stringResource(R.string.ob_date_sub)) {
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) { DatePicker(state = date, title = null, headline = null, showModeToggle = true) }
                        FilledTonalButton(
                            onClick = { startTime = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null)
                            Text(
                                settings.startTime?.let { stringResource(R.string.time_label, Texts.time(context, it)) }
                                    ?: stringResource(R.string.add_time_optional),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    3 -> Step(stringResource(R.string.ob_photo_title), stringResource(R.string.ob_photo_sub)) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.75f)
                                .aspectRatio(0.8f)
                                .clip(RoundedCornerShape(28.dp)),
                        ) {
                            CouplePhoto(settings, Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(PhotoScrim),
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null)
                            Text(stringResource(R.string.pick_photo), Modifier.padding(start = 8.dp))
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(onClick = { presets = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Collections, null)
                                Text(stringResource(R.string.presets_short), Modifier.padding(start = 8.dp))
                            }
                            if (settings.photoPath != null) {
                                FilledTonalButton(onClick = onAdjustPhoto, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.OpenWith, null)
                                    Text(stringResource(R.string.adjust), Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                    else -> Step(
                        stringResource(R.string.ob_notify_title),
                        stringResource(R.string.ob_notify_sub),
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp),
                        )
                        Spacer(Modifier.height(24.dp))
                        if (settings.notificationsEnabled && notificationsAllowed) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.notifications_on), Modifier.padding(start = 8.dp))
                            }
                        } else {
                            Button(onClick = { onNotifications(true) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.allow_notifications))
                            }
                        }
                        FilledTonalButton(
                            onClick = { time = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null)
                            Text(
                                stringResource(
                                    R.string.time_label,
                                    Texts.time(context, LocalTime.of(settings.notifyHour, settings.notifyMinute)),
                                ),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        if (step == 0) {
            // Erste Seite: zwei gleich große Knöpfe untereinander, Loslegen oben,
            // darunter alles aus einer Sicherung zurückholen (neues Handy oder neu installiert)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = ::next, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.lets_go))
                }
                if (onSyncWithPartner != null) {
                    OutlinedButton(onClick = onSyncWithPartner, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(Icons.Rounded.Sync, null, Modifier.size(20.dp))
                        Text(stringResource(R.string.welcome_sync_partner), Modifier.padding(start = 8.dp))
                    }
                }
                if (onRestoreBackup != null) {
                    OutlinedButton(onClick = { restoreChoice = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(20.dp))
                        Text(stringResource(R.string.backup_restore_onboarding), Modifier.padding(start = 8.dp))
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Namen und Datum sind Pflicht, nur das Foto kann warten
                if (step == 3) {
                    TextButton(onClick = { onStep(step + 1) }) { Text(stringResource(R.string.skip)) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = ::next,
                    enabled = step != 1 || names.count { it.isNotBlank() } >= 2,
                ) {
                    Text(if (step == STEPS - 1) stringResource(R.string.done) else stringResource(R.string.next))
                }
            }
        }
    }

    if (restoreChoice) {
        AlertDialog(
            onDismissRequest = { restoreChoice = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { restoreChoice = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.backup_restore_onboarding)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { restoreChoice = false; onRestoreBackup?.invoke() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Description, null, Modifier.size(20.dp))
                        Text(stringResource(R.string.backup_restore_from_device), Modifier.padding(start = 8.dp))
                    }
                    if (onRestoreFromDrive != null) {
                        Button(
                            onClick = { restoreChoice = false; onRestoreFromDrive() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Cloud, null, Modifier.size(20.dp))
                            Text(stringResource(R.string.backup_restore_from_online), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
        )
    }

    if (presets) {
        PresetDialog(settings.presetIndex, onDismiss = { presets = false }) {
            onPreset(it)
            presets = false
        }
    }
    if (time) {
        TimeDialog(
            stringResource(R.string.notify_time_title),
            LocalTime.of(settings.notifyHour, settings.notifyMinute),
            onDismiss = { time = false },
        ) {
            onNotifyTime(it.hour, it.minute)
            time = false
        }
    }
    if (startTime) {
        TimeDialog(
            stringResource(R.string.start_time_optional),
            settings.startTime,
            onDismiss = { startTime = false },
            onClear = {
                onStartTime(null)
                startTime = false
            },
        ) {
            onStartTime(it)
            startTime = false
        }
    }

    // Kostenlose Grenze beim Hinzufügen erreicht: dieselbe Meldung wie in den Einstellungen.
    // Einlösen gibt es erst in den Einstellungen (Premium-Seite) nach dem Einrichten.
    if (premiumLimit) {
        AlertDialog(
            onDismissRequest = { premiumLimit = false },
            icon = { Icon(Icons.Rounded.CardGiftcard, null) },
            title = { Text(stringResource(R.string.premium_title)) },
            text = { Text(stringResource(R.string.premium_limit_people)) },
            confirmButton = {
                TextButton(onClick = { premiumLimit = false }) { Text(stringResource(R.string.premium_redeem_button)) }
            },
            dismissButton = { TextButton(onClick = { premiumLimit = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Eigene Seite zum Wiederherstellen aus der Cloud — direkt vom Willkommen-Bildschirm. */
@Composable
fun CloudRestoreScreen(onBack: () -> Unit, onRestored: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            CloudBackupScreen(restoreOnly = true, onRestored = onRestored, onRestoreBack = onBack)
        }
    }
}

@Composable
private fun Welcome() {
    Spacer(Modifier.height(96.dp))
    Box(
        Modifier
            .size(160.dp)
            .clip(RoundedCornerShape(48.dp))
            .background(Presets[0].brush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_heart),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(96.dp),
        )
    }
    Text(
        stringResource(R.string.welcome),
        style = MaterialTheme.typography.displayMedium,
        modifier = Modifier.padding(top = 40.dp),
    )
    Text(
        stringResource(R.string.welcome_sub),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
    )
}

@Composable
private fun Step(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 24.dp),
    )
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
}

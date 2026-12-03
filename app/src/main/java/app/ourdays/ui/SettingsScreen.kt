package app.ourdays.ui

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.ourdays.data.LoveSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import ourdays.app.BuildConfig
import ourdays.app.R
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import app.ourdays.data.Texts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import app.ourdays.data.REMIND_OPTIONS
import app.ourdays.data.AutoBackup
import app.ourdays.data.Premium
import app.ourdays.billing.BuyResult
import app.ourdays.billing.unlockPremium
import app.ourdays.cloud.RedeemClient
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Slideshow
import app.ourdays.data.MAX_SLIDES
import coil3.compose.AsyncImage
import java.io.File
import app.ourdays.AppLanguage
import app.ourdays.data.MAX_PEOPLE
import app.ourdays.data.MAX_RELATIONSHIPS
import app.ourdays.data.Names
import app.ourdays.data.Person
import app.ourdays.data.Pairing
import androidx.compose.material.icons.rounded.Sync
import app.ourdays.data.Relationship
import app.ourdays.data.newId
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalConfiguration
import app.ourdays.data.Distance
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    onBack: () -> Unit = {},
    onPickPhoto: () -> Unit = {},
    /** Foto für eine bestimmte Beziehung wählen (null = für alle zusammen) */
    onPickPhotoFor: (String?) -> Unit = {},
    /** Eigenes Foto einer Beziehung entfernen (danach gilt wieder das gemeinsame Foto) */
    onRemovePhoto: (String) -> Unit = {},
    onPreset: (Int) -> Unit = {},
    /** Nur Hintergrundmotiv wechseln (Theme-Dialog) — löscht das Foto nicht (s. setBackgroundPreset) */
    onBackgroundPreset: (Int) -> Unit = onPreset,
    onResetPhoto: () -> Unit = {},
    onNotifications: (Boolean) -> Unit = {},
    onNotifyTime: (Int, Int) -> Unit = { _, _ -> },
    onRemindBefore: (Int) -> Unit = {},
    onTestNotification: () -> Unit = {},
    onAddWidget: () -> Unit = {},
    /**
     * Ein bestimmtes Widget aus der Widget-Auswahl anpinnen (Schlüssel aus [widgetPickerItems]).
     * Solange der Aufrufer nichts Eigenes übergibt, fällt es auf [onAddWidget] zurück
     * (bisher: nur die Liebeskarte).
     */
    onAddWidgetFor: (String) -> Unit = { onAddWidget() },
    /** Kein Knopf mehr in den Einstellungen (Abschnitt Appearance) — der Editor
     *  selbst lebt weiter und wird von der Einrichtung aus erreicht */
    onAdjustPhoto: () -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
    onResetAll: () -> Unit = {},
    onUpdateCheck: (Boolean) -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onShowMoments: (Boolean) -> Unit = {},
    onShowLive: (Boolean) -> Unit = {},
    onShowFun: (Boolean) -> Unit = {},
    onShowFacts: (Boolean) -> Unit = {},
    onCelebrate: (Boolean) -> Unit = {},
    /** Download-Fortschritt eines Updates in Prozent (-1 = unbekannt), null = kein Download */
    updateProgress: Int? = null,
    onOpenLicenses: () -> Unit = {},
    /** Diashow-Fotos für eine Beziehung hinzufügen (null = gemeinsame Diashow) */
    onAddSlidesFor: (String?) -> Unit = {},
    /** Ein Diashow-Foto entfernen (null = gemeinsame Diashow) */
    onRemoveSlideFor: (String?, String) -> Unit = { _, _ -> },
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    /** Automatische Sicherung, null = aus */
    autoBackup: AutoBackup.State? = null,
    onAutoBackup: (Boolean) -> Unit = {},
    onShowChangelog: (Boolean) -> Unit = {},
    /** Neuigkeiten dieser Version zeigen */
    onOpenChangelog: () -> Unit = {},
    /** Gewählte App-Sprache, "" = wie das Handy */
    language: String = "",
    onLanguage: (String) -> Unit = {},
    onSavePerson: (Person, android.net.Uri?, android.net.Uri?) -> Unit = { _, _, _ -> },
    onDeletePerson: (String) -> Unit = {},
    onSaveRelationship: (Relationship) -> Unit = {},
    onDeleteRelationship: (String) -> Unit = {},
    onWidgetRelationship: (String) -> Unit = {},
    onDiscreet: (Boolean) -> Unit = {},
    onFont: (String) -> Unit = {},
    /** Ein Motiv wählen: Farbschema und Hintergrund in einem Schritt (Theme-Dialog) */
    onThemeWithPreset: (String, Int) -> Unit = { _, _ -> },
    /** App-Sperre mit Fingerabdruck, Gesicht oder PIN */
    appLock: Boolean = false,
    onAppLock: (Boolean) -> Unit = {},
    /** Kopplungen für den Abgleich, Beziehungs-ID → Kopplung, leer = nicht gekoppelt */
    pairings: Map<String, Pairing> = emptyMap(),
    sync: SyncActions = SyncActions(),
    /** Geöffnete Unterseite beim Start (für Tests), null = Übersicht */
    initialPage: SettingsPage? = null,
) {
    var dialog by remember { mutableStateOf<String?>(null) }
    /** Beziehung, deren Diashow gerade bearbeitet wird (null = gemeinsame Diashow) */
    var slidesFor by remember { mutableStateOf<String?>(null) }
    var page by rememberSaveable { mutableStateOf(initialPage) }
    /** "person"/"relationship", wenn die kostenlose Grenze beim Hinzufügen erreicht ist */
    var premiumLimit by remember { mutableStateOf<String?>(null) }
    /** Premium gibt es in GitHub-/F-Droid-Builds gar nicht — dort erscheint nichts davon */
    val premiumAvailable = Premium.isPremiumAvailable()
    val context = LocalContext.current
    val premiumFlow = remember(context) { Premium.isPremiumFlow(context) }
    val isPremium by premiumFlow.collectAsState(initial = false)
    BackHandler(enabled = page != null) { page = null }
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    // Round 8: the bar stays pinned. exitUntilCollapsed made the Scaffold
    // content padding animate while scrolling, so the list jumped and rows
    // clipped at the bottom edge before the list reached its end.
    val scroll = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(page?.title ?: R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = { if (page != null) page = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        // Jede Seite startet oben
        key(page) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (page) {
                    null -> Overview(
                        settings,
                        notificationsAllowed,
                        pairings,
                        appLock = appLock,
                        languageLabel = languageLabel(language),
                        onLanguage = { dialog = "language" },
                        onOpen = { page = it },
                        isPremium = isPremium,
                        premiumAvailable = premiumAvailable,
                    )
                    SettingsPage.Couple -> {
                        if (!settings.isPoly) {
                            Text(
                                stringResource(R.string.poly_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        // Round 5: people and relationships look like the Fun
                        // section — cream FunBox cards, no list container.
                        Text(
                            stringResource(R.string.section_people).uppercase(),
                            style = LabelCaps,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                        settings.people.forEach { p ->
                            MissYouPersonCard(
                                p,
                                onPick = { id -> dialog = "person:$id" },
                                showCover = false,
                                userClickable = true,
                            )
                        }
                        if (settings.people.size < MAX_PEOPLE) {
                            FunBox(
                                Icons.Rounded.PersonAdd,
                                stringResource(R.string.add_person),
                                "",
                                onClick = {
                                    if (Premium.canAddPerson(settings.people.size, isPremium)) dialog = "person:"
                                    else premiumLimit = "person"
                                },
                            )
                        }
                        Text(
                            stringResource(R.string.section_relationships).uppercase(),
                            style = LabelCaps,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                        settings.relationships.forEach { r ->
                            FunBox(
                                Icons.Rounded.Favorite,
                                settings.namesOf(r),
                                listOfNotNull(
                                    r.label.ifBlank { null },
                                    if (r.distance) stringResource(R.string.distance_mode) else null,
                                    stringResource(R.string.together_since_long, Texts.mediumDate(r.startDate)),
                                ).joinToString(" · "),
                                iconTint = Color(0xFFFF4D8D),
                                onClick = { dialog = "rel:${r.id}" },
                            )
                        }
                        if (settings.relationships.size < MAX_RELATIONSHIPS) {
                            FunBox(
                                Icons.Rounded.Add,
                                stringResource(R.string.add_relationship),
                                "",
                                onClick = {
                                    if (Premium.canAddRelationship(settings.relationships.size, isPremium)) dialog = "rel:"
                                    else premiumLimit = "relationship"
                                },
                            )
                        }
                    }
                    SettingsPage.Photo -> Section(null) {
                        Row(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.pick_own_photo), null) { dialog = "photo_for" }
                        Divider()
                        Row(Icons.Rounded.RestartAlt, stringResource(R.string.reset_photo), null, onClick = onResetPhoto)
                        Divider()
                        Row(Icons.Rounded.TextFields, stringResource(R.string.font_title), AppFonts.find(settings.font).label()) { dialog = "font" }
                        Divider()
                        Row(
                            Icons.Rounded.Palette,
                            stringResource(R.string.theme_title),
                            stringResource(AppThemes.find(settings.theme).label) + ", " +
                                stringResource(Presets.getOrElse(settings.presetIndex) { Presets[0] }.name),
                        ) { dialog = "theme" }
                    }
                    SettingsPage.Privacy -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.discreet)) },
                            supportingContent = { Text(stringResource(R.string.discreet_summary)) },
                            leadingContent = { Icon(Icons.Rounded.VisibilityOff, null) },
                            trailingContent = { Switch(checked = settings.discreet, onCheckedChange = onDiscreet) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onDiscreet(!settings.discreet) },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.app_lock)) },
                            supportingContent = { Text(stringResource(R.string.app_lock_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Lock, null) },
                            trailingContent = { Switch(checked = appLock, onCheckedChange = onAppLock) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onAppLock(!appLock) },
                        )
                    }
                    SettingsPage.Notifications -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.notify_special)) },
                            supportingContent = {
                                Text(
                                    if (settings.notificationsEnabled && !notificationsAllowed) {
                                        stringResource(R.string.notify_blocked)
                                    } else {
                                        stringResource(R.string.notify_summary)
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Rounded.NotificationsActive, null) },
                            trailingContent = {
                                Switch(checked = settings.notificationsEnabled, onCheckedChange = onNotifications)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onNotifications(!settings.notificationsEnabled) },
                        )
                        if (settings.notificationsEnabled) {
                            Divider()
                            Row(
                                Icons.Rounded.Schedule,
                                stringResource(R.string.notify_time),
                                Texts.time(context, LocalTime.of(settings.notifyHour, settings.notifyMinute)),
                            ) { dialog = "time" }
                            Divider()
                            Row(
                                Icons.Rounded.Alarm,
                                stringResource(R.string.remind_before),
                                stringResource(remindLabel(settings.remindBefore)),
                            ) { dialog = "remind" }
                            Divider()
                            Row(Icons.Rounded.Send, stringResource(R.string.send_test), null, onClick = onTestNotification)
                        }
                    }
                    SettingsPage.Home -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.moments_show)) },
                            supportingContent = { Text(stringResource(R.string.moments_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.AutoStories, null) },
                            trailingContent = { Switch(checked = settings.showMoments, onCheckedChange = onShowMoments) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onShowMoments(!settings.showMoments) },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.live_show)) },
                            supportingContent = { Text(stringResource(R.string.live_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Timer, null) },
                            trailingContent = { Switch(checked = settings.showLive, onCheckedChange = onShowLive) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onShowLive(!settings.showLive) },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.fun_show)) },
                            supportingContent = { Text(stringResource(R.string.fun_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.CardGiftcard, null) },
                            trailingContent = { Switch(checked = settings.showFun, onCheckedChange = onShowFun) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onShowFun(!settings.showFun) },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.facts_show)) },
                            supportingContent = { Text(stringResource(R.string.facts_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Calculate, null) },
                            trailingContent = { Switch(checked = settings.showFacts, onCheckedChange = onShowFacts) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onShowFacts(!settings.showFacts) },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.celebrate_show)) },
                            supportingContent = { Text(stringResource(R.string.celebrate_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Celebration, null) },
                            trailingContent = { Switch(checked = settings.celebrate, onCheckedChange = onCelebrate) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onCelebrate(!settings.celebrate) },
                        )
                        Divider()
                        Row(Icons.Rounded.Widgets, stringResource(R.string.add_widget), null, onClick = { dialog = "widgets" })
                    }
                    SettingsPage.Sync -> SyncPage(settings, pairings, sync)
                    SettingsPage.Cloud -> CloudBackupScreen()
                    SettingsPage.Backup -> {
                        Section(stringResource(R.string.backup_local_title)) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.backup_export)) },
                                supportingContent = { Text(stringResource(R.string.backup_export_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Backup, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(onClick = onExportBackup),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.backup_import)) },
                                supportingContent = { Text(stringResource(R.string.backup_import_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Restore, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "import" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.backup_auto)) },
                                supportingContent = {
                                    Text(
                                        when {
                                            autoBackup == null -> stringResource(R.string.backup_auto_summary)
                                            autoBackup.last > 0 -> stringResource(
                                                R.string.backup_auto_last,
                                                autoBackup.folderName,
                                                Texts.mediumDate(
                                                    java.time.Instant.ofEpochMilli(autoBackup.last).atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                                                ),
                                            )
                                            else -> stringResource(R.string.backup_auto_folder, autoBackup.folderName)
                                        },
                                    )
                                },
                                leadingContent = { Icon(Icons.Rounded.EventRepeat, null) },
                                trailingContent = { Switch(checked = autoBackup != null, onCheckedChange = onAutoBackup) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onAutoBackup(autoBackup == null) },
                            )
                        }
                        // Cloud-Sicherung (Telegram und Google Drive) ist Premium und wohnt
                        // hier statt als eigener Eintrag in der Übersicht; ohne Premium
                        // erscheint dieser Abschnitt gar nicht.
                        if (premiumAvailable) {
                            Section(stringResource(R.string.cloud_title)) {
                                if (isPremium) {
                                    ListItem(
                                        headlineContent = { Text(stringResource(R.string.cloud_title)) },
                                        supportingContent = { Text(cloudBackupSummary()) },
                                        leadingContent = { Icon(Icons.Rounded.CloudUpload, null) },
                                        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        modifier = Modifier.clickable { page = SettingsPage.Cloud },
                                    )
                                } else {
                                    ListItem(
                                        headlineContent = { Text(stringResource(R.string.cloud_title)) },
                                        supportingContent = { Text(stringResource(R.string.premium_cloud_locked)) },
                                        leadingContent = { Icon(Icons.Rounded.Lock, null) },
                                        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        modifier = Modifier.clickable { page = SettingsPage.Premium },
                                    )
                                }
                            }
                        }
                    }
                    SettingsPage.Premium -> RedeemPage(isPremium = isPremium)
                    SettingsPage.About -> {
                        if (BuildConfig.UPDATE_CHECK) {
                            Section(stringResource(R.string.section_updates)) {
                            // Nach einem Update kann noch die alte Meldung gespeichert sein
                            if (settings.updateVersion != null &&
                                app.ourdays.update.UpdateChecker.isNewer(settings.updateVersion, BuildConfig.VERSION_NAME)
                            ) {
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            stringResource(R.string.update_available, settings.updateVersion),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when {
                                                updateProgress == null -> stringResource(R.string.update_tap_to_open)
                                                updateProgress < 0 -> stringResource(R.string.update_downloading)
                                                else -> stringResource(R.string.update_downloading_percent, updateProgress)
                                            },
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(enabled = updateProgress == null, onClick = onOpenUpdate),
                                )
                                Divider()
                            }
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.update_auto)) },
                                supportingContent = { Text(stringResource(R.string.update_auto_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Update, null) },
                                trailingContent = { Switch(checked = settings.updateCheck, onCheckedChange = onUpdateCheck) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onUpdateCheck(!settings.updateCheck) },
                            )
                            Divider()
                            Row(Icons.Rounded.Refresh, stringResource(R.string.update_check_now), null, onClick = onCheckUpdates)
                            }
                        }
                        Section(if (BuildConfig.UPDATE_CHECK) stringResource(R.string.settings_about) else null) {
                            // "What's new after updates" only where the app has its own
                            // update flow (github / fdroid). On Play the Version row
                            // below already shows what's new, so the toggle is hidden.
                            if (BuildConfig.SHOW_CHANGELOG_TOGGLE) {
                                ListItem(
                                    headlineContent = { Text(stringResource(R.string.changelog_setting)) },
                                    supportingContent = { Text(stringResource(R.string.changelog_setting_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.NewReleases, null) },
                                    trailingContent = { Switch(checked = settings.showChangelog, onCheckedChange = onShowChangelog) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable { onShowChangelog(!settings.showChangelog) },
                                )
                                Divider()
                            }
                            Row(Icons.Rounded.Public, stringResource(R.string.website), null) { uri.openUri(Web.page("index", context)) }
                            Divider()
                            Row(Icons.Rounded.Shield, stringResource(R.string.privacy), null) { dialog = "privacy" }
                            Divider()
                            Row(Icons.Rounded.Gavel, stringResource(R.string.imprint), null) { uri.openUri(Web.page("imprint", context)) }
                            Divider()
                            Row(Icons.Rounded.Description, stringResource(R.string.licenses), null, onClick = onOpenLicenses)
                            Divider()
                            Row(
                                Icons.Rounded.Info,
                                stringResource(R.string.version),
                                stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.FLAVOR),
                                onClick = onOpenChangelog,
                            )
                        }
                    }
                    SettingsPage.Reset -> {
                        Text(
                            stringResource(R.string.reset_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.backup_export)) },
                                supportingContent = { Text(stringResource(R.string.reset_backup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Backup, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(onClick = onExportBackup),
                            )
                        }
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.restart_setup)) },
                                supportingContent = { Text(stringResource(R.string.restart_setup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.RestartAlt, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "restart" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.delete_all), color = MaterialTheme.colorScheme.error) },
                                supportingContent = { Text(stringResource(R.string.delete_all_summary)) },
                                leadingContent = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "reset" },
                            )
                        }
                    }
                }
                if (page == null) {
                    Spacer(Modifier.height(8.dp))
                    Credit()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    val current = dialog
    when {
        current == null -> {}
        current.startsWith("person:") -> {
            val id = current.removePrefix("person:")
            val fresh = remember(current) { Person(newId(), "") }
            PersonDialog(
                person = settings.person(id) ?: fresh,
                isNew = settings.person(id) == null,
                canDelete = settings.people.size > 2 && settings.person(id) != null,
                onDismiss = { dialog = null },
                onDelete = {
                    onDeletePerson(id)
                    dialog = null
                },
            ) { saved, profileUri, coverUri ->
                onSavePerson(saved, profileUri, coverUri)
                dialog = null
            }
        }
        current.startsWith("rel:") -> {
            val id = current.removePrefix("rel:")
            val existing = settings.relationships.firstOrNull { it.id == id }
            val fresh = remember(current) { Relationship(newId(), emptyList(), LocalDate.now()) }
            RelationshipDialog(
                settings = settings,
                relationship = existing ?: fresh,
                isNew = existing == null,
                onDismiss = { dialog = null },
                onDelete = {
                    onDeleteRelationship(id)
                    dialog = null
                },
                onWidget = onWidgetRelationship,
            ) {
                onSaveRelationship(it)
                dialog = null
            }
        }
        current == "widgets" -> WidgetPickerDialog(
            settings = settings,
            onDismiss = { dialog = null },
            onAddWidgetFor = onAddWidgetFor,
        )
    }
    when (current) {
        "remind" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Alarm, null) },
            title = { Text(stringResource(R.string.remind_before)) },
            text = {
                Column {
                    REMIND_OPTIONS.forEach { days ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = settings.remindBefore == days, role = Role.RadioButton) {
                                    onRemindBefore(days)
                                    dialog = null
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = settings.remindBefore == days, onClick = null)
                            Text(stringResource(remindLabel(days)), Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.close)) } },
        )
        "time" -> TimeDialog(
            stringResource(R.string.notify_time_title),
            LocalTime.of(settings.notifyHour, settings.notifyMinute),
            onDismiss = { dialog = null },
        ) {
            onNotifyTime(it.hour, it.minute)
            dialog = null
        }
        "reset" -> ResetDialog(onDismiss = { dialog = null }, onBackup = onExportBackup) {
            dialog = null
            onResetAll()
        }
        "restart" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.RestartAlt, null) },
            title = { Text(stringResource(R.string.restart_setup_question)) },
            text = { Text(stringResource(R.string.restart_setup_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onRestartOnboarding()
                }) { Text(stringResource(R.string.restart_setup_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
        "language" -> LanguageDialog(language, onDismiss = { dialog = null }) {
            dialog = null
            onLanguage(it)
        }
        "font" -> FontDialog(
            settings.font,
            isPremium = isPremium,
            premiumAvailable = premiumAvailable,
            onSelect = onFont,
            onLocked = {
                dialog = null
                page = SettingsPage.Premium
            },
            onDismiss = { dialog = null },
        )
        "theme" -> ThemeDialog(
            selected = settings.theme,
            presetIndex = settings.presetIndex,
            isPremium = isPremium,
            premiumAvailable = premiumAvailable,
            onSelect = onThemeWithPreset,
            onLocked = {
                dialog = null
                page = SettingsPage.Premium
            },
            onDismiss = { dialog = null },
        )
        // Foto wählen: für alle zusammen oder für eine einzelne Beziehung
        "photo_for" -> PhotoForDialog(
            settings = settings,
            onDismiss = { dialog = null },
            onPickPhotoFor = {
                dialog = null
                onPickPhotoFor(it)
            },
            onRemovePhoto = onRemovePhoto,
            onSlidesFor = {
                slidesFor = it
                dialog = "slides"
            },
        )
        "slides" -> SlidesDialog(
            slides = if (slidesFor == null) settings.slides else settings.slidesByRelationship[slidesFor].orEmpty(),
            subtitle = slidesFor?.let { id -> settings.relationships.firstOrNull { it.id == id }?.let { settings.namesOf(it) } },
            emptyText = if (slidesFor == null) R.string.slideshow_empty else R.string.slideshow_empty_own,
            onAdd = { onAddSlidesFor(slidesFor) },
            onRemove = { onRemoveSlideFor(slidesFor, it) },
            onDismiss = { dialog = null },
        )
        "import" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Restore, null) },
            title = { Text(stringResource(R.string.backup_import_question)) },
            text = { Text(stringResource(R.string.backup_import_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onImportBackup()
                }) { Text(stringResource(R.string.backup_import_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
        "privacy" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Shield, null) },
            title = { Text(stringResource(R.string.privacy)) },
            text = {
                Text(stringResource(R.string.privacy_text))
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
            dismissButton = {
                TextButton(onClick = { uri.openUri(Web.page("privacy", context)) }) { Text(stringResource(R.string.privacy_full)) }
            },
        )
    }
    // Kostenlose Grenze beim Hinzufügen erreicht: nur die Meldung, kein Kauf-Dialog
    premiumLimit?.let { kind ->
        AlertDialog(
            onDismissRequest = { premiumLimit = null },
            icon = { Icon(Icons.Rounded.CardGiftcard, null) },
            title = { Text(stringResource(R.string.premium_title)) },
            text = {
                Text(
                    stringResource(
                        if (kind == "person") R.string.premium_limit_people
                        else R.string.premium_limit_relationships,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    premiumLimit = null
                    page = SettingsPage.Premium
                }) { Text(stringResource(R.string.premium_get_button)) }
            },
            dismissButton = { TextButton(onClick = { premiumLimit = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Ganz unten in den Einstellungen */
@Composable
private fun Credit() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = MaterialTheme.typography.bodySmall
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text(stringResource(R.string.credit_before), style = style, color = color)
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = stringResource(R.string.credit_heart),
            tint = Color(0xFFFF5C77),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(14.dp),
        )
        Text(stringResource(R.string.credit_after), style = style, color = color)
    }
}

/** Unterseiten der Einstellungen */
/** Bereiche der Einstellungen, auf der Übersicht in Gruppen sortiert (Reihenfolge = Anzeige) */
enum class SettingsPage(
    @androidx.annotation.StringRes val title: Int,
    val icon: ImageVector,
    @androidx.annotation.StringRes val group: Int,
) {
    Premium(R.string.premium_title, Icons.Rounded.CardGiftcard, R.string.settings_group_love),
    Couple(R.string.settings_couple, Icons.Rounded.People, R.string.settings_group_love),
    Notifications(R.string.section_notifications, Icons.Rounded.NotificationsActive, R.string.settings_group_love),
    Photo(R.string.section_photo, Icons.Rounded.Palette, R.string.settings_group_app),
    Home(R.string.settings_home, Icons.Rounded.Dashboard, R.string.settings_group_app),
    Privacy(R.string.section_privacy, Icons.Rounded.Lock, R.string.settings_group_app),
    Backup(R.string.section_backup, Icons.Rounded.Backup, R.string.settings_group_data),
    Cloud(R.string.cloud_title, Icons.Rounded.CloudUpload, R.string.settings_group_data),
    Sync(R.string.section_sync, Icons.Rounded.Sync, R.string.settings_group_data),
    Reset(R.string.section_reset, Icons.Rounded.RestartAlt, R.string.settings_group_data),
    About(R.string.settings_about, Icons.Rounded.Info, R.string.settings_group_info),
}

/** Startseite der Einstellungen: ein Eintrag pro Bereich mit kurzer Zusammenfassung */
@Composable
private fun Overview(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    pairings: Map<String, Pairing> = emptyMap(),
    appLock: Boolean,
    languageLabel: String,
    onLanguage: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    isPremium: Boolean = false,
    premiumAvailable: Boolean = true,
) {
    val context = LocalContext.current
    val updateReady = BuildConfig.UPDATE_CHECK && settings.updateVersion != null &&
        app.ourdays.update.UpdateChecker.isNewer(settings.updateVersion, BuildConfig.VERSION_NAME)
    val photo = buildList {
        add(
            if (settings.photoPath != null) {
                stringResource(R.string.photo_own)
            } else {
                stringResource(Presets.getOrElse(settings.presetIndex) { Presets[0] }.name)
            },
        )
        if (settings.slides.isNotEmpty()) {
            add(pluralStringResource(R.plurals.slideshow_count, settings.slides.size, settings.slides.size.toString()))
        }
    }.joinToString(", ")
    val summaries = mapOf(
        SettingsPage.Couple to if (settings.relationships.size > 1) {
            pluralStringResource(R.plurals.relationships_count, settings.relationships.size, settings.relationships.size.toString()) +
                ", " + Names.join(settings.people.map { it.name })
        } else {
            "${settings.names}, ${Texts.mediumDate(settings.startDate)}"
        },
        SettingsPage.Photo to photo + ", " + AppFonts.find(settings.font).label() + ", " + stringResource(AppThemes.find(settings.theme).label),
        SettingsPage.Privacy to listOfNotNull(
            stringResource(if (appLock) R.string.app_lock_on else R.string.app_lock_off),
            if (settings.discreet) stringResource(R.string.discreet) else null,
        ).joinToString(", "),
        SettingsPage.Notifications to when {
            !settings.notificationsEnabled -> stringResource(R.string.notify_off)
            !notificationsAllowed -> stringResource(R.string.notify_blocked)
            else -> stringResource(
                R.string.notify_daily_at,
                Texts.time(context, LocalTime.of(settings.notifyHour, settings.notifyMinute)),
            )
        },
        SettingsPage.Home to stringResource(R.string.settings_home_summary),
        SettingsPage.Backup to stringResource(R.string.settings_backup_summary),
        SettingsPage.Premium to if (isPremium) {
            stringResource(R.string.premium_unlocked)
        } else {
            stringResource(R.string.premium_needs_redeem)
        },
        SettingsPage.Sync to stringResource(if (pairings.isNotEmpty()) R.string.sync_paired else R.string.sync_summary),
        SettingsPage.Reset to stringResource(R.string.reset_summary),
        SettingsPage.About to if (updateReady) {
            stringResource(R.string.update_available, settings.updateVersion.orEmpty())
        } else {
            stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.FLAVOR)
        },
    )
    // Die Cloud-Sicherung wohnt jetzt in der Backup-Seite, nicht mehr als eigener
    // Eintrag; Premium erscheint nur in Builds, die Premium haben.
    val shown = SettingsPage.entries.filter {
        it != SettingsPage.Cloud && (it != SettingsPage.Premium || premiumAvailable)
    }
    shown.groupBy { it.group }.forEach { (group, pages) ->
      Section(stringResource(group)) {
        pages.forEachIndexed { i, p ->
            if (i > 0) Divider()
            val highlight = p == SettingsPage.About && updateReady
            ListItem(
                headlineContent = { Text(stringResource(p.title)) },
                supportingContent = {
                    Text(
                        summaries.getValue(p),
                        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingContent = { Icon(p.icon, null) },
                trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onOpen(p) },
            )
        }
        // Sprache direkt hier, ohne eigene Unterseite
        if (group == R.string.settings_group_app) {
            Divider()
            ListItem(
                headlineContent = { Text(stringResource(R.string.language)) },
                supportingContent = { Text(languageLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingContent = { Icon(Icons.Rounded.Language, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(onClick = onLanguage),
            )
        }
      }
    }
}

@Composable
private fun Section(title: String?, content: @Composable () -> Unit) {
    if (title != null) {
        Text(
            title.uppercase(),
            style = LabelCaps,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    } else {
        Spacer(Modifier.height(8.dp))
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) { Column { content() } }
}

@Composable
private fun Divider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun Row(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = value?.let { { Text(it, color = MaterialTheme.colorScheme.primary) } },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/**
 * „Foto für“-Dialog, neu geordnet: erst das gemeinsame Foto für alle, dann jede
 * Beziehung als eigene Karte mit Foto-Vorschau, vollem Namen und drei
 * beschrifteten Knöpfen — Foto wählen, eigenes Foto entfernen, Diashow.
 * Früher stand alles in einer engen Zeile mit zwei kleinen Symbolen, lange Namen
 * sind dabei umgebrochen und die Aktionen waren kaum zu finden.
 */
@Composable
private fun PhotoForDialog(
    settings: LoveSettings,
    onDismiss: () -> Unit,
    onPickPhotoFor: (String?) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSlidesFor: (String?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
        title = { Text(stringResource(R.string.photo_for_title)) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.photo_for_hint), style = MaterialTheme.typography.bodyMedium)
                PhotoForCard(
                    name = stringResource(R.string.photo_for_all),
                    subtitle = stringResource(R.string.photo_for_shared),
                    photoPath = settings.photoPath,
                    hasOwnPhoto = false,
                    onPick = { onPickPhotoFor(null) },
                    onRemove = null,
                    onSlides = { onSlidesFor(null) },
                )
                settings.relationships.forEach { r ->
                    val own = settings.photos.containsKey(r.id)
                    PhotoForCard(
                        name = settings.namesOf(r),
                        subtitle = stringResource(if (own) R.string.photo_for_own else R.string.photo_for_shared),
                        photoPath = settings.photoFor(r.id),
                        hasOwnPhoto = own,
                        onPick = { onPickPhotoFor(r.id) },
                        onRemove = if (own) ({ onRemovePhoto(r.id) }) else null,
                        onSlides = { onSlidesFor(r.id) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Eine Karte im „Foto für“-Dialog: Vorschau links, Name, darunter die Aktionen */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoForCard(
    name: String,
    subtitle: String,
    photoPath: String?,
    hasOwnPhoto: Boolean,
    onPick: () -> Unit,
    onRemove: (() -> Unit)?,
    onSlides: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhotoThumb(photoPath, name, Modifier.size(48.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPick) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(if (hasOwnPhoto) R.string.photo_for_change else R.string.photo_for_choose))
                }
                if (onRemove != null) {
                    OutlinedButton(onClick = onRemove) {
                        Icon(Icons.Rounded.Close, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.photo_for_remove))
                    }
                }
                OutlinedButton(onClick = onSlides) {
                    Icon(Icons.Rounded.Slideshow, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.slideshow))
                }
            }
        }
    }
}

/** Kleine runde Vorschau des Fotos, sonst der Anfangsbuchstabe als Platzhalter */
@Composable
private fun PhotoThumb(photoPath: String?, name: String, modifier: Modifier = Modifier) {
    val file = photoPath?.let(::File)?.takeIf { it.exists() }
    if (file != null) {
        AsyncImage(
            model = file,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape),
        )
    } else {
        Avatar(name, modifier)
    }
}

/** Premium-Seite: ein richtiger Upsell — Held, alle Vorteile, dann Code einlösen. Kein Kauf:
 *  Play Billing ist in dieser Runde nicht verdrahtet, Codes sind der einzige Weg. */
@Composable
private fun RedeemPage(isPremium: Boolean) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var used by remember { mutableStateOf(false) }
    var alreadyLifetime by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    /** Which feature preview is open, null = none */
    var preview by remember { mutableStateOf<PremiumPreviewKind?>(null) }
    /** When time-limited premium ends, null = lifetime / not premium */
    val premiumUntil by remember(context) { Premium.premiumUntilFlow(context) }.collectAsState(initial = null)
    var buyBusy by remember { mutableStateOf(false) }
    var buyFailed by remember { mutableStateOf(false) }
    val unlocked = isPremium || done
    // Tastatur: Die Seite liegt in der scrollbarren Spalte von SettingsScreen;
    // imePadding vergrössert den Scrollbereich um die Tastaturhöhe, damit das
    // Code-Feld beim Tippen über die Tastatur gescrollt werden kann.
    Column(
        Modifier.imePadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Held
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Text(
                    stringResource(R.string.premium_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    stringResource(R.string.premium_hero_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (unlocked) {
                    Text(
                        stringResource(R.string.premium_unlocked),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    premiumUntil?.let { until ->
                        Text(
                            stringResource(
                                R.string.premium_until,
                                Texts.mediumDate(
                                    Instant.ofEpochMilli(until).atZone(ZoneId.systemDefault()).toLocalDate(),
                                ),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        // Alle Vorteile — tippen zeigt eine kleine Vorschau-Animation
        Section(stringResource(R.string.premium_features_title)) {
            PremiumFeature(Icons.Rounded.Palette, PremiumPreviewKind.THEMES) { preview = PremiumPreviewKind.THEMES }
            Divider()
            PremiumFeature(Icons.Rounded.TextFields, PremiumPreviewKind.FONTS) { preview = PremiumPreviewKind.FONTS }
            Divider()
            PremiumFeature(Icons.Rounded.Widgets, PremiumPreviewKind.WIDGETS) { preview = PremiumPreviewKind.WIDGETS }
            Divider()
            PremiumFeature(Icons.Rounded.CloudUpload, PremiumPreviewKind.CLOUD) { preview = PremiumPreviewKind.CLOUD }
            Divider()
            PremiumFeature(Icons.Rounded.People, PremiumPreviewKind.PEOPLE) { preview = PremiumPreviewKind.PEOPLE }
            Divider()
            // Spaß ohne Tagesgrenze und Anrufe sind beschlossen, aber noch nicht
            // gebaut — ehrlich als „bald“ markiert statt als enthalten verkauft.
            PremiumFeature(Icons.Rounded.Celebration, PremiumPreviewKind.FUN) { preview = PremiumPreviewKind.FUN }
            Divider()
            PremiumFeature(Icons.Rounded.Call, PremiumPreviewKind.CALLS) { preview = PremiumPreviewKind.CALLS }
        }
        preview?.let { kind ->
            PremiumPreviewDialog(kind) { preview = null }
        }
        // Kaufen — nur in der Play-Variante (HAS_PREMIUM), nicht in
        // GitHub-/F-Droid-Builds und nicht in Debug-Builds anderer Varianten.
        if (!unlocked && BuildConfig.HAS_PREMIUM) {
            Section(stringResource(R.string.premium_buy_title)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.premium_buy_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (buyFailed) {
                        Text(
                            stringResource(R.string.premium_buy_error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Button(
                        onClick = {
                            val act = activity ?: return@Button
                            buyBusy = true
                            buyFailed = false
                            scope.launch {
                                when (unlockPremium(context, act)) {
                                    BuyResult.SUCCESS -> done = true
                                    BuyResult.ERROR -> buyFailed = true
                                    BuyResult.CANCELLED -> Unit
                                }
                                buyBusy = false
                            }
                        },
                        enabled = !buyBusy && activity != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (buyBusy) {
                            CircularProgressIndicator(Modifier.padding(4.dp).size(18.dp))
                        } else {
                            Text(stringResource(R.string.premium_buy_button))
                        }
                    }
                    if (buyBusy) {
                        Text(
                            stringResource(R.string.premium_buy_busy),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // Code einlösen — unveränderte Logik
        Section(stringResource(R.string.premium_redeem_title)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (unlocked) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.premium_unlocked)) },
                        supportingContent = { Text(stringResource(R.string.premium_redeem_success)) },
                        leadingContent = {
                            Icon(Icons.Rounded.CardGiftcard, null, tint = MaterialTheme.colorScheme.primary)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                } else {
                    Text(
                        stringResource(R.string.premium_redeem_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            code = it
                            failed = false
                            used = false
                            alreadyLifetime = false
                        },
                        label = { Text(stringResource(R.string.premium_redeem_code)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    if (failed) {
                        Text(
                            stringResource(R.string.premium_redeem_error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (used) {
                        Text(
                            stringResource(R.string.premium_redeem_used),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (alreadyLifetime) {
                        Text(
                            stringResource(R.string.premium_redeem_lifetime),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Button(
                        onClick = {
                            val entered = code
                            busy = true
                            failed = false
                            used = false
                            alreadyLifetime = false
                            scope.launch {
                                // Lifetime guard: never spend a code when
                                // lifetime is already stored — read fresh
                                // from the DataStore (same .first() pattern
                                // as CloudBackupWorker), not the composed
                                // state, so a cold start cannot slip through
                                // before the flows emit.
                                val hasLifetime = Premium.isPremiumFlow(context).first() &&
                                    Premium.premiumUntilFlow(context).first() == null
                                if (hasLifetime) {
                                    alreadyLifetime = true
                                    busy = false
                                    return@launch
                                }
                                when (val result = RedeemClient.redeem(entered)) {
                                    is RedeemClient.RedeemResult.Success -> {
                                        // 30-day codes: premium ends 30 days
                                        // from today; lifetime codes have no
                                        // duration and stay forever.
                                        val until = result.code.durationDays?.let { days ->
                                            System.currentTimeMillis() + days * 24L * 60 * 60 * 1000
                                        }
                                        // Safety net: false when a lifetime
                                        // entitlement was stored after the
                                        // pre-check — the code was already
                                        // spent server-side, so do not claim
                                        // it worked.
                                        if (Premium.setRedeemed(context, untilMillis = until)) {
                                            done = true
                                        } else {
                                            alreadyLifetime = true
                                        }
                                    }
                                    RedeemClient.RedeemResult.AlreadyUsed -> used = true
                                    else -> failed = true
                                }
                                busy = false
                            }
                        },
                        enabled = code.isNotBlank() && !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.padding(4.dp).size(18.dp))
                        } else {
                            Text(stringResource(R.string.premium_redeem_button))
                        }
                    }
                    if (busy) {
                        Text(
                            stringResource(R.string.premium_redeem_checking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Every premium feature, with the little animated preview it shows on tap */
private enum class PremiumPreviewKind(
    @androidx.annotation.StringRes val title: Int,
    @androidx.annotation.StringRes val subtitle: Int,
    val comingSoon: Boolean = false,
) {
    THEMES(R.string.premium_feature_themes, R.string.premium_feature_themes_sub),
    FONTS(R.string.premium_feature_fonts, R.string.premium_feature_fonts_sub),
    WIDGETS(R.string.premium_feature_widgets, R.string.premium_feature_widgets_sub),
    CLOUD(R.string.premium_feature_cloud, R.string.premium_feature_cloud_sub),
    PEOPLE(R.string.premium_feature_people, R.string.premium_feature_people_sub),
    FUN(R.string.premium_feature_fun, R.string.premium_feature_fun_sub, comingSoon = true),
    CALLS(R.string.premium_feature_calls, R.string.premium_feature_calls_sub, comingSoon = true),
}

/** Eine Zeile in der Premium-Vorteilsliste, optional als „bald“ markiert */
@Composable
private fun PremiumFeature(
    icon: ImageVector,
    kind: PremiumPreviewKind,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(kind.title)) },
        supportingContent = {
            Text(
                if (kind.comingSoon) {
                    stringResource(kind.subtitle) + " " + stringResource(R.string.premium_coming_soon) + "."
                } else {
                    stringResource(kind.subtitle)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** Small preview dialog: title, a little animation showing how the feature looks, subtitle */
@Composable
private fun PremiumPreviewDialog(kind: PremiumPreviewKind, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(kind.title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                PremiumPreviewStage(
                    kind,
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                )
                Text(
                    if (kind.comingSoon) {
                        stringResource(kind.subtitle) + " " + stringResource(R.string.premium_coming_soon) + "."
                    } else {
                        stringResource(kind.subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.premium_preview_ok))
                }
            }
        }
    }
}

/** The animated stage inside the preview dialog — one little scene per feature */
@Composable
private fun PremiumPreviewStage(kind: PremiumPreviewKind, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "premium-preview")
    Box(modifier, contentAlignment = Alignment.Center) {
        when (kind) {
            PremiumPreviewKind.THEMES -> {
                // Theme colour circles sliding across
                val slide by transition.animateFloat(
                    initialValue = -28f,
                    targetValue = 28f,
                    animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
                    label = "slide",
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.offset(x = slide.dp),
                ) {
                    listOf(0xFFC2185B, 0xFF1565C0, 0xFF2E7D32, 0xFF6D4C41, 0xFFFF8F00).forEach { color ->
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(color)),
                        )
                    }
                }
            }
            PremiumPreviewKind.FONTS -> {
                // A sample "Aa" gently growing and shrinking
                val scale by transition.animateFloat(
                    initialValue = 0.85f,
                    targetValue = 1.15f,
                    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                    label = "pulse",
                )
                Text(
                    "Aa",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.scale(scale),
                )
            }
            PremiumPreviewKind.WIDGETS -> {
                // A mini widget card floating up
                val rise by transition.animateFloat(
                    initialValue = 24f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
                    label = "rise",
                )
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .offset(y = rise.dp)
                        .width(180.dp),
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "1,234 days",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            "Together",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            PremiumPreviewKind.CLOUD -> {
                // A cloud with a checkmark rising into it
                val up by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
                    label = "up",
                )
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp),
                    )
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(28.dp)
                            .offset(y = (10 - up * 22).dp)
                            .alpha(up),
                    )
                }
            }
            PremiumPreviewKind.PEOPLE -> {
                // People chips popping in one by one
                val phase by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
                    label = "chips",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("You", "Partner", "Family").forEachIndexed { i, name ->
                        val t = ((phase * 3f) - i).coerceIn(0f, 1f)
                        Box(
                            Modifier
                                .scale(0.5f + 0.5f * t)
                                .alpha(t)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            PremiumPreviewKind.FUN -> {
                // Hearts rising
                val rise by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
                    label = "hearts",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(0, 1, 2).forEach { i ->
                        val t = (rise + i * 0.33f) % 1f
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF4D8D),
                            modifier = Modifier
                                .size(28.dp)
                                .offset(y = ((1f - t) * 40).dp)
                                .alpha(t),
                        )
                    }
                }
            }
            PremiumPreviewKind.CALLS -> {
                // A ringing phone, gently rocking
                val tilt by transition.animateFloat(
                    initialValue = -18f,
                    targetValue = 18f,
                    animationSpec = infiniteRepeatable(tween(300), RepeatMode.Reverse),
                    label = "ring",
                )
                Icon(
                    Icons.Rounded.Call,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(64.dp)
                        .rotate(tilt),
                )
            }
        }
    }
}

/** Runder Anfangsbuchstabe als Bild für einen Menschen */
@Composable
private fun Avatar(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            Names.initial(name).dropLast(1),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** Text für eine Beziehungskategorie im Personen-Profil. */
private fun personRelationLabelRes(relation: String): Int = when (relation) {
    app.ourdays.data.PersonRelation.PARTNER -> R.string.person_relation_partner
    app.ourdays.data.PersonRelation.FAMILY -> R.string.person_relation_family
    app.ourdays.data.PersonRelation.FRIENDS -> R.string.person_relation_friends
    else -> R.string.person_relation_others
}

/** Name, Pronomen, Geburtstag, Beziehung, Geschlecht, Beschreibung, Fotos und Messaging-Links eines Menschen bearbeiten. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonDialog(
    person: Person,
    isNew: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Person, android.net.Uri?, android.net.Uri?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(person.name) }
    var birthday by rememberSaveable { mutableStateOf(person.birthday?.toEpochDay()) }
    var relation by rememberSaveable { mutableStateOf(person.relation) }
    var relationLabel by rememberSaveable { mutableStateOf(person.relationLabel) }
    var gender by rememberSaveable { mutableStateOf(person.gender) }
    var description by rememberSaveable { mutableStateOf(person.description) }
    var isUser by rememberSaveable { mutableStateOf(person.isUser) }
    var whatsapp by rememberSaveable { mutableStateOf(person.whatsapp) }
    var messenger by rememberSaveable { mutableStateOf(person.messenger) }
    var telegram by rememberSaveable { mutableStateOf(person.telegram) }
    var profileUri by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    var profileRemoved by rememberSaveable { mutableStateOf(false) }
    var pickBirthday by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    val profilePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) { profileUri = uri; profileRemoved = false } }
    val imageRequest = androidx.activity.result.PickVisualMediaRequest(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) R.string.add_person else R.string.edit_person)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(R.string.name)) },
                    singleLine = true,
                    keyboardOptions = caps,
                )
                // Geburtstag ist freiwillig und wird nur hier gefragt, nicht beim Einrichten
                ListItem(
                    headlineContent = { Text(stringResource(R.string.birthday_optional)) },
                    supportingContent = {
                        Text(
                            birthday?.let { Texts.mediumDate(LocalDate.ofEpochDay(it)) } ?: stringResource(R.string.not_set),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.CardGiftcard, null) },
                    trailingContent = birthday?.let {
                        {
                            IconButton(onClick = { birthday = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.birthday_remove))
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { pickBirthday = true },
                )
                Text(stringResource(R.string.person_relation), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    app.ourdays.data.PersonRelation.ALL.forEach { rel ->
                        FilterChip(
                            selected = relation == rel,
                            onClick = { relation = if (relation == rel) "" else rel },
                            label = { Text(stringResource(personRelationLabelRes(rel))) },
                        )
                    }
                }
                OutlinedTextField(
                    relationLabel, { relationLabel = it },
                    label = { Text(stringResource(R.string.person_relation_label)) },
                    placeholder = { Text(stringResource(R.string.person_relation_label_hint)) },
                    singleLine = true,
                    keyboardOptions = caps,
                )
                Text(stringResource(R.string.person_gender), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = gender == "female",
                        onClick = { gender = if (gender == "female") "" else "female" },
                        label = { Text(stringResource(R.string.person_gender_female)) },
                    )
                    FilterChip(
                        selected = gender == "male",
                        onClick = { gender = if (gender == "male") "" else "male" },
                        label = { Text(stringResource(R.string.person_gender_male)) },
                    )
                }
                OutlinedTextField(
                    description, { description = it },
                    label = { Text(stringResource(R.string.person_description)) },
                    placeholder = { Text(stringResource(R.string.person_description_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.person_this_is_me),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = isUser, onCheckedChange = { isUser = it })
                }
                Text(stringResource(R.string.person_profile_photo), style = MaterialTheme.typography.titleSmall)
                PersonPhotoRow(
                    model = profileUri ?: if (profileRemoved) null else person.profilePhoto?.let { java.io.File(it) },
                    circle = true,
                    onPick = { profilePicker.launch(imageRequest) },
                    onRemove = { profileUri = null; profileRemoved = true },
                )
                Text(stringResource(R.string.person_whatsapp), style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    whatsapp, { whatsapp = it },
                    label = { Text(stringResource(R.string.person_whatsapp)) },
                    placeholder = { Text("+8801XXXXXXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                )
                OutlinedTextField(
                    messenger, { messenger = it },
                    label = { Text(stringResource(R.string.person_messenger)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    telegram, { telegram = it },
                    label = { Text(stringResource(R.string.person_telegram)) },
                    placeholder = { Text("@username") },
                    singleLine = true,
                )
                if (canDelete) {
                    TextButton(
                        onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(if (confirmDelete) R.string.remove_person_confirm else R.string.remove_person))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        person.copy(
                            name = name,
                            pronouns = person.pronouns,
                            birthday = birthday?.let(LocalDate::ofEpochDay),
                            relation = relation,
                            relationLabel = relationLabel,
                            gender = gender,
                            description = description,
                            isUser = isUser,
                            profilePhoto = if (profileRemoved) null else person.profilePhoto,
                            coverPhoto = person.coverPhoto,
                            whatsapp = whatsapp,
                            messenger = messenger,
                            telegram = telegram,
                        ),
                        profileUri,
                        null,
                    )
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
    if (pickBirthday) {
        DateDialog(
            birthday?.let(LocalDate::ofEpochDay) ?: LocalDate.now().minusYears(25),
            onDismiss = { pickBirthday = false },
            title = R.string.birthday,
        ) {
            birthday = it.toEpochDay()
            pickBirthday = false
        }
    }
}

/** Vorschau + Wechseln/Entfernen für ein Personenfoto (rund oder als Banner). */
@Composable
private fun PersonPhotoRow(
    model: Any?,
    circle: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = if (circle) {
                    Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape)
                } else {
                    Modifier.size(96.dp, 56.dp).clip(RoundedCornerShape(12.dp))
                },
            )
        } else {
            Box(
                modifier = if (circle) {
                    Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape)
                } else {
                    Modifier.size(96.dp, 56.dp).clip(RoundedCornerShape(12.dp))
                }.background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Spacer(Modifier.size(12.dp))
        TextButton(onClick = onPick) { Text(stringResource(R.string.person_photo_change)) }
        if (model != null) {
            TextButton(onClick = onRemove) { Text(stringResource(R.string.person_photo_remove)) }
        }
    }
}

/** Wer gehört zur Beziehung, seit wann, wie heißt sie und gibt es Mitteilungen */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipDialog(
    settings: LoveSettings,
    relationship: Relationship,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onWidget: (String) -> Unit,
    onSave: (Relationship) -> Unit,
) {
    var draft by remember { mutableStateOf(relationship) }
    var pick by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val canDelete = !isNew && settings.relationships.size > 1
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) R.string.add_relationship else R.string.edit_relationship)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.relationship_members), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.people.forEach { p ->
                        val selected = p.id in draft.members
                        FilterChip(
                            selected = selected,
                            onClick = {
                                draft = draft.copy(members = if (selected) draft.members - p.id else draft.members + p.id)
                            },
                            label = { Text(p.name) },
                        )
                    }
                }
                OutlinedTextField(
                    draft.label,
                    { draft = draft.copy(label = it) },
                    label = { Text(stringResource(R.string.relationship_label)) },
                    placeholder = { Text(stringResource(R.string.relationship_label_hint)) },
                    singleLine = true,
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.together_since_date)) },
                    supportingContent = { Text(Texts.mediumDate(draft.startDate), color = MaterialTheme.colorScheme.primary) },
                    leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { pick = "date" },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.start_time_optional)) },
                    supportingContent = {
                        Text(
                            draft.startTime?.let { Texts.time(context, it) } ?: stringResource(R.string.not_set),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.Schedule, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { pick = "time" },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.relationship_notify)) },
                    leadingContent = { Icon(Icons.Rounded.NotificationsActive, null) },
                    trailingContent = { Switch(checked = draft.notify, onCheckedChange = { draft = draft.copy(notify = it) }) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { draft = draft.copy(notify = !draft.notify) },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.distance_mode)) },
                    supportingContent = { Text(stringResource(R.string.distance_mode_summary)) },
                    leadingContent = { Icon(Icons.Rounded.Flight, null) },
                    trailingContent = { Switch(checked = draft.distance, onCheckedChange = { draft = draft.copy(distance = it) }) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { draft = draft.copy(distance = !draft.distance) },
                )
                if (draft.distance) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.distance_zone)) },
                        supportingContent = {
                            Text(
                                draft.farZone?.let(Distance::cityName) ?: stringResource(R.string.distance_zone_none),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        leadingContent = { Icon(Icons.Rounded.Public, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { pick = "zone" },
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.distance_meeting)) },
                        supportingContent = {
                            Text(
                                draft.nextMeeting?.let(Texts::mediumDate) ?: stringResource(R.string.not_set),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        leadingContent = { Icon(Icons.Rounded.Event, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { pick = "meet" },
                    )
                }
                if (!isNew && settings.relationships.size > 1) {
                    val inWidget = settings.widget.id == relationship.id
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.relationship_widget)) },
                        leadingContent = { Icon(Icons.Rounded.Widgets, null) },
                        trailingContent = {
                            RadioButton(selected = inWidget, onClick = { onWidget(relationship.id) })
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onWidget(relationship.id) },
                    )
                }
                if (canDelete) {
                    TextButton(
                        onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(
                            stringResource(
                                if (confirmDelete) R.string.remove_relationship_confirm else R.string.remove_relationship,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }, enabled = draft.members.size >= 2) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
    when (pick) {
        "date" -> DateDialog(draft.startDate, onDismiss = { pick = null }) {
            draft = draft.copy(startDate = it)
            pick = null
        }
        "time" -> TimeDialog(
            stringResource(R.string.start_time_optional),
            draft.startTime,
            onDismiss = { pick = null },
            onClear = {
                draft = draft.copy(startTime = null)
                pick = null
            },
        ) {
            draft = draft.copy(startTime = it)
            pick = null
        }
        "zone" -> ZoneDialog(
            current = draft.farZone,
            onDismiss = { pick = null },
        ) {
            draft = draft.copy(farZone = it)
            pick = null
        }
        "meet" -> DateDialog(
            draft.nextMeeting ?: LocalDate.now().plusDays(7),
            onDismiss = { pick = null },
            title = R.string.distance_meeting,
        ) {
            draft = draft.copy(nextMeeting = it)
            pick = null
        }
    }
}

/** Auswahl des Orts der anderen Seite: Liste aller Städte mit Zeitzone und Suchfeld */
@Composable
private fun ZoneDialog(current: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val cities = remember(locale) { Distance.cities(locale) }
    var query by remember { mutableStateOf("") }
    val shown = remember(query, cities) { cities.filter { Distance.matches(it, query) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.distance_zone)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query,
                    { query = it },
                    placeholder = { Text(stringResource(R.string.distance_zone_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    if (query.isBlank()) {
                        item {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.distance_zone_none)) },
                                trailingContent = { RadioButton(selected = current == null, onClick = { onPick(null) }) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onPick(null) },
                            )
                        }
                    }
                    items(shown, key = { it.zone }) { city ->
                        ListItem(
                            headlineContent = { Text(city.name) },
                            supportingContent = { Text(city.zoneName) },
                            trailingContent = { RadioButton(selected = current == city.zone, onClick = { onPick(city.zone) }) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onPick(city.zone) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateDialog(
    current: LocalDate,
    onDismiss: () -> Unit,
    @androidx.annotation.StringRes title: Int = R.string.together_since_title,
    onSave: (LocalDate) -> Unit,
) {
    // Der DatePicker rechnet in UTC-Millisekunden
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeDialog(
    title: String,
    time: LocalTime?,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
    onSave: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        time?.hour ?: 12,
        time?.minute ?: 0,
        is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
        confirmButton = {
            TextButton(onClick = { onSave(LocalTime.of(state.hour, state.minute)) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (onClear != null && time != null) TextButton(onClick = onClear) { Text(stringResource(R.string.remove)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Alles löschen: erst eine Sicherung anbieten, dann nur durch langes Drücken bestätigen */
@Composable
internal fun ResetDialog(onDismiss: () -> Unit, onBackup: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.delete_all_question)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.delete_all_text))
                OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Backup, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.delete_all_backup_first))
                }
                HoldButton(stringResource(R.string.delete_all_hold), onConfirm)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Wie lange der Löschen-Knopf gedrückt gehalten werden muss */
internal const val HOLD_MS = 3000

/** Knopf, der sich beim Gedrückthalten füllt und erst nach [HOLD_MS] auslöst */
@Composable
internal fun HoldButton(text: String, onConfirm: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val confirm by rememberUpdatedState(onConfirm)
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.errorContainer)
            .semantics {
                role = Role.Button
                // Mit TalkBack ist ein Doppeltipp schon Bestätigung genug
                onClick(label = text) {
                    confirm()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    val hold = scope.launch {
                        progress.animateTo(1f, tween(HOLD_MS, easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        confirm()
                    }
                    tryAwaitRelease()
                    if (progress.value < 1f) {
                        hold.cancel()
                        scope.launch { progress.animateTo(0f, tween(250)) }
                    }
                })
            }
            .testTag("hold_button"),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.value)
                .background(MaterialTheme.colorScheme.error),
        )
        Text(
            text,
            color = if (progress.value > 0.5f) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** Auswahl der App-Sprache */
@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Language, null) },
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                AppLanguage.OPTIONS.forEach { tag ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPick(tag) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tag == current, onClick = { onPick(tag) })
                        Text(languageLabel(tag))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Sprachen stehen immer in ihrer eigenen Sprache da, damit man sie auch in der falschen Sprache findet */
@Composable
private fun languageLabel(tag: String) = when (tag) {
    "bn" -> "বাংলা"
    "en" -> "English"
    else -> stringResource(R.string.language_system)
}

@Composable
internal fun PresetDialog(selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backgrounds)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                itemsIndexed(Presets) { i, p ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = if (i == selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(selected = i == selected, role = Role.RadioButton) { onPick(i) },
                    ) {
                        Box {
                            PresetBackground(p, Modifier.fillMaxSize())
                            Text(
                                stringResource(p.name),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Weitere Fotos für die Diashow im Titelbild: ansehen, hinzufügen, entfernen */
@Composable
private fun SlidesDialog(
    slides: List<String>,
    subtitle: String? = null,
    emptyText: Int = R.string.slideshow_empty,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Slideshow, null) },
        title = { Text(stringResource(R.string.slideshow)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(if (slides.isEmpty()) emptyText else R.string.slideshow_hint))
                if (slides.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(slides, key = { it }) { path ->
                            Box(
                                Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                IconButton(
                                    onClick = { onRemove(path) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.slideshow_remove),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAdd, enabled = slides.size < MAX_SLIDES) { Text(stringResource(R.string.slideshow_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Text für die Vorab-Erinnerung: aus, 1 Tag oder 1 Woche vorher */
private fun remindLabel(days: Int): Int = when (days) {
    1 -> R.string.remind_day
    7 -> R.string.remind_week
    else -> R.string.remind_off
}

/** Seiten der Website, auf Bengalisch oder Englisch passend zur App-Sprache */
private object Web {
    private const val BASE = "https://mdtowfiqul.github.io/Our-Days/"

    fun page(name: String, context: android.content.Context): String {
        val bn = context.resources.configuration.locales[0].language == "bn"
        return BASE + when (name) {
            "privacy" -> if (bn) "privacy-bn.html" else "privacy-en.html"
            "imprint" -> "legal-notice.html"
            else -> if (bn) "index-bn.html" else ""
        }
    }
}

/**
 * Widget-Auswahl: links/rechts durch alle vier Widgets wischen, jedes mit seinem
 * Namen und einer kurzen Live-Vorschau (echte Zahlen, keine statische Probe).
 * Absichtlich kurz — eine kompakte Karte statt der hohen Vorschau des Launchers.
 */
@Composable
private fun WidgetPickerDialog(
    settings: LoveSettings,
    onDismiss: () -> Unit,
    onAddWidgetFor: (String) -> Unit,
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val pager = rememberPagerState { widgetPickerItems.size }
    val item = widgetPickerItems[pager.currentPage]
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Widgets, null) },
        title = { Text(stringResource(R.string.widget_picker_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { page ->
                    val entry = widgetPickerItems[page]
                    val data = remember(settings, today, entry.key) {
                        widgetPreview(context, settings, entry.key, today)
                    }
                    WidgetPreviewCard(data)
                }
                Text(
                    stringResource(item.name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(item.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    widgetPickerItems.forEachIndexed { i, _ ->
                        Box(
                            Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (i == pager.currentPage) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == pager.currentPage) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                        )
                    }
                    Text(
                        stringResource(R.string.widget_picker_page, pager.currentPage + 1, widgetPickerItems.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Text(
                    stringResource(R.string.widget_picker_live_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAddWidgetFor(item.key)
                onDismiss()
            }) { Text(stringResource(R.string.widget_picker_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Kompakte Vorschau eines Widgets: weinrot wie die echte Karte, feste kurze Höhe. */
@Composable
private fun WidgetPreviewCard(preview: WidgetPreview) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF7A2436))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        preview.big?.let {
            Text(
                it,
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        preview.lines.forEachIndexed { i, line ->
            Text(
                line,
                style = if (i == 0 && preview.big == null) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = if (i == 0) Color(0xFFFFE3E7) else Color(0xFFD9FFE3E7),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

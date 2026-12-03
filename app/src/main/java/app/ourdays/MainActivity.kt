package app.ourdays

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.IntentCompat
import app.ourdays.ui.SyncActions
import app.ourdays.ui.IntroScreen
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ourdays.data.Backup
import app.ourdays.ui.ChangelogDialog
import app.ourdays.data.Changelog
import app.ourdays.data.MAX_SLIDES
import app.ourdays.notify.Notifier
import app.ourdays.share.ShareCard
import app.ourdays.ui.CloudRestoreScreen
import app.ourdays.ui.GuideScreen
import app.ourdays.ui.FunActions
import app.ourdays.ui.HomeScreen
import app.ourdays.ui.LicensesScreen
import app.ourdays.ui.LockScreen
import app.ourdays.ui.MomentEditorScreen
import app.ourdays.ui.OnboardingScreen
import app.ourdays.ui.PartnerSyncPage
import app.ourdays.ui.PhotoEditorScreen
import app.ourdays.ui.LoveTheme
import app.ourdays.ui.LoveViewModel
import app.ourdays.ui.SettingsScreen
import app.ourdays.widget.LiveCounterWidgetReceiver
import app.ourdays.widget.LoveCardWidgetReceiver
import app.ourdays.widget.MomentsCarouselWidgetReceiver
import app.ourdays.widget.SpecialMomentWidgetReceiver
import kotlinx.coroutines.launch
import ourdays.app.BuildConfig
import ourdays.app.R

class MainActivity : ComponentActivity() {
    private val vm: LoveViewModel by viewModels()

    // App-Sperre: an/aus, gerade gesperrt, wann die App zuletzt in den Hintergrund ging
    private var lockOn by mutableStateOf(false)
    private var locked by mutableStateOf(false)
    private var leftAt = 0L
    private var autoPrompted = false

    // Bis Android 10 fragt der Bildschirm der Displaysperre nach PIN oder Fingerabdruck
    private val credential = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) locked = false
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        lockOn = AppLock.isEnabled(this)
        // Nach dem Drehen entsperrt bleiben, nach langer Pause (App vom System beendet) wieder sperren
        val away = System.currentTimeMillis() - (savedInstanceState?.getLong(KEY_SAVED_AT) ?: 0L)
        locked = lockOn && (savedInstanceState?.getBoolean(KEY_LOCKED) != false || away >= AppLock.GRACE_MS)
        AppLock.hideInRecents(this, lockOn)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            LoveTheme(theme = settings?.theme.orEmpty(), font = settings?.font.orEmpty(), presetIndex = settings?.presetIndex ?: 0) {
                val today by vm.today.collectAsStateWithLifecycle()
                val updateProgress by vm.updateProgress.collectAsStateWithLifecycle()
                val pairings by vm.pairings.collectAsStateWithLifecycle()
                val autoBackup by vm.autoBackup.collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()
                var showCloudRestore by rememberSaveable { mutableStateOf(false) }
                var showPartnerSync by rememberSaveable { mutableStateOf(false) }
                var showGuide by rememberSaveable { mutableStateOf(false) }
                var editingPhoto by rememberSaveable { mutableStateOf(false) }
                var showLicenses by rememberSaveable { mutableStateOf(false) }
                // Lizenzen/Anleitung aus den Einstellungen geöffnet: danach zurück dorthin
                var returnToSettings by rememberSaveable { mutableStateOf(false) }
                // Moment-Editor: null = zu, "" = neuer Moment, sonst ID; dazu optional ein vorgeschlagener Titel
                var editingMoment by rememberSaveable { mutableStateOf<String?>(null) }
                var momentSuggestion by rememberSaveable { mutableStateOf<String?>(null) }
                var onboardingStep by rememberSaveable { mutableIntStateOf(0) }
                // Absichtlich nur remember, kein rememberSaveable: Der gespeicherte Zustand
                // würde introDone=true nach einem Prozess-Neustart wiederherstellen und das
                // Intro danach nie wieder zeigen — es soll bei jedem Kaltstart laufen.
                var introDone by remember { mutableStateOf(false) }
                // Ändert sich bei jedem Zurückkehren, damit der Berechtigungsstatus neu gelesen wird
                var resumeCount by rememberSaveable { mutableIntStateOf(0) }

                LifecycleResumeEffect(Unit) {
                    vm.refreshToday()
                    resumeCount++
                    onPauseOrDispose { }
                }
                val allowed = remember(resumeCount) { Notifier.canNotify(this@MainActivity) }

                // Nach einem Update einmal zeigen, was neu ist (abschaltbar); null = kein Dialog
                var changelog by remember { mutableStateOf<List<String>?>(null) }
                // true = nach einem Update von selbst geöffnet, false = aus den Einstellungen
                var changelogAuto by remember { mutableStateOf(true) }
                LaunchedEffect(settings?.onboardingDone, settings?.changelogSeen, settings?.showChangelog) {
                    val st = settings ?: return@LaunchedEffect
                    val current = BuildConfig.VERSION_CODE
                    if (!st.onboardingDone || st.changelogSeen >= current) return@LaunchedEffect
                    val lines = if (st.showChangelog) Changelog.linesSince(this@MainActivity, st.changelogSeen, current) else emptyList()
                    if (lines.isEmpty()) {
                        vm.setChangelogSeen(current)
                    } else {
                        changelogAuto = true
                        changelog = lines
                    }
                }

                // App-Abkürzungen passend zu den eingeschalteten Bereichen (und in der gewählten Sprache)
                LaunchedEffect(settings?.onboardingDone, settings?.showMoments, settings?.showLive) {
                    settings?.let { Shortcuts.publish(this@MainActivity, it) }
                }
                // Tipp auf eine Abkürzung: neuen Moment anlegen oder zum Live-Zähler
                val jump by vm.jump.collectAsStateWithLifecycle()
                val pickingSpecial by vm.pickingSpecialMoment.collectAsStateWithLifecycle()
                var homeJump by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(jump, settings?.onboardingDone) {
                    val target = jump ?: return@LaunchedEffect
                    if (settings?.onboardingDone != true) return@LaunchedEffect
                    vm.jump.value = null
                    showLicenses = false
                    returnToSettings = false
                    editingPhoto = false
                    if (target == "moment") {
                        momentSuggestion = null
                        editingMoment = ""
                    } else {
                        editingMoment = null
                        homeJump = target
                    }
                }

                val permission = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { resumeCount++ }
                fun askPermission() {
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                fun setNotifications(on: Boolean) {
                    vm.setNotifications(on)
                    if (on && !allowed) askPermission()
                }

                // Nach der Auswahl direkt den Bildausschnitt anpassen lassen.
                // photoFor = Beziehung, für die das Foto gilt (null = gemeinsames Foto für alle)
                var photoFor by remember { mutableStateOf<String?>(null) }
                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            vm.setPhoto(uri, photoFor).join()
                            editingPhoto = true
                        }
                    }
                }
                fun pickPhoto(relationshipId: String? = null) {
                    photoFor = relationshipId
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }

                // Weitere Fotos für die Diashow im Titelbild.
                // slidesFor = Beziehung, für die die Fotos gelten (null = gemeinsame Diashow)
                var slidesFor by remember { mutableStateOf<String?>(null) }
                val slidePicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickMultipleVisualMedia(MAX_SLIDES),
                ) { uris -> if (uris.isNotEmpty()) vm.addSlides(uris, slidesFor) }
                fun pickSlides(relationshipId: String? = null) {
                    slidesFor = relationshipId
                    slidePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }

                // Sicherung als Datei über den Dateidialog von Android, ganz ohne Internet
                val backupSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(Backup.MIME),
                ) { uri -> if (uri != null) vm.exportBackup(uri) }
                val backupLoader = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri -> if (uri != null) vm.importBackup(uri) }
                // Abgleich: QR-Code des anderen Handys scannen und Abgleich-Dateien von Hand öffnen
                var scanningFor by rememberSaveable { mutableStateOf<String?>(null) }
                val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
                    if (result.contents != null) {
                        val ok = vm.acceptPairing(result.contents, scanningFor)
                        Toast.makeText(
                            this@MainActivity,
                            getString(if (ok) R.string.sync_paired_now else R.string.sync_bad_qr),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                fun scanPairing(me: String?) {
                    scanningFor = me
                    scanner.launch(
                        ScanOptions()
                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt(getString(R.string.sync_scan_prompt))
                            .setBeepEnabled(false)
                            .setOrientationLocked(false),
                    )
                }
                // Ordner für die automatische Sicherung
                val folderPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree(),
                ) { uri -> if (uri != null) vm.enableAutoBackup(uri) }
                val syncOpener = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri -> if (uri != null) vm.importFile(uri) }

                fun saveBackup() = backupSaver.launch(Backup.fileName(today))
                // Alle Dateien zeigen: manche Dateimanager melden ZIP-Dateien mit seltsamem Typ,
                // ob es wirklich eine Sicherung ist, prüft die App beim Laden selbst
                fun loadBackup() = backupLoader.launch(arrayOf("*/*"))

                // Lizenzen/Anleitung schließen: aus den Einstellungen geöffnet, geht es
                // zurück zu den Einstellungen — der Blättern-Zustand geht beim Wechsel
                // verloren und würde sonst auf der letzten Inhaltsseite landen.
                fun closeLicenses() {
                    showLicenses = false
                    if (returnToSettings) { homeJump = "settings"; returnToSettings = false }
                }
                fun closeGuide() {
                    showGuide = false
                    if (returnToSettings) { homeJump = "settings"; returnToSettings = false }
                }

                BackHandler(enabled = showCloudRestore || showPartnerSync || showGuide || editingPhoto || editingMoment != null || showLicenses) {
                    when {
                        showGuide -> closeGuide()
                        showLicenses -> closeLicenses()
                        showCloudRestore -> showCloudRestore = false
                        showPartnerSync -> showPartnerSync = false
                        editingMoment != null -> editingMoment = null
                        editingPhoto -> editingPhoto = false
                    }
                }

                val s = settings
                val screen = when {
                    !introDone -> "intro"
                    s == null -> "loading"
                    showGuide -> "guide"
                    editingPhoto && s.photoPath != null -> "editor"
                    editingMoment != null && s.onboardingDone -> "moment"
                    showCloudRestore -> "cloud-restore"
                    showPartnerSync -> "partner-sync"
                    !s.onboardingDone -> "onboarding"
                    showLicenses -> "licenses"
                    else -> "home"
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (locked) {
                        LockScreen(onUnlock = ::unlock)
                    } else {
                        AnimatedContent(
                            targetState = screen,
                            transitionSpec = {
                                // Tiefer hinein (Lizenzen) gleitet von rechts herein, zurück wieder hinaus
                                if (targetState == "licenses") {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
                                } else if (initialState == "licenses") {
                                    fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                                } else {
                                    fadeIn() togetherWith fadeOut()
                                }
                            },
                            label = "screen",
                        ) { target ->
                            // Das Intro hängt von nichts ab — es läuft ab dem ersten Frame,
                            // auch während die Einstellungen noch laden. Vorher hat das
                            // s==null hier einen leeren Bildschirm gezeigt und das Intro erst
                            // verspätet (manchmal schon fertig) erscheinen lassen.
                            if (target == "intro") {
                                IntroScreen(onContinue = { introDone = true })
                                return@AnimatedContent
                            }
                            if (s == null) {
                                Box(
                                    Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) { CircularProgressIndicator() }
                                return@AnimatedContent
                            }
                            when (target) {
                                "licenses" -> LicensesScreen(onBack = ::closeLicenses)
                                "moment" -> MomentEditorScreen(
                                    existing = s.moments.firstOrNull { it.id == editingMoment },
                                    suggestedTitle = momentSuggestion,
                                    defaultDate = today,
                                    onClose = { editingMoment = null },
                                    onSave = { moment, photos, removed ->
                                        vm.saveMoment(moment, photos, removed)
                                        editingMoment = null
                                    },
                                    onDelete = {
                                        vm.deleteMoment(it.id)
                                        editingMoment = null
                                    },
                                    relationships = s.relationships.map { it.id to s.namesOf(it) },
                                    defaultRelationship = if (s.showAll) null else s.relationship.id,
                                    onShare = { ShareCard.shareMoment(this@MainActivity, s, it, today) },
                                )
                                "editor" -> PhotoEditorScreen(
                                    settings = s,
                                    onPickOther = ::pickPhoto,
                                    onCancel = { editingPhoto = false },
                                    onSave = { x, y, z ->
                                        vm.setPhotoFrame(x, y, z)
                                        editingPhoto = false
                                    },
                                    photoPath = s.photoFor(if (s.showAll) null else s.relationship.id),
                                )
                                "cloud-restore" -> CloudRestoreScreen(
                                    onBack = { showCloudRestore = false },
                                    onRestored = { showCloudRestore = false },
                                )
                                "guide" -> GuideScreen(onBack = ::closeGuide)
                                "partner-sync" -> PartnerSyncPage(
                                    settings = s,
                                    pairings = pairings,
                                    actions = SyncActions(
                                        onCreate = vm::createPairing,
                                        onScan = { me, _ -> scanPairing(me) },
                                        onMe = vm::setMe,
                                        onUnpair = vm::unpair,
                                        onOpen = { syncOpener.launch(arrayOf("*/*")) },
                                        onGuide = { showGuide = true },
                                    ),
                                    onContinue = {
                                        vm.setOnboardingDone(true)
                                        showPartnerSync = false
                                    },
                                )
                                "onboarding" -> OnboardingScreen(
                                    settings = s,
                                    notificationsAllowed = allowed,
                                    onNames = vm::setNames,
                                    onStartDate = vm::setStartDate,
                                    onPickPhoto = ::pickPhoto,
                                    onAdjustPhoto = { editingPhoto = true },
                                    onPreset = vm::setPreset,
                                    onNotifications = ::setNotifications,
                                    onNotifyTime = vm::setNotifyTime,
                                    onStartTime = vm::setStartTime,
                                    onFinish = {
                                        vm.setOnboardingDone(true)
                                    },
                                    step = onboardingStep,
                                    onStep = { onboardingStep = it },
                                    onRestoreBackup = ::loadBackup,
                                    onRestoreFromDrive = { showCloudRestore = true },
                                    onSyncWithPartner = { showPartnerSync = true },
                                )
                                else -> HomeScreen(
                                    s,
                                    today,
                                    onPageChange = vm::setHomePage,
                                    onAddMoment = { title ->
                                        momentSuggestion = title
                                        editingMoment = ""
                                    },
                                    onOpenMoment = {
                                        momentSuggestion = null
                                        editingMoment = it.id
                                    },
                                    onNewestFirst = vm::setNewestFirst,
                                    onSelect = vm::setSelected,
                                    funActions = FunActions(
                                        onSetLastMet = vm::setLastMet,
                                        onSendKiss = vm::sendKiss,
                                        onSetMissLevel = vm::setMissLevel,
                                        onSendSurprise = vm::sendSurprise,
                                        onMarkSurpriseRevealed = vm::markSurpriseRevealed,
                                        onDeleteSurprise = vm::deleteSurprise,
                                    ),
                                    pairedIds = pairings.keys,
                                    pairings = pairings,
                                    jumpTo = homeJump,
                                    onJumped = { homeJump = null },
                                    pickSpecialMoment = pickingSpecial,
                                    onPickSpecialMoment = vm::pickSpecialMoment,
                                    onPickSpecialMomentDone = { vm.setPickingSpecialMoment(false) },
                                    // Die Einstellungen sind die letzte Seite im Blättern;
                                    // Zurück dort blättert zur vorherigen Seite (HomeScreen)
                                    settingsContent = { onBack ->
                                        SettingsScreen(
                                            settings = s,
                                            notificationsAllowed = allowed,
                                            onBack = onBack,
                                            onPickPhoto = ::pickPhoto,
                                            onPickPhotoFor = ::pickPhoto,
                                            onRemovePhoto = vm::removePhoto,
                                            onPreset = vm::setPreset,
                                            onBackgroundPreset = vm::setBackgroundPreset,
                                            onResetPhoto = vm::resetPhoto,
                                            onNotifications = ::setNotifications,
                                            onNotifyTime = vm::setNotifyTime,
                                            onRemindBefore = vm::setRemindBefore,
                                            onFont = vm::setFont,
                                            onThemeWithPreset = vm::setThemeWithPreset,
                                            onTestNotification = {
                                                if (allowed) vm.sendTestNotification() else askPermission()
                                            },
                                            onAddWidget = ::pinWidget,
                                            onAddWidgetFor = ::pinWidgetFor,
                                            onAdjustPhoto = { editingPhoto = true },
                                            onRestartOnboarding = {
                                                onboardingStep = 0
                                                vm.setOnboardingDone(false)
                                            },
                                            onResetAll = {
                                                setAppLock(false)
                                                onboardingStep = 0
                                                vm.resetAll()
                                            },
                                            onUpdateCheck = vm::setUpdateCheck,
                                            onShowMoments = vm::setShowMoments,
                                            onShowLive = vm::setShowLive,
                                            onShowFun = vm::setShowFun,
                                            onShowFacts = vm::setShowFacts,
                                            onCelebrate = vm::setCelebrate,
                                            onCheckUpdates = vm::checkUpdatesNow,
                                            onOpenUpdate = vm::installUpdate,
                                            updateProgress = updateProgress,
                                            onOpenLicenses = { returnToSettings = true; showLicenses = true },
                                            onAddSlidesFor = ::pickSlides,
                                            onRemoveSlideFor = { relationshipId, path -> vm.removeSlide(path, relationshipId) },
                                            onExportBackup = ::saveBackup,
                                            onImportBackup = ::loadBackup,
                                            autoBackup = autoBackup,
                                            onShowChangelog = vm::setShowChangelog,
                                            onOpenChangelog = {
                                                val lines = Changelog.linesSince(this@MainActivity, BuildConfig.VERSION_CODE - 1, BuildConfig.VERSION_CODE)
                                                if (lines.isNotEmpty()) {
                                                    changelogAuto = false
                                                    changelog = lines
                                                }
                                            },
                                            onAutoBackup = { on -> if (on) folderPicker.launch(null) else vm.disableAutoBackup() },
                                            language = remember { AppLanguage.current(this@MainActivity) },
                                            onLanguage = { AppLanguage.set(this@MainActivity, it) },
                                            onSavePerson = vm::savePersonWithPhotos,
                                            onDeletePerson = vm::deletePerson,
                                            onSaveRelationship = vm::saveRelationship,
                                            onDeleteRelationship = vm::deleteRelationship,
                                            onWidgetRelationship = vm::setWidgetRelationship,
                                            onDiscreet = vm::setDiscreet,
                                            appLock = lockOn,
                                            onAppLock = ::setAppLock,
                                            pairings = pairings,
                                            sync = SyncActions(
                                                onCreate = vm::createPairing,
                                                onScan = { me, _ -> scanPairing(me) },
                                                onMe = vm::setMe,
                                                onUnpair = vm::unpair,
                                                onSend = vm::shareSync,
                                                onOpen = { syncOpener.launch(arrayOf("*/*")) },
                                                onGuide = { returnToSettings = true; showGuide = true },
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                        changelog?.let { lines ->
                            val close = {
                                vm.setChangelogSeen(BuildConfig.VERSION_CODE)
                                changelog = null
                            }
                            ChangelogDialog(
                                lines,
                                onClose = close,
                                onNeverAgain = if (changelogAuto) {
                                    {
                                        vm.setShowChangelog(false)
                                        close()
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    /** Vollbild: Status- und Navigationsleiste ausblenden; Wischen bringt sie kurz zurück. */
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Nach einem Dialog oder dem Teilen-Fenster die Leisten wieder ausblenden
        if (hasFocus) hideSystemBars()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LOCKED, locked)
        outState.putLong(KEY_SAVED_AT, System.currentTimeMillis())
    }

    override fun onStop() {
        super.onStop()
        leftAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Nach mehr als einer Minute im Hintergrund wieder sperren
        if (lockOn && leftAt != 0L && AppLock.shouldLock(leftAt)) {
            locked = true
            autoPrompted = false
        }
    }

    override fun onResume() {
        super.onResume()
        // Einmal von selbst fragen; wer abbricht, kann über den Knopf erneut entsperren
        if (locked && !autoPrompted) {
            autoPrompted = true
            unlock()
        }
    }

    private fun unlock() {
        if (!AppLock.canLock(this)) {
            // Displaysperre am Handy entfernt: dann kann auch die App nicht mehr gesperrt bleiben
            setAppLock(false)
            return
        }
        if (AppLock.prompt(this) { locked = false }) return
        // Bis Android 10 oder wenn der Systemdialog nicht geht: Displaysperre des Handys.
        // Geht auch das nicht, lieber entsperren als die App unbenutzbar zu machen.
        val intent = AppLock.credentialIntent(this)
        if (intent == null || runCatching { credential.launch(intent) }.isFailure) locked = false
    }

    private fun setAppLock(on: Boolean) {
        if (on && !AppLock.canLock(this)) {
            Toast.makeText(this, getString(R.string.lock_no_screen_lock), Toast.LENGTH_LONG).show()
            return
        }
        AppLock.setEnabled(this, on)
        lockOn = on
        if (!on) locked = false
        AppLock.hideInRecents(this, on)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /**
     * Tipp auf die Update-Mitteilung: Update direkt laden und installieren.
     * Geöffnete oder geteilte Abgleich-Datei: mit den eigenen Daten zusammenführen.
     * App-Abkürzung: neuer Moment oder Live-Zähler.
     */
    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Notifier.ACTION_INSTALL_UPDATE -> vm.installUpdate()
            Shortcuts.ACTION_ADD_MOMENT -> vm.jump.value = "moment"
            Shortcuts.ACTION_LIVE -> vm.jump.value = "live"
            Shortcuts.ACTION_PICK_SPECIAL_MOMENT -> {
                vm.jump.value = "pick_special_moment"
                vm.setPickingSpecialMoment(true)
            }
            Intent.ACTION_VIEW -> intent.data?.let(vm::importFile)
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.let(vm::importFile)
        }
    }

    private companion object {
        const val KEY_LOCKED = "locked"
        const val KEY_SAVED_AT = "saved_at"
    }

    private fun pinWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, LoveCardWidgetReceiver::class.java), null, null)
        } else {
            Toast.makeText(
                this,
                getString(R.string.widget_manual_hint),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    /** Das in der Widget-Auswahl gezeigte Widget anpinnen (Schlüssel aus [widgetPickerItems]). */
    private fun pinWidgetFor(key: String) {
        val receiver = when (key) {
            "live" -> LiveCounterWidgetReceiver::class.java
            "moments" -> MomentsCarouselWidgetReceiver::class.java
            "special_moment" -> SpecialMomentWidgetReceiver::class.java
            else -> LoveCardWidgetReceiver::class.java // "love_card" + unbekannte Schlüssel
        }
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, receiver), null, null)
        } else {
            Toast.makeText(
                this,
                getString(R.string.widget_manual_hint),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}

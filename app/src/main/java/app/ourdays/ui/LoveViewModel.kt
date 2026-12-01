package app.ourdays.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.widget.Toast
import ourdays.app.R
import app.ourdays.data.AutoBackup
import app.ourdays.data.LoveMath
import app.ourdays.data.LoveRepository
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import app.ourdays.data.liveSpan
import app.ourdays.widget.MomentsCarouselWidget
import app.ourdays.widget.WidgetSpecialMoment
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import app.ourdays.update.UpdateChecker
import app.ourdays.update.UpdateInstaller
import app.ourdays.data.LoveSettings
import app.ourdays.data.Pairing
import app.ourdays.data.PairingStore
import app.ourdays.data.SyncCodec
import app.ourdays.data.SyncCrypto
import app.ourdays.notify.DailyScheduler
import app.ourdays.notify.Notifier
import app.ourdays.widget.WidgetRefresh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class LoveViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = LoveRepository(app)

    /** null, solange die gespeicherten Daten noch geladen werden */
    val settings: StateFlow<LoveSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    init {
        // Bei jeder Änderung: Wecker neu planen und Widget aktualisieren
        viewModelScope.launch {
            settings.drop(1).collect { s ->
                if (s != null) {
                    DailyScheduler.schedule(app, s)
                    WidgetRefresh.refreshAll(app)
                }
            }
        }
        // Große Fotos (z. B. aus älteren Versionen) einmal verkleinern, damit Sicherungen klein bleiben
        viewModelScope.launch { if (repo.shrinkPhotos() > 0) WidgetRefresh.refreshAll(app) }
    }

    /** Gewünschter Sprung von einer App-Abkürzung: "moment" oder "live", null = keiner */
    val jump = MutableStateFlow<String?>(null)

    /**
     * True while the user is choosing the moment for the Special moment
     * widget (opened by tapping the blank widget). The Moments page shows a
     * pick banner while this is on; picking a moment saves it and turns
     * this off again.
     */
    private val _pickingSpecialMoment = MutableStateFlow(false)
    val pickingSpecialMoment: StateFlow<Boolean> = _pickingSpecialMoment.asStateFlow()

    fun setPickingSpecialMoment(on: Boolean) {
        _pickingSpecialMoment.value = on
    }

    /** Saves [moment] as the Special moment widget's countdown target. */
    fun pickSpecialMoment(moment: app.ourdays.data.Moment) {
        val app = getApplication<Application>()
        WidgetSpecialMoment.save(app, moment.id, moment.title, moment.date)
        _pickingSpecialMoment.value = false
        Toast.makeText(app, app.getString(R.string.widget_r3_special_picked, moment.title), Toast.LENGTH_SHORT).show()
        viewModelScope.launch { WidgetRefresh.refreshAll(app) }
    }

    fun refreshToday() {
        _today.value = LocalDate.now()
        // Die automatische Sicherung läuft im Hintergrund, ihr Datum hier auffrischen
        _autoBackup.value = AutoBackup.load(getApplication())
    }

    fun setNames(names: List<String>) = viewModelScope.launch { repo.setNames(names) }
    fun savePerson(person: app.ourdays.data.Person) = viewModelScope.launch { repo.savePerson(person) }

    /** Mensch speichern, neue Profil-/Titelbilder vorher in den App-Speicher kopieren. */
    fun savePersonWithPhotos(
        person: app.ourdays.data.Person,
        profilePhotoUri: Uri?,
        coverPhotoUri: Uri?,
    ) = viewModelScope.launch {
        val old = repo.current().person(person.id)
        var saved = person
        profilePhotoUri?.let { uri ->
            repo.setPersonPhoto(person.id, "profile", uri)?.let { saved = saved.copy(profilePhoto = it) }
        } ?: run {
            if (person.profilePhoto == null && old?.profilePhoto != null) {
                repo.removePersonPhoto(person.id, "profile")
            }
        }
        coverPhotoUri?.let { uri ->
            repo.setPersonPhoto(person.id, "cover", uri)?.let { saved = saved.copy(coverPhoto = it) }
        } ?: run {
            if (person.coverPhoto == null && old?.coverPhoto != null) {
                repo.removePersonPhoto(person.id, "cover")
            }
        }
        repo.savePerson(saved)
    }
    fun deletePerson(id: String) = viewModelScope.launch { repo.deletePerson(id) }
    fun saveRelationship(r: app.ourdays.data.Relationship) = viewModelScope.launch { repo.saveRelationship(r) }
    fun deleteRelationship(id: String) = viewModelScope.launch { repo.deleteRelationship(id) }
    fun setSelected(id: String) = viewModelScope.launch { repo.setSelected(id) }
    fun setWidgetRelationship(id: String) = viewModelScope.launch { repo.setWidgetRelationship(id) }
    fun setDiscreet(on: Boolean) = viewModelScope.launch { repo.setDiscreet(on) }
    fun setStartDate(date: LocalDate) = viewModelScope.launch { repo.setStartDate(date) }
    fun setStartTime(time: java.time.LocalTime?) = viewModelScope.launch { repo.setStartTime(time) }
    fun resetAll() = viewModelScope.launch {
        repo.resetAll()
        _pairings.value = emptyMap()
        _autoBackup.value = null
    }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { repo.setNotifications(enabled) }
    fun setNotifyTime(h: Int, m: Int) = viewModelScope.launch { repo.setNotifyTime(h, m) }
    fun setRemindBefore(days: Int) = viewModelScope.launch { repo.setRemindBefore(days) }
    fun setFont(id: String) = viewModelScope.launch { repo.setFont(id) }
    fun setTheme(id: String) = viewModelScope.launch { repo.setTheme(id) }
    fun setThemeWithPreset(id: String, preset: Int) = viewModelScope.launch { repo.setThemeWithPreset(id, preset) }
    fun setChangelogSeen(code: Int) = viewModelScope.launch { repo.setChangelogSeen(code) }
    fun setShowChangelog(on: Boolean) = viewModelScope.launch { repo.setShowChangelog(on) }

    fun setNewestFirst(on: Boolean) = viewModelScope.launch { repo.setNewestFirst(on) }
    fun setPhoto(uri: Uri, relationshipId: String? = null) = viewModelScope.launch { repo.setPhoto(uri, relationshipId) }
    fun setPersonPhoto(personId: String, kind: String, uri: Uri) = viewModelScope.launch { repo.setPersonPhoto(personId, kind, uri) }
    fun removePersonPhoto(personId: String, kind: String) = viewModelScope.launch { repo.removePersonPhoto(personId, kind) }
    fun removePhoto(relationshipId: String) = viewModelScope.launch { repo.removePhoto(relationshipId) }
    fun setPreset(index: Int) = viewModelScope.launch { repo.setPreset(index) }
    fun setBackgroundPreset(index: Int) = viewModelScope.launch { repo.setBackgroundPreset(index) }
    fun resetPhoto() = viewModelScope.launch { repo.resetPhoto() }
    fun setPhotoFrame(x: Float, y: Float, zoom: Float) = viewModelScope.launch { repo.setPhotoFrame(x, y, zoom) }
    fun setOnboardingDone(done: Boolean) = viewModelScope.launch { repo.setOnboardingDone(done) }
    fun setHomePage(page: Int) = viewModelScope.launch { repo.setHomePage(page) }

    fun saveMoment(moment: app.ourdays.data.Moment, newPhotos: List<Uri>, removedPhotos: List<String>) =
        viewModelScope.launch { repo.saveMoment(moment, newPhotos, removedPhotos) }
    fun deleteMoment(id: String) = viewModelScope.launch { repo.deleteMoment(id) }
    fun setShowMoments(show: Boolean) = viewModelScope.launch { repo.setShowMoments(show) }
    fun setShowLive(show: Boolean) = viewModelScope.launch { repo.setShowLive(show) }
    fun setShowFun(show: Boolean) = viewModelScope.launch { repo.setShowFun(show) }
    fun setShowFacts(show: Boolean) = viewModelScope.launch { repo.setShowFacts(show) }
    fun setCelebrate(on: Boolean) = viewModelScope.launch { repo.setCelebrate(on) }
    fun addSlides(uris: List<Uri>, relationshipId: String? = null) = viewModelScope.launch { repo.addSlides(uris, relationshipId) }
    fun removeSlide(path: String, relationshipId: String? = null) = viewModelScope.launch { repo.removeSlide(path, relationshipId) }

    fun setLastMet(date: LocalDate, relationshipId: String) = viewModelScope.launch { repo.setLastMet(date, relationshipId) }
    fun sendKiss(relationshipId: String) = viewModelScope.launch { repo.sendKiss(relationshipId) }
    fun setMissLevel(level: Int, relationshipId: String) = viewModelScope.launch { repo.setMissLevel(level, relationshipId) }
    fun markSurpriseRevealed(id: String) = viewModelScope.launch { repo.markSurpriseRevealed(id) }
    fun deleteSurprise(id: String) = viewModelScope.launch { repo.deleteSurprise(id) }

    /** Überraschung speichern und gleich mit der Abgleich-Datei an das andere Handy schicken (falls gekoppelt) */
    fun sendSurprise(surprise: app.ourdays.data.Surprise, relationshipId: String) = viewModelScope.launch {
        repo.saveSurprise(surprise)
        if (_pairings.value.containsKey(relationshipId)) shareSyncNow(relationshipId, includeMoments = true)
    }

    /** Speichert alle Daten mit Fotos in die gewählte Datei. */
    fun exportBackup(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = try {
            val out = withContext(Dispatchers.IO) { app.contentResolver.openOutputStream(uri) }
                ?: throw java.io.IOException("no output stream")
            repo.exportBackup(out)
            true
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Sicherung fehlgeschlagen", e)
            false
        }
        Toast.makeText(app, app.getString(if (ok) R.string.backup_saved else R.string.backup_save_failed), Toast.LENGTH_SHORT).show()
    }

    private val _autoBackup = MutableStateFlow(AutoBackup.load(app))
    val autoBackup: StateFlow<AutoBackup.State?> = _autoBackup.asStateFlow()

    /** Automatische Sicherung in den gewählten Ordner einschalten und gleich die erste anlegen */
    fun enableAutoBackup(tree: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = try {
            val state = AutoBackup.enable(app, tree)
            withContext(Dispatchers.IO) { AutoBackup.run(app, state) }
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Automatische Sicherung fehlgeschlagen", e)
            false
        }
        _autoBackup.value = AutoBackup.load(app)
        Toast.makeText(app, app.getString(if (ok) R.string.backup_saved else R.string.backup_save_failed), Toast.LENGTH_SHORT).show()
    }

    fun disableAutoBackup() {
        AutoBackup.disable(getApplication())
        _autoBackup.value = null
    }

    /** Ersetzt alle Daten durch die aus der gewählten Sicherungsdatei. */
    fun importBackup(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = try {
            val input = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri) }
                ?: throw java.io.IOException("no input stream")
            input.use { repo.importBackup(it) }
            true
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Wiederherstellung fehlgeschlagen", e)
            false
        }
        Toast.makeText(app, app.getString(if (ok) R.string.backup_restored else R.string.backup_restore_failed), Toast.LENGTH_LONG).show()
    }

    /** Kopplungen mit dem Handy des anderen Menschen für den Abgleich: Beziehungs-ID → Kopplung, leer = nicht gekoppelt */
    private val _pairings = MutableStateFlow(PairingStore.loadAll(app))
    val pairings: StateFlow<Map<String, Pairing>> = _pairings.asStateFlow()

    /** Neue Kopplung für eine Beziehung anlegen, deren QR-Code dann gezeigt wird */
    fun createPairing(me: String?, relationshipId: String) {
        val p = Pairing.create(me)
        PairingStore.save(getApplication(), relationshipId, p)
        _pairings.value = PairingStore.loadAll(getApplication())
    }

    /** Gescannten QR-Code übernehmen; false, wenn es kein Kopplungscode von Our Days war */
    fun acceptPairing(qr: String?, me: String?): Boolean {
        val (key, relationshipId) = Pairing.fromQr(qr) ?: return false
        val p = Pairing(key, me, System.currentTimeMillis())
        PairingStore.save(getApplication(), relationshipId, p)
        _pairings.value = PairingStore.loadAll(getApplication())
        return true
    }

    /** Wer auf diesem Handy die App nutzt — gilt für alle Kopplungen */
    fun setMe(me: String?) {
        val all = _pairings.value.mapValues { it.value.copy(me = me) }
        if (all.isEmpty()) return
        PairingStore.saveAll(getApplication(), all)
        _pairings.value = all
    }

    fun unpair(relationshipId: String) {
        PairingStore.remove(getApplication(), relationshipId)
        _pairings.value = PairingStore.loadAll(getApplication())
    }

    /** Abgleich-Datei für eine Beziehung erstellen und über das Teilen-Menü verschicken (z. B. per Messenger) */
    fun shareSync(relationshipId: String, includeMoments: Boolean = true) = viewModelScope.launch {
        shareSyncNow(relationshipId, includeMoments)
    }

    private suspend fun shareSyncNow(relationshipId: String, includeMoments: Boolean) {
        val app = getApplication<Application>()
        val p = _pairings.value[relationshipId] ?: return
        val title = settings.value?.let { s ->
            s.relationships.firstOrNull { it.id == relationshipId }?.let { s.titleOf(it) }
        }.orEmpty()
        try {
            val dir = java.io.File(app.cacheDir, "share").apply { mkdirs() }
            dir.listFiles { f -> f.name.endsWith(".${SyncCodec.EXTENSION}") || f.name.endsWith(".${SyncCodec.OLD_EXTENSION}") }?.forEach { it.delete() }
            val file = java.io.File(dir, SyncCodec.fileName(today.value, title))
            repo.exportSync(file.outputStream(), p, relationshipId, includeMoments)
            val uri = androidx.core.content.FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType(SyncCodec.MIME)
                .putExtra(android.content.Intent.EXTRA_STREAM, uri)
                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = android.content.ClipData.newRawUri(null, uri)
            app.startActivity(
                android.content.Intent.createChooser(send, app.getString(R.string.sync_send))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Abgleich-Datei fehlgeschlagen", e)
            Toast.makeText(app, app.getString(R.string.sync_send_failed), Toast.LENGTH_LONG).show()
        }
    }

    /** Eine geöffnete oder geteilte Abgleich-Datei übernehmen: sie führt die Daten zusammen. */
    fun importFile(uri: Uri) = viewModelScope.launch { importSync(uri) }

    /** Liest höchstens [max] Bytes — genug, um eine Datei zu erkennen, ohne eine große Abgleich-Datei ganz zu laden. */
    private fun readUpTo(input: java.io.InputStream, max: Int): ByteArray {
        val buf = ByteArray(max)
        var n = 0
        while (n < buf.size) {
            val r = input.read(buf, n, buf.size - n)
            if (r < 0) break
            n += r
        }
        return buf.copyOf(n)
    }

    /** Abgleich-Datei vom anderen Handy übernehmen. Der Dateikopf verrät, zu welcher Kopplung
     * die Datei gehört — erst dann wird sie mit genau diesem Schlüssel entschlüsselt. */
    fun importSync(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val pairings = _pairings.value
        if (pairings.isEmpty()) {
            Toast.makeText(app, app.getString(R.string.sync_not_paired), Toast.LENGTH_LONG).show()
            return@launch
        }
        val message = try {
            val match = withContext(Dispatchers.IO) {
                val header = app.contentResolver.openInputStream(uri)?.use { readUpTo(it, 64) }
                    ?: throw java.io.IOException("no input stream")
                pairings.entries.firstOrNull { (_, p) -> SyncCrypto.belongsTo(header, p.key) }
                    ?: throw java.io.IOException("no matching pairing")
            }
            val input = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri) }
                ?: throw java.io.IOException("no input stream")
            val result = input.use { repo.importSync(it, match.value, match.key) }
            _pairings.value = PairingStore.loadAll(app)
            app.getString(R.string.sync_done, result.added, result.changed, result.removed)
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Abgleich fehlgeschlagen", e)
            app.getString(R.string.sync_failed)
        }
        Toast.makeText(app, message, Toast.LENGTH_LONG).show()
    }

    fun setUpdateCheck(enabled: Boolean) = viewModelScope.launch { repo.setUpdateCheck(enabled) }

    /** Sucht sofort nach Updates und meldet das Ergebnis kurz als Hinweis. */
    fun checkUpdatesNow() = viewModelScope.launch {
        val app = getApplication<Application>()
        val message = try {
            val release = UpdateChecker.check(app)
            if (release == null) app.getString(R.string.update_none) else app.getString(R.string.update_available, release.version)
        } catch (_: Exception) {
            app.getString(R.string.update_failed)
        }
        Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
    }

    /** Download-Fortschritt eines Updates in Prozent, null = kein Download */
    val updateProgress: StateFlow<Int?> = UpdateInstaller.progress

    /**
     * Lädt das Update und öffnet direkt den Installationsdialog von Android.
     * Vorher wird kurz neu gesucht, damit immer die neueste APK geladen wird (gespeicherte Treffer
     * können veraltet sein oder von einer älteren App-Version ohne Download-Link stammen).
     */
    fun installUpdate() = viewModelScope.launch {
        val app = getApplication<Application>()
        Toast.makeText(app, app.getString(R.string.update_downloading), Toast.LENGTH_SHORT).show()
        try {
            val apk = UpdateChecker.check(app)?.apkUrl
            if (apk == null) {
                Toast.makeText(app, app.getString(R.string.update_none), Toast.LENGTH_SHORT).show()
                return@launch
            }
            UpdateInstaller.downloadAndInstall(app, apk)
        } catch (e: Exception) {
            android.util.Log.w("OurDays", "Update fehlgeschlagen", e)
            Toast.makeText(app, app.getString(R.string.update_download_failed), Toast.LENGTH_LONG).show()
        }
    }

    fun sendTestNotification() {
        settings.value?.let { Notifier.showTest(getApplication(), it) }
    }
}

/**
 * Widget picker (Home screen settings): every widget the user can add, in picker order.
 * [key] names the widget for the pin flow — MainActivity maps it to the matching
 * receiver (LoveCardWidgetReceiver for "love_card", LiveCounterWidgetReceiver
 * for "live", …). Round 3: exactly four widgets, nothing else.
 * The list lives here so the picker order is defined in exactly one place.
 */
data class WidgetPickerItem(
    val key: String,
    @StringRes val name: Int,
    @StringRes val description: Int,
)

/** All widgets in the picker: the Love card first, then Live, Moments, Special moment. */
val widgetPickerItems = listOf(
    WidgetPickerItem("love_card", R.string.widget_r3_love_name, R.string.widget_r3_love_description),
    WidgetPickerItem("live", R.string.widget_r3_live_name, R.string.widget_r3_live_description),
    WidgetPickerItem("moments", R.string.widget_r3_moments_name, R.string.widget_r3_moments_description),
    WidgetPickerItem("special_moment", R.string.widget_r3_special_name, R.string.widget_r3_special_description),
)

/**
 * Live preview content for one picker entry — real numbers from [settings], never
 * static sample numbers (the launcher preview layouts show no numbers at all).
 * [big] is the large number on the card (days together / days to go), [lines] the
 * smaller lines underneath it.
 */
data class WidgetPreview(val big: String?, val lines: List<String>)

fun widgetPreview(context: Context, settings: LoveSettings, key: String, today: LocalDate): WidgetPreview {
    // The one shared day count: the Love card, the Live counter and this
    // preview all read it, so they can never disagree by a day.
    val days = LoveMath.daysTogether(settings.startDate, today)
    val future = settings.startDate.isAfter(today)
    val next = LoveMath.upcoming(settings.startDate, today, 1).firstOrNull()
    val label = if (future) {
        context.getString(R.string.widget_days_until)
    } else {
        context.resources.getQuantityString(R.plurals.unit_days_together, days.toInt())
    }
    val nextLine = if (next != null && !future) {
        context.getString(R.string.widget_next, Texts.milestoneTitle(context, next))
    } else {
        null
    }
    return when (key) {
        "live" -> {
            val span = liveSpan(settings.startDateTime, LocalDateTime.now())
            val detail = listOfNotNull(
                Texts.count(context, R.plurals.years, span.years.toLong()).takeIf { span.years > 0 },
                Texts.count(context, R.plurals.months, span.months.toLong()).takeIf { span.months > 0 || span.years > 0 },
                Texts.count(context, R.plurals.days, span.days.toLong()),
            ).joinToString(" · ")
            val hours = context.getString(
                R.string.widget_live_hours,
                formatNumber(span.totalHours),
                formatNumber(span.totalMinutes % 60),
            )
            WidgetPreview(formatNumber(days), listOfNotNull(label, detail, hours))
        }
        "moments" -> {
            val recent = MomentsCarouselWidget.recent(settings.visibleMoments)
            if (recent.isEmpty()) {
                WidgetPreview(
                    null,
                    listOf(
                        context.getString(R.string.widget_moments_empty),
                        context.getString(R.string.widget_moments_empty_hint),
                    ),
                )
            } else {
                WidgetPreview(null, recent.map { "${it.title} · ${Texts.mediumDate(it.date)}" })
            }
        }
        "special_moment" -> {
            val choice = WidgetSpecialMoment.load(context)
            if (choice == null) {
                WidgetPreview(
                    null,
                    listOf(
                        context.getString(R.string.widget_r3_special_empty),
                        context.getString(R.string.widget_r3_special_empty_hint),
                    ),
                )
            } else {
                val target = WidgetSpecialMoment.targetDate(choice.date, today)
                WidgetPreview(
                    formatNumber(ChronoUnit.DAYS.between(today, target)),
                    listOf(choice.title, Texts.mediumDate(target)),
                )
            }
        }
        // Love card: names, days together and the next special day — like the real widget.
        else -> WidgetPreview(
            formatNumber(days),
            listOfNotNull(
                app.ourdays.data.Names.join(settings.shownNames()),
                label,
                nextLine,
            ),
        )
    }
}

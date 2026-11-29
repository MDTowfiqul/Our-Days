package app.ourdays.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.view.drawToBitmap
import app.ourdays.data.LoveSettings
import app.ourdays.data.Surprise
import app.ourdays.data.SurpriseOccasions
import org.junit.Assert.assertEquals
import ourdays.app.R
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Rendert die Screens als PNG nach app/build/screenshots, um das Design ohne
 * Gerät prüfen zu können: ./gradlew testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// 1233 x 2460 px: Seitenverhältnis max. 2:1, wie vom Play Store verlangt
@Config(sdk = [35], qualifiers = "w411dp-h820dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val settings = LoveSettings.couple("Towfiqul", "Ainon", LocalDate.of(2025, 3, 15)).copy(onboardingDone = true)
    private val today = LocalDate.of(2025, 8, 15)

    @Test
    fun guideScreen() = shot("guide_screen") { GuideScreen(onBack = {}) }

    @Test
    fun homeLongNames() = shot("home_long_names") {
        val long = settings.copy(
            people = settings.people.mapIndexed { i, p ->
                p.copy(name = if (i == 0) "Towfiqul Islam" else "Ainon Nahar")
            },
        )
        HomeScreen(long, today, {}, {})
    }

    // Drei lange Namen: sie stehen untereinander — Name, Herz, Name, Herz, Name
    @Test
    fun homeThreeLongNames() = shot("home_three_long_names") {
        val three = settings.copy(
            people = listOf(
                app.ourdays.data.Person("a", "Towfiqul"),
                app.ourdays.data.Person("b", "MD. Tariqul Islam"),
                app.ourdays.data.Person("c", "MD. Zahidul Islam"),
            ),
            relationships = listOf(
                app.ourdays.data.Relationship("r1", listOf("a", "b", "c"), LocalDate.of(1999, 5, 11)),
            ),
            selected = "r1",
        )
        HomeScreen(three, today, {}, {})
    }

    // Alle sechs Namen: Reihen zu dritt — Name, Herz, Name, Herz, Name, Herz / Name, Herz, Name
    @Test
    fun homeAllNames() = shot("home_all_names") {
        val all = settings.copy(
            people = listOf(
                app.ourdays.data.Person("a", "Towfiqul"),
                app.ourdays.data.Person("s", "Ainon"),
                app.ourdays.data.Person("r", "Rafiqul Islam"),
                app.ourdays.data.Person("m", "Samsun Nahar"),
                app.ourdays.data.Person("t", "MD. Tariqul Islam"),
                app.ourdays.data.Person("z", "MD. Zahidul Islam"),
            ),
            relationships = listOf(
                app.ourdays.data.Relationship("r1", listOf("a", "s"), LocalDate.of(2026, 5, 31)),
                app.ourdays.data.Relationship("r2", listOf("a", "r", "m"), LocalDate.of(1999, 5, 11)),
                app.ourdays.data.Relationship("r3", listOf("a", "t", "z"), LocalDate.of(1999, 5, 11)),
            ),
            selected = app.ourdays.data.ALL_RELATIONSHIPS,
        )
        HomeScreen(all, today, {}, {})
    }

    @Test
    fun home() = shot("home") { HomeScreen(settings, today, {}, {}) }

    @Test
    fun homeBengali() = shot("home", lang = "bn") { HomeScreen(settings, today, {}, {}) }

    @Test
    fun homeDistanceBengali() = shot("home_distance", lang = "bn") {
        val far = settings.relationships.map { it.copy(distance = true, farZone = "America/New_York", nextMeeting = today.plusDays(12)) }
        HomeScreen(settings.copy(relationships = far), today, {}, {})
    }

    @Test
    fun liveBengali() = shot("live", lang = "bn") {
        LiveScreen(settings, active = false, now = java.time.LocalDateTime.of(2025, 8, 15, 12, 46, 33))
    }

    @Test
    fun settingsBengali() = shot("settings", lang = "bn") {
        SettingsScreen(settings, true)
    }

    @Test
    fun settingsPhotoBengali() = shot("settings_photo", lang = "bn") {
        SettingsScreen(
            settings, true,
            initialPage = SettingsPage.Photo,
        )
    }

    @Test
    fun settingsAbout() = shot("settings_about") {
        SettingsScreen(
            settings, true,
            initialPage = SettingsPage.About,
        )
    }

    @Test
    fun settingsResetBengali() = shot("settings_reset", lang = "bn") {
        SettingsScreen(
            settings, true,
            initialPage = SettingsPage.Reset,
        )
    }

    private val poly = settings.copy(
        people = listOf(
            app.ourdays.data.Person("a", "Towfiqul"),
            app.ourdays.data.Person("s", "Ainon", "they/them"),
            app.ourdays.data.Person("k", "Kim", "sie/ihr"),
        ),
        relationships = listOf(
            app.ourdays.data.Relationship("r1", listOf("a", "s"), LocalDate.of(2025, 3, 15)),
            app.ourdays.data.Relationship("r2", listOf("a", "k"), LocalDate.of(2024, 6, 1), label = "Nesting-Partner*in"),
        ),
        selected = app.ourdays.data.ALL_RELATIONSHIPS,
    )

    @Test
    fun homePolyBengali() = shot("home_poly", lang = "bn") { HomeScreen(poly, today, {}, {}) }

    @Test
    fun homePolyOneBengali() = shot("home_poly_one", lang = "bn") { HomeScreen(poly.copy(selected = "r2"), today, {}, {}) }

    @Test
    fun settingsPeopleBengali() = shot("settings_people", lang = "bn") {
        SettingsScreen(poly, true, initialPage = SettingsPage.Couple)
    }

    @Test
    fun settingsPeopleCoupleBengali() = shot("settings_people_couple", lang = "bn") {
        SettingsScreen(settings, true, initialPage = SettingsPage.Couple)
    }

    private val polyEnglish = poly.copy(
        people = poly.people.map { if (it.id == "k") it.copy(pronouns = "she/her") else it },
        relationships = poly.relationships.map { if (it.id == "r2") it.copy(label = "Nesting partner") else it },
    )

    @Test
    fun homePoly() = shot("home_poly") { HomeScreen(polyEnglish, today, {}, {}) }

    @Test
    fun sync() = shot("sync") { SettingsScreen(settings, true, initialPage = SettingsPage.Sync) }

    @Test
    fun syncBengali() = shot("sync", lang = "bn") { SettingsScreen(settings, true, initialPage = SettingsPage.Sync) }

    // Echte Bildschirmfotos für die Anleitung in der App („How to pair & sync“):
    // die Anleitung zeigt diese PNGs, keine gezeichneten Handy-Attrappen.
    // SyncPage ist ein Spalten-Fragment und braucht eine Spalte mit Bildlauf wie in
    // der App; Dialoge leben in einem eigenen Fenster und erscheinen in drawToBitmap
    // nicht — darum wird ihr Inhalt hier direkt gerendert.
    private val guidePairing = mapOf(
        app.ourdays.data.PeopleCodec.MAIN_ID to app.ourdays.data.Pairing.create("a"),
    )

    @Test
    fun guideSyncUnpaired() = shot("guide_sync_unpaired") {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SyncPage(settings, emptyMap(), SyncActions())
        }
    }

    @Test
    fun guideSyncPaired() = shot("guide_sync_paired") {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SyncPage(settings, guidePairing, SyncActions())
        }
    }

    @Test
    fun guideQrDialog() = shot("guide_qr") {
        val pairing = guidePairing.getValue(app.ourdays.data.PeopleCodec.MAIN_ID)
        Column(Modifier.padding(24.dp)) {
            Text(stringResource(R.string.sync_show_qr), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            QrDialogContent(pairing, app.ourdays.data.PeopleCodec.MAIN_ID)
        }
    }

    @Test
    fun guideSendScope() = shot("guide_send_scope") {
        Column(Modifier.padding(24.dp)) {
            Text(stringResource(R.string.sync_send_scope_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            SendScopeContent(true) {}
        }
    }

    // Einfacher Willkommens-Bildschirm (wie früher) — nur prüfen, dass er
    // ohne Absturz aufgebaut wird. Weiter geht es nach 2 Sekunden von selbst.
    @Test
    fun introWelcome() = shot("intro_welcome") { IntroScreen(onContinue = {}) }

    @Test
    fun privacy() = shot("privacy") {
        SettingsScreen(settings.copy(discreet = true), true, appLock = true, initialPage = SettingsPage.Privacy)
    }

    @Test
    fun privacyBengali() = shot("privacy", lang = "bn") {
        SettingsScreen(settings.copy(discreet = true), true, appLock = true, initialPage = SettingsPage.Privacy)
    }

    @Test
    fun liveFocusedBengali() = shot(
        "live_focused",
        lang = "bn",
        before = { compose.onNodeWithText("৩৩ সেকেন্ড").performClick() },
    ) {
        LiveScreen(settings, active = false, now = java.time.LocalDateTime.of(2025, 8, 15, 12, 46, 33))
    }

    @Test
    fun liveFocusEndsAfterAFewSeconds() {
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("bn-BD"))
        org.robolectric.RuntimeEnvironment.setQualifiers("+bn")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LoveTheme { LiveScreen(settings, active = false, now = java.time.LocalDateTime.of(2025, 8, 15, 12, 46, 33)) }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("৩৩ সেকেন্ড").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("৩৩ সেকেন্ড").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(4000)
        compose.onNodeWithText("৩৩ সেকেন্ড").assertExists()
    }

    @Test
    fun homeWithoutLiveAndMoments() = shot("home_only_overview", lang = "bn") {
        HomeScreen(settings.copy(showLive = false, showMoments = false), today, {}, {})
    }

    @Test
    fun homeDark() = shot("home_dark", dark = true) { HomeScreen(settings.copy(presetIndex = 3), today, {}, {}) }

    @Test
    fun settings() = shot("settings") {
        SettingsScreen(settings, true)
    }

    @Test
    fun live() = shot("live") {
        LiveScreen(settings, active = false, now = java.time.LocalDateTime.of(2025, 8, 15, 12, 46, 33))
    }

    @Test
    fun onboardingWelcome() = onboarding(0)

    @Test
    fun onboardingDarkBengali() = shot("onboarding_1_dark", dark = true, lang = "bn") {
        OnboardingScreen(
            settings, false, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {},
            step = 1, onStep = {},
        )
    }

    @Test
    fun onboardingNames() = onboarding(1)

    @Test
    fun onboardingDate() = onboarding(2)

    @Test
    fun onboardingPhoto() = onboarding(3)

    @Test
    fun onboardingNotify() = onboarding(4)

    private val withMoments = settings.copy(
        moments = listOf(
            app.ourdays.data.Moment("1", "Kennengelernt", LocalDate.of(2025, 1, 20), "Auf der Geburtstagsfeier von Mia"),
            app.ourdays.data.Moment("2", "Erstes Date", LocalDate.of(2025, 2, 14), "Kino und danach Pizza"),
            app.ourdays.data.Moment("3", "Erster Urlaub", LocalDate.of(2025, 7, 5), "Eine Woche an der Ostsee"),
        ),
    )

    @Test
    fun momentsEmpty() = shot("moments_empty", lang = "bn") { MomentsScreen(settings, today, {}, {}) }

    @Test
    fun moments() = shot("moments", lang = "bn") { MomentsScreen(withMoments, today, {}, {}) }

    @Test
    fun momentsCalendar() = shot(
        "moments_calendar",
        lang = "bn",
        before = { compose.onNodeWithText("ক্যালেন্ডার").performClick() },
    ) { MomentsScreen(withMoments, today.withDayOfMonth(20).minusMonths(5), {}, {}) }

    @Test
    fun momentsCalendarPhotos() = shot(
        "moments_calendar_photos",
        lang = "bn",
        before = { compose.onNodeWithText("ক্যালেন্ডার").performClick() },
    ) { MomentsScreen(withMoments, today, {}, {}) }

    @Test
    fun momentsGallery() = shot(
        "moments_gallery",
        lang = "bn",
        before = { compose.onNodeWithText("Gallery").performClick() },
    ) { MomentsScreen(withMoments, today, {}, {}) }

    @Test
    fun momentsCalendarNoPhotoDayOpensMoment() {
        // Tag ohne Foto muss tippbar sein (Review: PhotoCalendarView, Fallback-Box)
        var opened: app.ourdays.data.Moment? = null
        val single = settings.copy(
            moments = listOf(
                app.ourdays.data.Moment("3", "Erster Urlaub", LocalDate.of(2025, 8, 5), "Eine Woche an der Ostsee"),
            ),
        )
        shot("moments_calendar_tap", lang = "bn", before = {
            compose.onNodeWithText("ক্যালেন্ডার").performClick()
            compose.onNodeWithText("5", substring = false).performClick()
        }) { MomentsScreen(single, today, {}, { opened = it }) }
        assertEquals("Erster Urlaub", opened?.title)
    }

    @Test
    fun momentsCalendarPhotoDayShowsNumber() {
        // Tag mit Foto zeigt die Tagesnummer als Chip + Wochentag-Kopfzeile (Review)
        val withPhoto = settings.copy(
            moments = listOf(
                app.ourdays.data.Moment(
                    "3", "Erster Urlaub", LocalDate.of(2025, 8, 5), "Eine Woche an der Ostsee",
                    photoPaths = listOf("/tmp/does-not-exist.jpg"),
                ),
            ),
        )
        shot("moments_calendar_day_number", lang = "bn", before = {
            compose.onNodeWithText("ক্যালেন্ডার").performClick()
            compose.onNodeWithText("5", substring = false).assertIsDisplayed()
            val firstDay = java.time.temporal.WeekFields.of(java.util.Locale.getDefault()).firstDayOfWeek
            compose.onNodeWithText(
                firstDay.getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault()),
                substring = false,
            ).assertExists()
        }) { MomentsScreen(withPhoto, today, {}, {}) }
    }

    @Test
    fun momentsEnglish() = shot("moments") {
        MomentsScreen(
            settings.copy(
                moments = listOf(
                    app.ourdays.data.Moment("1", "How we met", LocalDate.of(2025, 1, 20), "At Mia's birthday party"),
                    app.ourdays.data.Moment("2", "First date", LocalDate.of(2025, 2, 14), "Movies and pizza afterwards"),
                    app.ourdays.data.Moment("3", "First trip", LocalDate.of(2025, 7, 5), "A week by the sea"),
                ),
            ),
            today,
            {},
            {},
        )
    }

    @Test
    fun momentEditor()= shot("moment_editor", lang = "bn") {
        MomentEditorScreen(withMoments.moments[1], null, today, {}, { _, _, _ -> }, {})
    }

    @Test
    fun homeWithMomentsTab() = shot("home_moments_tab", lang = "bn") { HomeScreen(withMoments, today, {}, {}) }

    @Test
    fun licenses() = shot("licenses", lang = "bn") { LicensesScreen(onBack = {}) }

    @Test
    fun editor() = shot("editor") { PhotoEditorScreen(settings, {}, {}, { _, _, _ -> }) }

    @Test
    fun onboardingPhotoBengali() = shot("onboarding_3", lang = "bn") {
        OnboardingScreen(
            settings, false, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {},
            step = 3, onStep = {},
        )
    }

    // Spaß-Seite mit gesetztem letztem Treffen, Küssen und je einer offenen und einer geöffneten Überraschung
    private val funSettings = settings.copy(
        lastMet = mapOf("main" to LocalDate.of(2025, 8, 12).toEpochDay()),
        kisses = mapOf("main" to 7),
        missLevels = mapOf("main" to 4),
        surprises = listOf(
            Surprise(relationshipId = "main", occasion = SurpriseOccasions.BIRTHDAY, message = "Happy birthday, my love!", from = "b", createdAt = 1000L),
            Surprise(relationshipId = "main", occasion = SurpriseOccasions.EID, message = "Eid Mubarak!", from = "b", createdAt = 2000L, revealed = true),
        ),
    )

    @Test
    fun funTab() = shot("fun_tab") {
        FunScreen(funSettings, now = LocalDateTime.of(2025, 8, 15, 10, 30, 45))
    }

    @Test
    fun funTabBengali() = shot("fun_tab", lang = "bn") {
        FunScreen(funSettings, now = LocalDateTime.of(2025, 8, 15, 10, 30, 45))
    }

    @Test
    fun funHub() = shot("fun_hub", before = {
        compose.onNodeWithText("Fun by relationship").assertIsDisplayed()
        compose.onNodeWithText("Our games").assertIsDisplayed()
        compose.onNodeWithText("Focus together").assertIsDisplayed()
        compose.onNodeWithText("Watch together").assertIsDisplayed()
    }) {
        FunHub(settings) {}
    }

    private fun onboarding(step: Int) = shot("onboarding_$step") {
        OnboardingScreen(
            settings, false, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {},
            step = step, onStep = {},
        )
    }

    private fun shot(
        name: String,
        dark: Boolean = false,
        lang: String = "en",
        before: () -> Unit = {},
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        java.util.Locale.setDefault(if (lang == "bn") java.util.Locale.forLanguageTag("bn-BD") else java.util.Locale.US)
        org.robolectric.RuntimeEnvironment.setQualifiers("+$lang")
        if (dark) org.robolectric.RuntimeEnvironment.setQualifiers("+night")
        compose.setContent { LoveTheme(content = content) }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        before()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        val bitmap = compose.activity.window.decorView.drawToBitmap()
        val dir = File("build/screenshots/$lang").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

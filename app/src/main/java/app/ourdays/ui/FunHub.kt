package app.ourdays.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ourdays.data.LoveSettings
import app.ourdays.data.Pairing
import app.ourdays.data.SurpriseOccasions
import app.ourdays.data.focusUrl
import app.ourdays.data.gamesIndexUrl
import app.ourdays.data.roomCodeForPairing
import app.ourdays.data.watchUrl
import app.ourdays.ui.OurChatScreen
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import ourdays.app.R

/** Die vier Bereiche der Spaß-Seite */
enum class FunSection(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val iconAsset: String,
    val accent: Color,
) {
    SURPRISE(R.string.fun_hub_surprise, R.string.fun_hub_surprise_sub, "lottie/heart.json", Color(0xFFFF4D8D)),
    GAMES(R.string.fun_hub_games, R.string.fun_hub_games_sub, "lottie/target.json", Color(0xFF2196F3)),
    FOCUS(R.string.fun_hub_focus, R.string.fun_hub_focus_sub, "lottie/clock.json", Color(0xFF2E7D32)),
    WATCH(R.string.fun_hub_watch, R.string.fun_hub_watch_sub, "lottie/youtube.json", Color(0xFFC2185B)),
}

/** Vorlage je Beziehungstyp: eigene Farbe und eigene Worte, gleiche Abläufe */
enum class FunType(
    val accent: Color,
    @StringRes val missTitle: Int,
    @StringRes val missSubtitle: Int,
    @StringRes val sendLabel: Int,
    val sendIsKiss: Boolean,
    @StringRes val planDate: Int,
    @StringRes val label: Int,
    val notes: List<Int>,
) {
    COUPLE(
        Color(0xFFFF4D8D),
        R.string.fun_miss_title, R.string.fun_miss_subtitle, R.string.fun_kiss, true,
        R.string.fun_plan_date, R.string.fun_who_partner,
        listOf(
            R.string.fun_note_1, R.string.fun_note_2, R.string.fun_note_3, R.string.fun_note_4,
            R.string.fun_note_5, R.string.fun_note_6, R.string.fun_note_7, R.string.fun_note_8,
        ),
    ),
    FAMILY(
        Color(0xFFFFB703),
        R.string.fun_miss_title_family, R.string.fun_miss_subtitle_family, R.string.fun_love, false,
        R.string.fun_plan_date_family, R.string.fun_who_family,
        listOf(R.string.fun_note_family_1, R.string.fun_note_family_2, R.string.fun_note_family_3, R.string.fun_note_family_4),
    ),
    FRIENDS(
        Color(0xFF00B8A9),
        R.string.fun_miss_title_friends, R.string.fun_miss_subtitle_friends, R.string.fun_love, false,
        R.string.fun_plan_date_friends, R.string.fun_who_friends,
        listOf(R.string.fun_note_friends_1, R.string.fun_note_friends_2, R.string.fun_note_friends_3, R.string.fun_note_friends_4),
    ),
    OTHERS(
        Color(0xFFAE52FF),
        R.string.fun_miss_title_others, R.string.fun_miss_subtitle_others, R.string.fun_love, false,
        R.string.fun_plan_date_others, R.string.fun_who_others,
        listOf(R.string.fun_note_others_1, R.string.fun_note_others_2, R.string.fun_note_others_3, R.string.fun_note_others_4),
    ),
}

/** Auswahl auf der zweiten Überraschungs-Seite: ein Anlass oder eine Plan-Aktion */
private sealed interface SurprisePick {
    data class Occasion(val occasion: String) : SurprisePick
    data object PlanDate : SurprisePick
    data object PlanTrip : SurprisePick
}

/**
 * Vorlage für eine Beziehung: Die Beziehungen speichern keinen Typ, darum ist
 * die gerade gezeigte (Haupt-)Beziehung das Paar, alle anderen neutral.
 */
private fun funTypeForRelationship(settings: LoveSettings, relationshipId: String): FunType =
    if (relationshipId == settings.relationship.id) FunType.COUPLE else FunType.OTHERS

/**
 * Spaß-Tab: erst die vier Bereiche, dann der gewählte Bereich.
 *
 * Zurück gibt es nur hier, einmal: Chat > Miss-you-Seite > Überraschungs-Dialog
 * (der Dialog schließt sich selbst) > Überraschungs-Seite 2 > Seite 1 > Hub.
 * Früher standen hier zwei BackHandler mit voneinander abhängigen Bedingungen —
 * die Seite „Für wen ist das?“ hatte keinen eigenen Zurück-Weg, und Zurück von
 * dort ließ die App abstürzen.
 */
@Composable
fun FunTab(
    settings: LoveSettings,
    funActions: FunActions,
    pairedIds: Set<String>,
    pairings: Map<String, Pairing> = emptyMap(),
) {
    var section by remember { mutableStateOf<FunSection?>(null) }
    var showChat by remember { mutableStateOf(false) }
    // Überraschungs-Ablauf: gewählte Beziehung (Seite 1) und Auswahl (Seite 2)
    var surpriseRelId by remember { mutableStateOf<String?>(null) }
    var surprisePick by remember { mutableStateOf<SurprisePick?>(null) }
    // Miss-you-Seite (FunScreen) für eine gewählte Beziehung
    var missYouRelId by remember { mutableStateOf<String?>(null) }
    BackHandler(
        enabled = showChat || missYouRelId != null || surprisePick != null ||
            surpriseRelId != null || section != null,
    ) {
        when {
            showChat -> showChat = false
            missYouRelId != null -> missYouRelId = null
            surprisePick != null -> surprisePick = null
            surpriseRelId != null -> surpriseRelId = null
            section != null -> section = null
        }
    }
    if (showChat) {
        OurChatScreen(onBack = { showChat = false })
        return
    }
    when (section) {
        null -> FunHub(settings) { section = it }
        FunSection.SURPRISE -> {
            val missRelId = missYouRelId
            val relId = surpriseRelId
            when {
                missRelId != null -> FunScreen(
                    settings,
                    funActions,
                    pairedIds,
                    funType = funTypeForRelationship(settings, missRelId),
                    relationshipId = missRelId,
                    onBack = { missYouRelId = null },
                )
                relId == null -> SurpriseRelationshipPicker(
                    settings,
                    onBack = { section = null },
                    onPick = { surpriseRelId = it },
                )
                else -> {
                    SurpriseChoicePicker(
                        settings,
                        relId,
                        onBack = { surpriseRelId = null },
                        onPick = { surprisePick = it },
                        onMissYou = { missYouRelId = relId },
                    )
                    when (val pick = surprisePick) {
                        is SurprisePick.Occasion -> SurpriseComposer(
                            settings,
                            pairedIds,
                            funActions,
                            preselectedRelationshipId = relId,
                            preselectedOccasion = pick.occasion,
                        ) { surprisePick = null }
                        SurprisePick.PlanDate -> DateWizard(
                            settings,
                            preselectedRelationshipId = relId,
                        ) { surprisePick = null }
                        SurprisePick.PlanTrip -> TripWizard(
                            settings,
                            preselectedRelationshipId = relId,
                        ) { surprisePick = null }
                        null -> Unit
                    }
                }
            }
        }
        FunSection.GAMES -> {
            val pairing = pairings[settings.relationship.id]
            if (pairing == null) {
                FunNotPaired(FunSection.GAMES.title) { section = null }
            } else {
                GameWebView(gamesIndexUrl(roomCodeForPairing(pairing)), onBack = { section = null }, onChatClick = { showChat = true })
            }
        }
        FunSection.FOCUS -> {
            val pairing = pairings[settings.relationship.id]
            if (pairing == null) {
                FunNotPaired(FunSection.FOCUS.title) { section = null }
            } else {
                GameWebView(focusUrl(roomCodeForPairing(pairing)), titleRes = FunSection.FOCUS.title, onBack = { section = null }, onChatClick = { showChat = true })
            }
        }
        FunSection.WATCH -> {
            val pairing = pairings[settings.relationship.id]
            if (pairing == null) {
                FunNotPaired(FunSection.WATCH.title) { section = null }
            } else {
                GameWebView(watchUrl(roomCodeForPairing(pairing)), titleRes = FunSection.WATCH.title, onBack = { section = null }, onChatClick = { showChat = true })
            }
        }
    }
}

/** Zurück-Pfeil mit Titel, wie in der Spiele-Ansicht */
@Composable
private fun SurpriseTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), modifier = Modifier.size(24.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

/** Die vier Bereichs-Karten mit animiertem Icon (useanimations, Lottie) */
@Composable
fun FunHub(settings: LoveSettings, onSection: (FunSection) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(stringResource(R.string.fun_hub_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            settings.namesOf(settings.relationship),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        FunSection.entries.forEach { section ->
            Card(
                onClick = { onSection(section) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionIcon(section.iconAsset)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(section.subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}

/** Überraschung, Seite 1: alle Beziehungen mit ihren Namen — nicht nur die vier Typen */
@Composable
private fun SurpriseRelationshipPicker(
    settings: LoveSettings,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(R.string.fun_surprise_pick_who), onBack)
        Spacer(Modifier.height(16.dp))
        settings.relationships.forEach { r ->
            val funType = funTypeForRelationship(settings, r.id)
            Card(
                onClick = { onPick(r.id) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(funType.accent),
                    )
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(settings.namesOf(r), style = MaterialTheme.typography.titleMedium)
                        if (r.label.isNotBlank()) {
                            Text(
                                r.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}

/**
 * Überraschung, Seite 2: alle Anlässe aus dem Katalog plus Date, Reise und
 * Miss-you — die drei öffnen die bestehenden Abläufe aus FunScreen.kt.
 */
@Composable
private fun SurpriseChoicePicker(
    settings: LoveSettings,
    relationshipId: String,
    onBack: () -> Unit,
    onPick: (SurprisePick) -> Unit,
    onMissYou: () -> Unit,
) {
    val rel = settings.relationships.firstOrNull { it.id == relationshipId } ?: settings.relationship
    val funType = funTypeForRelationship(settings, relationshipId)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(R.string.fun_surprise_pick_what), onBack)
        Text(
            settings.namesOf(rel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        SurpriseOccasions.ALL.forEach { occ ->
            FunActionCard(
                Icons.Rounded.CardGiftcard,
                occasionTitle(occ),
                stringResource(R.string.fun_surprise_send_sub),
            ) { onPick(SurprisePick.Occasion(occ)) }
        }
        FunActionCard(
            Icons.Rounded.CalendarMonth,
            stringResource(funType.planDate),
            stringResource(R.string.fun_plan_date_sub),
        ) { onPick(SurprisePick.PlanDate) }
        FunActionCard(
            Icons.Rounded.FlightTakeoff,
            stringResource(R.string.fun_plan_trip),
            stringResource(R.string.fun_plan_trip_sub),
        ) { onPick(SurprisePick.PlanTrip) }
        FunActionCard(
            Icons.Rounded.Favorite,
            stringResource(R.string.fun_surprise_miss_you),
            stringResource(R.string.fun_surprise_miss_you_sub),
        ) { onMissYou() }
        Spacer(Modifier.height(72.dp))
    }
}

/** Ohne Kopplung gibt es keinen Raum-Code — erst koppeln, dann spielen */
@Composable
private fun FunNotPaired(@StringRes titleRes: Int, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SurpriseTopBar(stringResource(titleRes), onBack)
        Spacer(Modifier.height(64.dp))
        Text(
            stringResource(R.string.game_not_paired),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Animiertes Icon aus assets/lottie. Die useanimations-Icons sind schwarz
 * gezeichnet, darum liegen sie auf einem weißen Kreis — so lesen sie sich
 * im hellen wie im dunklen Design.
 */
@Composable
private fun SectionIcon(asset: String, sizeDp: Int = 48) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    androidx.compose.foundation.layout.Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        LottieAnimation(
            composition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size((sizeDp * 0.72f).dp),
        )
    }
}

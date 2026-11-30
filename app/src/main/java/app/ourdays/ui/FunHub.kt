package app.ourdays.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ourdays.data.LoveSettings
import app.ourdays.data.Pairing
import app.ourdays.data.SurpriseOccasions
import app.ourdays.data.roomCodeForPairing
import app.ourdays.ui.games.FocusScreen
import app.ourdays.ui.games.GamesListScreen
import app.ourdays.ui.games.NativeGame
import app.ourdays.ui.games.NeverHaveIEverScreen
import app.ourdays.ui.games.QuizScreen
import app.ourdays.ui.games.ThisOrThatScreen
import app.ourdays.ui.games.TwoTruthsScreen
import app.ourdays.ui.games.WatchScreen
import app.ourdays.ui.games.WouldYouRatherScreen
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import ourdays.app.R

/**
 * The Fun sections. Order is the hub order: Our Chat FIRST (the user's
 * standing order), then Surprise, Our games, Focus together, Watch together.
 * [cardColor]/[darkText] are the chunky POUCH-style hub cards; [accent] is
 * the section's brand colour for in-section use.
 */
enum class FunSection(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val iconAsset: String?,
    val materialIcon: ImageVector?,
    val accent: Color,
    val cardColor: Color,
    val darkText: Boolean,
) {
    CHAT(R.string.fun_hub_chat, R.string.fun_hub_chat_sub, null, Icons.Rounded.ChatBubble, Color(0xFFFFC531), Color(0xFFFFC531), true),
    SURPRISE(R.string.fun_hub_surprise, R.string.fun_hub_surprise_sub, "lottie/heart.json", null, Color(0xFFFF4D8D), Color(0xFFFFF6E5), true),
    GAMES(R.string.fun_hub_games, R.string.fun_hub_games_sub, "lottie/target.json", null, Color(0xFF2196F3), Color(0xFF2E7CF6), false),
    FOCUS(R.string.fun_hub_focus, R.string.fun_hub_focus_sub, "lottie/clock.json", null, Color(0xFF2E7D32), Color(0xFF2FBF71), false),
    WATCH(R.string.fun_hub_watch, R.string.fun_hub_watch_sub, "lottie/youtube.json", null, Color(0xFFC2185B), Color(0xFFFF5C8A), false),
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
 * All games, Focus and Watch are NATIVE Compose now — no WebView anywhere on
 * this path (the old GameWebView calls are gone; ui/GameWebView.kt stays in
 * the repo unused, it cannot be deleted through the push tool). The floating
 * Our Chat button sits over every game / Focus / Watch screen.
 *
 * HUD + swipe: [onInSectionChange] reports upward whether any Fun section
 * (including a game, Our Chat, or a Surprise step) is open, so HomeScreen
 * can hide the bottom bar and disable pager swiping there. The hub itself
 * (nothing open) reports false.
 *
 * Zurück gibt es nur hier, einmal: Chat > Spiel > Spiele-Liste > Hub,
 * Chat > Miss You (Themen-Karte > Person > Beziehung) > Überraschungs-Seite 2
 * > Seite 1 > Hub — der Überraschungs-Dialog schließt sich selbst.
 */
@Composable
fun FunTab(
    settings: LoveSettings,
    funActions: FunActions,
    pairedIds: Set<String>,
    pairings: Map<String, Pairing> = emptyMap(),
    onInSectionChange: (Boolean) -> Unit = {},
) {
    var section by remember { mutableStateOf<FunSection?>(null) }
    var showChat by remember { mutableStateOf(false) }
    var game by remember { mutableStateOf<NativeGame?>(null) }
    // Überraschungs-Ablauf: gewählte Beziehung (Seite 1) und Auswahl (Seite 2)
    var surpriseRelId by remember { mutableStateOf<String?>(null) }
    var surprisePick by remember { mutableStateOf<SurprisePick?>(null) }
    // Miss-You-Ablauf (rund 3, Item 7): offen, gewählte Beziehung, gewählte Person.
    // Die Beziehung wird hier neu gewählt — Miss You startet immer bei allen
    // Beziehungen, auch wenn auf der Überraschungs-Seite 2 schon eine stand.
    var missYouOpen by remember { mutableStateOf(false) }
    var missYouRelId by remember { mutableStateOf<String?>(null) }
    var missYouPersonId by remember { mutableStateOf<String?>(null) }
    val inSection = section != null || showChat || game != null ||
        missYouOpen || surprisePick != null || surpriseRelId != null
    LaunchedEffect(inSection) { onInSectionChange(inSection) }
    BackHandler(
        enabled = showChat || game != null || missYouOpen || surprisePick != null ||
            surpriseRelId != null || section != null,
    ) {
        when {
            showChat -> showChat = false
            game != null -> game = null
            missYouPersonId != null -> missYouPersonId = null
            missYouRelId != null -> missYouRelId = null
            missYouOpen -> missYouOpen = false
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
        null -> FunHub(settings) { picked ->
            if (picked == FunSection.CHAT) showChat = true else section = picked
        }
        FunSection.CHAT -> {
            // Unreachable: the chat card opens OurChatScreen via showChat
            // (see the FunHub callback above), so section never becomes CHAT.
            Unit
        }
        FunSection.SURPRISE -> {
            val relId = surpriseRelId
            when {
                missYouOpen -> {
                    val missRelId = missYouRelId
                    val missPersonId = missYouPersonId
                    when {
                        missRelId == null -> SurpriseRelationshipPicker(
                            settings,
                            titleRes = R.string.fun_miss_you_title,
                            onBack = { missYouOpen = false },
                            onPick = { missYouRelId = it },
                        )
                        missPersonId == null -> MissYouPersonPicker(
                            settings,
                            missRelId,
                            onBack = { missYouRelId = null },
                            onPick = { missYouPersonId = it },
                        )
                        else -> FunScreen(
                            settings,
                            funActions,
                            funType = funTypeForRelationship(settings, missRelId),
                            relationshipId = missRelId,
                            missPersonName = settings.person(missPersonId)?.name,
                            // Miss You schickt den fertigen Plan direkt —
                            // keine Spiel-Box an den Partner (Item 7).
                            planSendDirect = true,
                            onBack = { missYouPersonId = null },
                        )
                    }
                }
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
                        onMissYou = { missYouOpen = true; missYouRelId = null; missYouPersonId = null },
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
                val roomCode = roomCodeForPairing(pairing)
                when (game) {
                    null -> GamesListScreen(
                        onBack = { section = null },
                        onPick = { game = it },
                    )
                    NativeGame.WOULD_YOU_RATHER -> GameWithChat(onChat = { showChat = true }) {
                        WouldYouRatherScreen(roomCode, onBack = { game = null })
                    }
                    NativeGame.QUIZ -> GameWithChat(onChat = { showChat = true }) {
                        QuizScreen(roomCode, onBack = { game = null })
                    }
                    NativeGame.NEVER_HAVE_I_EVER -> GameWithChat(onChat = { showChat = true }) {
                        NeverHaveIEverScreen(roomCode, onBack = { game = null })
                    }
                    NativeGame.THIS_OR_THAT -> GameWithChat(onChat = { showChat = true }) {
                        ThisOrThatScreen(roomCode, onBack = { game = null })
                    }
                    NativeGame.TWO_TRUTHS -> GameWithChat(onChat = { showChat = true }) {
                        TwoTruthsScreen(roomCode, onBack = { game = null })
                    }
                }
            }
        }
        FunSection.FOCUS -> {
            val pairing = pairings[settings.relationship.id]
            if (pairing == null) {
                FunNotPaired(FunSection.FOCUS.title) { section = null }
            } else {
                GameWithChat(onChat = { showChat = true }) {
                    FocusScreen(roomCodeForPairing(pairing), onBack = { section = null })
                }
            }
        }
        FunSection.WATCH -> {
            val pairing = pairings[settings.relationship.id]
            if (pairing == null) {
                FunNotPaired(FunSection.WATCH.title) { section = null }
            } else {
                GameWithChat(onChat = { showChat = true }) {
                    WatchScreen(roomCodeForPairing(pairing), onBack = { section = null })
                }
            }
        }
    }
}

/** Floating Our Chat button over a game / Focus / Watch screen. */
@Composable
private fun GameWithChat(onChat: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        Box(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            ChatFab(onClick = onChat)
        }
    }
}

/** Zurück-Pfeil mit Titel, wie in der Spiele-Ansicht */
@Composable
private fun SurpriseTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), modifier = Modifier.size(24.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * Fun hub, POUCH-style: bold black background, huge playful headline kept
 * clear of the notch (statusBarsPadding, centred-left headline, never
 * top-left at the notch), and five big chunky coloured cards that fill the
 * whole screen with equal weight — no empty bottom half. The bottom bar
 * still floats over the hub itself, so the column leaves 96 dp clear at
 * the bottom; inside a section the bar is hidden (see FunTab).
 */
@Composable
fun FunHub(settings: LoveSettings, onSection: (FunSection) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
    ) {
        Text(
            stringResource(R.string.fun_hub_headline),
            color = Color.White,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 48.sp,
        )
        Text(
            stringResource(R.string.fun_hub_headline_accent),
            color = Color(0xFFFF6B2C),
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 48.sp,
        )
        Row(
            Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                settings.namesOf(settings.relationship),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 16.sp,
            )
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .rotate(-6f)
                    .background(Color(0xFF2E7CF6), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    stringResource(R.string.fun_hub_sticker),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        FunSection.entries.forEach { section ->
            val textColor = if (section.darkText) Color.Black else Color.White
            Card(
                onClick = { onSection(section) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = section.cardColor),
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionIcon(section.iconAsset, section.materialIcon)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                    ) {
                        Text(
                            stringResource(section.title),
                            color = textColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            stringResource(section.subtitle),
                            color = textColor.copy(alpha = 0.75f),
                            fontSize = 14.sp,
                        )
                    }
                    Text(
                        "›",
                        color = textColor,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Die eine Fun-Box (rund 3, Item 5): die kompakte Form der chunky
 * POUCH-Karten aus dem Hub — gleiche Form (20 dp), gleiche Abstände
 * (20 dp waagerecht, 16 dp senkrecht), Icon im weißen Kreis, ExtraBold-Titel,
 * 14-sp-Untertitel, Chevron als Druck-Hinweis. Jede Box in der Fun-Sektion
 * nutzt dieses Design: [FunBox] für eine einzelne Aktion,
 * [SurpriseOccasionBox] für die fünf Anlässe in einer Box. */
internal val FunBoxColor: Color = Color(0xFFFFF6E5)
internal val FunBoxAccent: Color = Color(0xFFFF4D8D)

@Composable
private fun RowScope.FunBoxRowContent(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    showChevron: Boolean,
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(26.dp))
    }
    Column(Modifier.weight(1f).padding(start = 16.dp)) {
        Text(title, color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitle.isNotBlank()) {
            Text(subtitle, color = Color.Black.copy(alpha = 0.75f), fontSize = 14.sp)
        }
    }
    if (showChevron) {
        Text("›", color = Color.Black, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}

/** Eine einzelne Fun-Box; ohne [onClick] eine stehende Box ohne Chevron. */
@Composable
internal fun FunBox(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    onClick: (() -> Unit)? = null,
    containerColor: Color = FunBoxColor,
    iconTint: Color = Color.Black,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FunBoxRowContent(icon, title, subtitle, iconTint, showChevron = onClick != null)
        }
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
        ) { content() }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
        ) { content() }
    }
}

/** Eine Zeile in einer Gruppen-Box: derselbe Inhalt wie [FunBox], ohne eigene Karte. */
@Composable
private fun FunBoxRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FunBoxRowContent(icon, title, subtitle, iconTint, showChevron = true)
    }
}

/**
 * Die fünf Anlässe in EINER Box (rund 3, Item 5): ein Anlass ist eine Zeile
 * darin, kein eigener Kasten mehr. Der Untertitel ist bei allen derselbe —
 * die Nachricht öffnet sich mit einem kleinen Spiel.
 */
@Composable
private fun SurpriseOccasionBox(onPick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FunBoxColor),
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                stringResource(R.string.fun_surprise_occasion),
                color = Color.Black,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            )
            SurpriseOccasions.ALL.forEachIndexed { index, occ ->
                if (index > 0) {
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = Color.Black.copy(alpha = 0.08f),
                    )
                }
                FunBoxRow(
                    Icons.Rounded.CardGiftcard,
                    occasionTitle(occ),
                    stringResource(R.string.fun_surprise_send_sub),
                    iconTint = FunBoxAccent,
                ) { onPick(occ) }
            }
        }
    }
}

/** Überraschung, Seite 1: alle Beziehungen mit ihren Namen — nicht nur die vier Typen */
@Composable
private fun SurpriseRelationshipPicker(
    settings: LoveSettings,
    titleRes: Int = R.string.fun_surprise_pick_who,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(titleRes), onBack)
        Spacer(Modifier.height(16.dp))
        settings.relationships.forEach { r ->
            val funType = funTypeForRelationship(settings, r.id)
            FunBox(
                Icons.Rounded.Favorite,
                settings.namesOf(r),
                r.label,
                iconTint = funType.accent,
                onClick = { onPick(r.id) },
            )
        }
        Spacer(Modifier.height(72.dp))
    }
}

/**
 * Miss You, Schritt 2 (rund 3, Item 7): wer ist er/sie — die Menschen der
 * gewählten Beziehung. Das Thema der folgenden Karte richtet sich nach der
 * Beziehung ([funTypeForRelationship]: Hauptbeziehung = Paar, sonst neutral);
 * Beziehungen speichern keinen Typ, darum wird hier keiner erfunden.
 */
@Composable
private fun MissYouPersonPicker(
    settings: LoveSettings,
    relationshipId: String,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    val rel = settings.relationships.firstOrNull { it.id == relationshipId } ?: settings.relationship
    val funType = funTypeForRelationship(settings, relationshipId)
    val members = rel.members.mapNotNull { settings.person(it) }.ifEmpty { settings.people }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(R.string.fun_miss_you_pick_person), onBack)
        Text(
            settings.namesOf(rel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        members.forEach { person ->
            FunBox(
                Icons.Rounded.Person,
                person.name,
                person.pronouns,
                iconTint = funType.accent,
                onClick = { onPick(person.id) },
            )
        }
        Spacer(Modifier.height(72.dp))
    }
}

/**
 * Überraschung, Seite 2: die fünf Anlässe in EINER Box, plus Date, Reise und
 * Miss You als eigene Boxen — alle im selben Fun-Box-Design. Date und Reise
 * öffnen die bestehenden Abläufe aus FunScreen.kt (Absender stellt zusammen
 * und schickt; die Frage stellt die Plan-Seite dem Partner).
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
        SurpriseOccasionBox { onPick(SurprisePick.Occasion(it)) }
        FunActionCard(
            Icons.Rounded.CalendarMonth,
            stringResource(funType.planDate),
            stringResource(R.string.fun_r3_plan_date_sub),
        ) { onPick(SurprisePick.PlanDate) }
        FunActionCard(
            Icons.Rounded.FlightTakeoff,
            stringResource(R.string.fun_plan_trip),
            stringResource(R.string.fun_r3_plan_trip_sub),
        ) { onPick(SurprisePick.PlanTrip) }
        FunActionCard(
            Icons.Rounded.Favorite,
            stringResource(R.string.fun_miss_you_title),
            stringResource(R.string.fun_miss_you_sub),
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
 * Animiertes Icon aus assets/lottie (oder ein Material-Icon, wo es kein
 * Lottie gibt — Our Chat). Die useanimations-Icons sind schwarz gezeichnet,
 * darum liegen sie auf einem weißen Kreis — so lesen sie sich im hellen wie
 * im dunklen Design, und auf den bunten Hub-Karten.
 */
@Composable
private fun SectionIcon(asset: String?, materialIcon: ImageVector?, sizeDp: Int = 48) {
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (asset != null) {
            val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
            LottieAnimation(
                composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.size((sizeDp * 0.72f).dp),
            )
        } else if (materialIcon != null) {
            Icon(
                materialIcon,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size((sizeDp * 0.55f).dp),
            )
        }
    }
}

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
 * The Fun sections. Order is the hub order: Contacts FIRST (the user's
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
    CONTACTS(R.string.fun_hub_contacts, R.string.fun_hub_contacts_sub, null, Icons.Rounded.ChatBubble, Color(0xFFFFC531), Color(0xFFFFC531), true),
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

/** Auswahl auf der Überraschungs-Seite: ein Anlass. Plan a date / Plan a trip
 * leben nur noch auf der Miss-You-Seite (FunScreen) — dort waren sie schon. */
private sealed interface SurprisePick {
    data class Occasion(val occasion: String) : SurprisePick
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
 * this path. The floating contacts button sits over every game / Focus /
 * Watch screen.
 *
 * HUD + swipe: [onInSectionChange] reports upward whether any Fun section
 * (including a game, the contacts page, or a Surprise step) is open, so HomeScreen
 * can hide the bottom bar and disable pager swiping there. The hub itself
 * (nothing open) reports false.
 *
 * Zurück gibt es nur hier, einmal: Kontakte > Spiel > Spiele-Liste > Hub,
 * Kontakte > Miss You (Themen-Karte > Person > Beziehung) > Überraschungs-Seite 2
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
    var showContacts by remember { mutableStateOf(false) }
    var game by remember { mutableStateOf<NativeGame?>(null) }
    // Überraschungs-Ablauf (rund 5): erst die Person, dann die fünf Anlässe
    // in einer Box, dann der Dialog — wie der Miss-You-Ablauf.
    var surprisePick by remember { mutableStateOf<SurprisePick?>(null) }
    var surprisePersonId by remember { mutableStateOf<String?>(null) }
    // Miss-You-Ablauf (rund 4): offen, gewählte Person (alle Menschen).
    var missYouOpen by remember { mutableStateOf(false) }
    var missYouPersonId by remember { mutableStateOf<String?>(null) }
    // Spiele / Focus / Watch (rund 5): erst die Person, dann die Aktivität.
    var activityPersonId by remember { mutableStateOf<String?>(null) }
    val inSection = section != null || showContacts || game != null ||
        missYouOpen || surprisePick != null || surprisePersonId != null ||
        activityPersonId != null
    LaunchedEffect(inSection) { onInSectionChange(inSection) }
    BackHandler(
        enabled = showContacts || game != null || missYouOpen || surprisePick != null ||
            surprisePersonId != null || activityPersonId != null || section != null,
    ) {
        when {
            showContacts -> showContacts = false
            game != null -> game = null
            missYouPersonId != null -> missYouPersonId = null
            missYouOpen -> missYouOpen = false
            surprisePick != null -> surprisePick = null
            surprisePersonId != null -> surprisePersonId = null
            activityPersonId != null -> activityPersonId = null
            section != null -> { section = null; activityPersonId = null }
        }
    }
    if (showContacts) {
        OurContactsScreen(settings, onBack = { showContacts = false })
        return
    }
    when (section) {
        null -> FunHub(settings) { picked ->
            if (picked == FunSection.CONTACTS) {
                showContacts = true
            } else {
                // Fresh pick every time a section opens.
                surprisePersonId = null
                activityPersonId = null
                section = picked
            }
        }
        FunSection.CONTACTS -> {
            // Unreachable: the contacts card opens OurContactsScreen via showContacts
            // (see the FunHub callback above), so section never becomes CONTACTS.
            Unit
        }
        FunSection.SURPRISE -> {
            when {
                missYouOpen -> {
                    val missPersonId = missYouPersonId
                    if (missPersonId == null) {
                        MissYouPeoplePicker(
                            settings,
                            onBack = { missYouOpen = false },
                            onPick = { missYouPersonId = it },
                        )
                    } else {
                        val person = settings.person(missPersonId)
                        val relId = relationshipForPerson(settings, missPersonId)
                            ?: settings.relationship.id
                        FunScreen(
                            settings,
                            funActions,
                            funType = person?.let { funTypeForPerson(it) }
                                ?: funTypeForRelationship(settings, relId),
                            relationshipId = relId,
                            missPersonName = person?.name,
                            onBack = { missYouPersonId = null },
                        )
                    }
                }
                surprisePersonId == null -> {
                    MissYouPeoplePicker(
                        settings,
                        titleRes = R.string.fun_surprise_pick_who,
                        onBack = { section = null },
                        onPick = { surprisePersonId = it },
                    )
                }
                else -> {
                    val relId = surprisePersonId?.let { relationshipForPerson(settings, it) }
                        ?: settings.relationship.id
                    if (surprisePick == null) {
                        SurpriseChoicePicker(
                            settings,
                            relId,
                            onBack = { surprisePersonId = null },
                            onPick = { surprisePick = it },
                            onMissYou = { missYouOpen = true; missYouPersonId = null },
                        )
                    } else {
                        when (val pick = surprisePick) {
                            is SurprisePick.Occasion -> SurpriseComposer(
                                settings,
                                pairedIds,
                                funActions,
                                preselectedRelationshipId = relId,
                                preselectedOccasion = pick.occasion,
                            ) { surprisePick = null }
                            null -> Unit
                        }
                    }
                }
            }
        }
        FunSection.GAMES -> {
            if (activityPersonId == null) {
                MissYouPeoplePicker(
                    settings,
                    titleRes = R.string.fun_activity_pick_person,
                    onBack = { section = null },
                    onPick = { activityPersonId = it },
                )
            } else {
                val relId = activityPersonId?.let { relationshipForPerson(settings, it) }
                    ?: settings.relationship.id
                val pairing = pairings[relId]
                if (pairing == null) {
                    FunNotPaired(FunSection.GAMES.title) { activityPersonId = null }
                } else {
                    val roomCode = roomCodeForPairing(pairing)
                    when (game) {
                        null -> GamesListScreen(
                            onBack = { activityPersonId = null },
                            onPick = { game = it },
                        )
                        NativeGame.WOULD_YOU_RATHER -> GameWithContacts(settings, relId) {
                            WouldYouRatherScreen(roomCode, onBack = { game = null })
                        }
                        NativeGame.QUIZ -> GameWithContacts(settings, relId) {
                            QuizScreen(roomCode, onBack = { game = null })
                        }
                        NativeGame.NEVER_HAVE_I_EVER -> GameWithContacts(settings, relId) {
                            NeverHaveIEverScreen(roomCode, onBack = { game = null })
                        }
                        NativeGame.THIS_OR_THAT -> GameWithContacts(settings, relId) {
                            ThisOrThatScreen(roomCode, onBack = { game = null })
                        }
                        NativeGame.TWO_TRUTHS -> GameWithContacts(settings, relId) {
                            TwoTruthsScreen(roomCode, onBack = { game = null })
                        }
                    }
                }
            }
        }
        FunSection.FOCUS -> {
            if (activityPersonId == null) {
                MissYouPeoplePicker(
                    settings,
                    titleRes = R.string.fun_activity_pick_person,
                    onBack = { section = null },
                    onPick = { activityPersonId = it },
                )
            } else {
                val relId = activityPersonId?.let { relationshipForPerson(settings, it) }
                    ?: settings.relationship.id
                val pairing = pairings[relId]
                if (pairing == null) {
                    FunNotPaired(FunSection.FOCUS.title) { activityPersonId = null }
                } else {
                    GameWithContacts(settings, relId) {
                        FocusScreen(roomCodeForPairing(pairing), onBack = { activityPersonId = null })
                    }
                }
            }
        }
        FunSection.WATCH -> {
            if (activityPersonId == null) {
                MissYouPeoplePicker(
                    settings,
                    titleRes = R.string.fun_activity_pick_person,
                    onBack = { section = null },
                    onPick = { activityPersonId = it },
                )
            } else {
                val relId = activityPersonId?.let { relationshipForPerson(settings, it) }
                    ?: settings.relationship.id
                val pairing = pairings[relId]
                if (pairing == null) {
                    FunNotPaired(FunSection.WATCH.title) { activityPersonId = null }
                } else {
                    GameWithContacts(settings, relId) {
                        WatchScreen(roomCodeForPairing(pairing), onBack = { activityPersonId = null })
                    }
                }
            }
        }
    }
}

/**
 * Floating quick-chat button over a game / Focus / Watch screen (round 5):
 * tapping it pops up the partner's messaging apps — WhatsApp, Messenger,
 * Telegram — instead of opening the full contacts page.
 */
@Composable
private fun GameWithContacts(
    settings: LoveSettings,
    relationshipId: String,
    content: @Composable () -> Unit,
) {
    var showQuickChat by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        content()
        Box(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            ContactsFab(onClick = { showQuickChat = true })
        }
    }
    if (showQuickChat) {
        QuickChatDialog(
            settings = settings,
            relationshipId = relationshipId,
            onDismiss = { showQuickChat = false },
        )
    }
}

/** Zurück-Pfeil mit Titel, wie in der Spiele-Ansicht — auch von der Kontakte-Seite genutzt. */
@Composable
internal fun SurpriseTopBar(title: String, onBack: () -> Unit) {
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

/** Miss-You-Vorlage aus dem Profil eines Menschen (rund 4): Beziehung, nicht Beziehungs-ID. */
internal fun funTypeForPerson(person: app.ourdays.data.Person): FunType = when (person.relation) {
    app.ourdays.data.PersonRelation.PARTNER -> FunType.COUPLE
    app.ourdays.data.PersonRelation.FAMILY -> FunType.FAMILY
    app.ourdays.data.PersonRelation.FRIENDS -> FunType.FRIENDS
    else -> FunType.OTHERS
}

/**
 * Die Beziehung, zu der eine Miss-You-Karte für [personId] gehört: die
 * Beziehung mit dieser Person (und dem Nutzer, wenn er markiert ist),
 * am liebsten die gerade gezeigte.
 */
private fun relationshipForPerson(settings: LoveSettings, personId: String): String? {
    val userId = settings.people.firstOrNull { it.isUser }?.id
    val rels = settings.relationships.filter { personId in it.members }
    return (rels.firstOrNull { it.id == settings.relationship.id }
        ?: rels.firstOrNull { userId != null && userId in it.members }
        ?: rels.firstOrNull())?.id
}

/**
 * Miss You (rund 4): alle Menschen, nicht die Beziehungen. Das eigene
 * Profil steht oben, als Nutzer markiert, und ist nicht antipbar — die
 * anderen öffnen die Miss-You-Karte mit der Vorlage ihrer Beziehung.
 */
@Composable
private fun MissYouPeoplePicker(
    settings: LoveSettings,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    @StringRes titleRes: Int = R.string.fun_miss_you_pick_person,
) {
    val ordered = settings.people.sortedWith(compareByDescending { it.isUser })
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SurpriseTopBar(stringResource(titleRes), onBack)
        Spacer(Modifier.height(16.dp))
        ordered.forEach { person ->
            MissYouPersonCard(person, onPick)
        }
        Spacer(Modifier.height(72.dp))
    }
}

/** Eine Person als Karte: Titelbild oben, rundes Profilfoto, Name, Beziehung, Beschreibung. Auch von der Kontakte-Seite genutzt — dort ohne Titelbild ([showCover] = false), nur das Profilfoto. */
@Composable
internal fun MissYouPersonCard(
    person: app.ourdays.data.Person,
    onPick: (String) -> Unit,
    showCover: Boolean = true,
    /** Round 5: the Settings people list reuses this card and the user's
     * own profile must stay editable there. Everywhere else it is not. */
    userClickable: Boolean = false,
) {
    val cover = person.coverPhoto?.let { java.io.File(it) }?.takeIf { it.exists() }
    val photo = person.profilePhoto?.let { java.io.File(it) }?.takeIf { it.exists() }
    val funType = funTypeForPerson(person)
    val content: @Composable () -> Unit = {
        Column {
            if (showCover && cover != null) {
                coil3.compose.AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(84.dp),
                )
            }
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (photo != null) {
                    coil3.compose.AsyncImage(
                        model = photo,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(CircleShape),
                    )
                } else {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(funType.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            person.name.trim().take(1).uppercase(),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            person.name,
                            color = Color.Black,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        if (person.isUser) {
                            Box(
                                Modifier
                                    .padding(start = 8.dp)
                                    .background(funType.accent, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    stringResource(R.string.person_you),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    val sub = listOfNotNull(
                        person.relationLabel.ifBlank { null },
                        if (person.relation.isNotBlank()) stringResource(
                            when (person.relation) {
                                app.ourdays.data.PersonRelation.PARTNER -> R.string.person_relation_partner
                                app.ourdays.data.PersonRelation.FAMILY -> R.string.person_relation_family
                                app.ourdays.data.PersonRelation.FRIENDS -> R.string.person_relation_friends
                                else -> R.string.person_relation_others
                            },
                        ) else null,
                    ).joinToString(" · ")
                    if (sub.isNotBlank()) {
                        Text(sub, color = Color.Black.copy(alpha = 0.75f), fontSize = 14.sp)
                    }
                    if (person.description.isNotBlank()) {
                        Text(
                            person.description,
                            color = Color.Black.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                if (!person.isUser || userClickable) {
                    Text("›", color = Color.Black, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (person.isUser && !userClickable) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FunBoxColor),
        ) { content() }
    } else {
        Card(
            onClick = { onPick(person.id) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FunBoxColor),
        ) { content() }
    }
}

/**
 * Überraschung, Seite 2: die fünf Anlässe in EINER Box, plus Miss You als
 * eigene Box — alle im selben Fun-Box-Design. Date und Reise leben nur noch
 * auf der Miss-You-Seite (FunScreen).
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

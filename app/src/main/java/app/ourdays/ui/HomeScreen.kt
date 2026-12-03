package app.ourdays.ui

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.aspectRatio
import coil3.compose.AsyncImage
import java.io.File
import app.ourdays.data.YearReview
import app.ourdays.data.YearReviewMath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ourdays.data.LoveMath
import app.ourdays.data.LoveSettings
import app.ourdays.data.Moment
import app.ourdays.data.BirthdayMath
import app.ourdays.data.Milestone
import app.ourdays.data.MilestoneKind
import app.ourdays.data.MomentMath
import app.ourdays.data.formatNumber
import app.ourdays.data.Texts
import app.ourdays.share.ShareCard
import androidx.compose.material.icons.rounded.IosShare
import ourdays.app.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.ourdays.data.FunFacts
import java.time.LocalDate
import java.time.temporal.ChronoUnit


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: LoveSettings,
    today: LocalDate,
    /** Bleibt für bestehende Aufrufer bestehen; das Zahnrad blättert jetzt zur Einstellungsseite */
    onOpenSettings: () -> Unit = {},
    onPageChange: (Int) -> Unit,
    onAddMoment: (String?) -> Unit = {},
    onOpenMoment: (app.ourdays.data.Moment) -> Unit = {},
    /** Reihenfolge der Momente umdrehen (neueste oben) */
    onNewestFirst: (Boolean) -> Unit = {},
    /** Andere Beziehung zeigen (Poly-Modus), [app.ourdays.data.ALL_RELATIONSHIPS] = alle */
    onSelect: (String) -> Unit = {},
    /** Aktionen der Spaß-Seite (ViewModel) */
    funActions: FunActions = FunActions(),
    /** Gekoppelte Beziehungen (für die Überraschungen) */
    pairedIds: Set<String> = emptySet(),
    /** Kopplungen je Beziehung (für den Raum-Code der Spiele) */
    pairings: Map<String, app.ourdays.data.Pairing> = emptyMap(),
    /** Von einer App-Abkürzung ("live") oder nach Lizenzen/Anleitung aus den Einstellungen ("settings") */
    jumpTo: String? = null,
    onJumped: () -> Unit = {},
    /** Special-Moment-Widget: Ein Moment wird für das Widget gewählt, nicht geöffnet */
    pickSpecialMoment: Boolean = false,
    onPickSpecialMoment: (Moment) -> Unit = {},
    onPickSpecialMomentDone: () -> Unit = {},
    /** Inhalt der Einstellungsseite (letzte Seite im Blättern); onBack blättert zurück */
    settingsContent: @Composable (onBack: () -> Unit) -> Unit = {},
) {
    // Momente und Spaß lassen sich in den Einstellungen ausblenden,
    // die Einstellungen sind die letzte Seite, damit man von den Momenten zu ihnen wischen kann
    val pages = listOfNotNull(
        HomePage.Overview,
        HomePage.Live.takeIf { settings.showLive },
        HomePage.Fun.takeIf { settings.showFun },
        HomePage.Moments.takeIf { settings.showMoments },
        HomePage.Settings,
    )
    val pageCount = pages.size
    val settingsIndex = pages.indexOf(HomePage.Settings)
    // Die Einstellungen sind keine Startseite: Wer die App dort verlässt,
    // landet beim nächsten Start wieder auf der vorherigen Inhaltsseite
    val initialPage = settings.homePage.coerceIn(0, pageCount - 1)
        .let { if (it == settingsIndex) 0 else it }
    val pager = rememberPagerState(initialPage = initialPage) { pageCount }
    // True while any Fun section is open (game, chat, surprise step):
    // FunTab reports it upward, and the pager + bottom bar obey it.
    var funInSection by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Letzte Inhaltsseite (ohne Einstellungen), damit Zurück aus den Einstellungen dorthin führt
    var lastContentPage by remember { mutableIntStateOf(initialPage) }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect { page ->
            if (pages.getOrNull(page) == HomePage.Settings) return@collect
            lastContentPage = page
            onPageChange(page)
        }
    }
    // Wird eine Seite ausgeblendet, während man auf ihr oder auf den Einstellungen
    // steht, zeigt der Blättern-Zustand sonst auf eine Seite, die es nicht mehr gibt:
    // pages[page] stürzte dann mit IndexOutOfBounds ab. Und kommt eine Seite dazu,
    // steht an der alten Stelle der Einstellungen plötzlich eine Inhaltsseite.
    // Umgeschaltet wird nur auf der Einstellungsseite — darum bleibt man nach
    // jedem Umschalten dort (außer beim ersten Aufbau, da rührt man nichts an).
    var pageCountSeen by remember { mutableStateOf(false) }
    LaunchedEffect(pageCount) {
        if (!pageCountSeen) {
            pageCountSeen = true
            return@LaunchedEffect
        }
        pager.scrollToPage(pageCount - 1)
        if (lastContentPage >= pageCount - 1) lastContentPage = (pageCount - 2).coerceAtLeast(0)
    }
    BackHandler(enabled = pager.currentPage == settingsIndex) {
        scope.launch { pager.animateScrollToPage(lastContentPage) }
    }
    LaunchedEffect(jumpTo) {
        if (jumpTo == null) return@LaunchedEffect
        val index = when (jumpTo) {
            "live" -> pages.indexOf(HomePage.Live)
            "pick_special_moment" -> pages.indexOf(HomePage.Moments)
            "settings" -> settingsIndex
            else -> -1
        }
        if (index >= 0) pager.scrollToPage(index)
        onJumped()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HorizontalPager(
            pager,
            Modifier.fillMaxSize(),
            userScrollEnabled = !(pages.getOrNull(pager.currentPage) == HomePage.Fun && funInSection),
            // Round 7: the tab swipe lagged because each page was first
            // composed only when the swipe reached it. Keeping one page
            // ready on each side makes the swipe smooth.
            beyondViewportPageCount = 1,
        ) { page ->
            // getOrNull statt direktem Zugriff: Bis der LaunchedEffect oben den
            // Blättern-Zustand zurücksetzt, kann die Seite schon weg sein.
            when (pages.getOrNull(page) ?: HomePage.Overview) {
                HomePage.Overview -> if (settings.showAll) {
                    PolyOverview(settings, today, onSelect)
                } else {
                    Overview(settings, today, onSelect)
                }
                HomePage.Live -> LiveScreen(settings, active = pager.currentPage == page)
                HomePage.Fun -> FunTab(
                    settings,
                    funActions,
                    pairedIds,
                    pairings,
                    onInSectionChange = { funInSection = it },
                )
                HomePage.Moments -> MomentsScreen(
                    settings,
                    today,
                    onAdd = onAddMoment,
                    onOpen = onOpenMoment,
                    onNewestFirst = onNewestFirst,
                    pickMode = pickSpecialMoment,
                    onPick = onPickSpecialMoment,
                    onPickCancel = onPickSpecialMomentDone,
                )
                HomePage.Settings -> Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 72.dp),
                ) {
                    settingsContent {
                        scope.launch { pager.animateScrollToPage(lastContentPage) }
                    }
                }
            }
        }
        // Kleine Feier an Jahrestagen und runden Tagen
        if (settings.celebrate && remember(settings, today) { celebrateOn(settings, today) }) Confetti()
        // Schwebende Leiste unten, damit oben nichts das Foto verdeckt.
        // Alle Elemente sind gleich hoch und haben rundherum denselben Abstand,
        // so laufen die Rundungen von Leiste und Knöpfen parallel.
        // In den Einstellungen ist die Leiste überflüssig und bleibt versteckt.
        if (pages.getOrNull(pager.currentPage) != HomePage.Settings &&
            !(pages.getOrNull(pager.currentPage) == HomePage.Fun && funInSection)
        ) {
            // Die Leiste liegt immer über der Navigationsleiste: MainActivity zeigt
            // die Leisten nur transient (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE), und
            // transient gezeigte Leisten ändern WindowInsets.navigationBars nicht —
            // darum die Höhe auch bei versteckter Leiste reservieren.
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(bottom = 16.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFF2A1D1F))
                    .padding(BarPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (pages.size > 1) {
                    // Die Einstellungen haben ihr eigenes Zahnrad, keinen Reiter in der Leiste
                    ModeSwitch(pager.currentPage, pages.filter { it != HomePage.Settings }) { scope.launch { pager.animateScrollToPage(it) } }
                }
                Box(
                    Modifier
                        .size(BarItemHeight)
                        .clip(CircleShape)
                        .clickable(onClick = { scope.launch { pager.animateScrollToPage(settingsIndex) } }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        // Auf der Momente-Seite: eigener schwebender Hinzufügen-Knopf rechts unten,
        // losgelöst von der Leiste – damit man nicht erst ganz nach oben scrollen muss
        if (pages.getOrNull(pager.currentPage) == HomePage.Moments) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    // Wie die Leiste oben: transient gezeigte Navigationsleiste
                    // ändert die Insets nicht, also Höhe immer reservieren.
                    .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(bottom = 16.dp, end = 16.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = { onAddMoment(null) })
                    .size(56.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.moment_new),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

/** Gefeiert wird am Jahrestag, an runden Tagen wie dem 100. und an Jahrestagen eurer Momente */
private fun celebrateOn(settings: LoveSettings, today: LocalDate): Boolean {
    val own = LoveMath.milestonesOn(settings.startDate, today).any { it.kind == MilestoneKind.YEARS || it.kind == MilestoneKind.DAYS }
    val moments = settings.showMoments && MomentMath.milestonesOn(settings.visibleMoments, today).isNotEmpty()
    return own || moments
}

private enum class HomePage(@androidx.annotation.StringRes val label: Int) {
    Overview(R.string.tab_overview),
    Live(R.string.tab_live),
    Fun(R.string.tab_fun),
    Moments(R.string.tab_moments),
    Settings(R.string.settings),
}

private val BarItemHeight = 48.dp
private val BarPadding = 4.dp

@Composable
private fun ModeSwitch(selected: Int, pages: List<HomePage>, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        pages.map { stringResource(it.label) }.forEachIndexed { i, label ->
            val active = i == selected
            // Als Reiter vorgelesen, mit "ausgewählt"; bei großer Schrift wächst der Knopf mit
            Box(
                Modifier
                    .heightIn(min = BarItemHeight)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Wine else Color.White,
                )
            }
        }
    }
}

@Composable
private fun Overview(settings: LoveSettings, today: LocalDate, onSelect: (String) -> Unit) {
    val start = settings.startDate
    val together = LoveMath.together(start, today)
    val future = start.isAfter(today)
    // Jahrestage der Momente erscheinen mit, solange die Momente nicht ausgeblendet sind
    val moments = if (settings.showMoments) settings.visibleMoments else emptyList()
    val members = settings.members()
    val todays = LoveMath.milestonesOn(start, today) + MomentMath.milestonesOn(moments, today) +
        BirthdayMath.milestonesOn(members, today) +
        MomentMath.plannedOn(moments, today).map { Milestone(MilestoneKind.PLANNED, 0, today, it.title) }
    val upcoming = (
        LoveMath.upcoming(start, today, 4) + MomentMath.upcoming(moments, today, 4) + BirthdayMath.upcoming(members, today, 4) +
            MomentMath.planned(moments, today, 4)
        )
        .sortedBy { it.date }
        .take(4)
        .map { it to (null as String?) }
    val context = LocalContext.current
    val share = { ShareCard.share(context, settings, today, ShareCard.defaultText(context, settings, today)) }
    // Rückblick am Jahrestag und in der Woche danach
    val review = if (settings.showMoments) YearReviewMath.reviewFor(start, today, settings.visibleMoments) else null

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Hero(settings, onSelect)

        Column(
            Modifier
                .offset(y = (-28).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Verbindung wechseln: direkt unter dem Titelbild, damit man ihn nicht übersieht
            if (settings.relationships.size > 1) RelationshipSwitch(settings, onSelect)
            if (together.totalDays == 0L) {
                CounterCard(
                    stringResource(R.string.together_for),
                    stringResource(R.string.today_word),
                    "",
                    stringResource(R.string.beginning),
                    onShare = share,
                )
            } else {
                CounterCard(
                    label = stringResource(if (future) R.string.starts_in else R.string.together_for),
                    big = formatNumber(together.totalDays),
                    unit = pluralStringResource(R.plurals.unit_days_dative, together.totalDays.toInt()),
                    sub = Texts.period(context, together.period, dative = true),
                    onShare = share,
                )
            }

            if (todays.isNotEmpty()) TodayBanner(todays.map { Texts.milestoneMessage(context, it) })

            if (settings.relationship.distance) DistanceCard(settings.relationship, today)

            review?.let { YearReviewCard(it) { ShareCard.shareYear(context, settings, it) } }

            if (!future) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Modifier.weight(1f), formatNumber(together.totalMonths), stringResource(R.string.stat_months))
                    StatTile(Modifier.weight(1f), formatNumber(together.totalWeeks), stringResource(R.string.stat_weeks))
                    StatTile(Modifier.weight(1f), formatNumber(together.totalDays * 24), stringResource(R.string.stat_hours))
                }
                if (settings.showFacts) FunFactsCard(remember(start, today) { FunFacts.all(start, today) })
            }

            if (upcoming.isNotEmpty()) UpcomingCard(upcoming, today)

            Text(
                stringResource(R.string.together_since_long, Texts.longDate(start)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(72.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
internal fun Hero(settings: LoveSettings, onSelect: (String) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(heroHeight()),
    ) {
        HeroPhoto(
            settings,
            Modifier.fillMaxSize(),
            photoPath = settings.photoFor(if (settings.showAll) null else settings.relationship.id),
            slides = settings.slidesFor(if (settings.showAll) null else settings.relationship.id),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(PhotoScrim),
        )
        NamesOverlay(settings, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun NamesOverlay(settings: LoveSettings, modifier: Modifier = Modifier) {
    val names = if (settings.showAll) settings.people.map { it.name } else settings.memberNames()
    // Eine Größe für alle: die Reihe schrumpft als Ganzes, statt dass Namen
    // unterschiedlich groß werden oder untereinander rutschen
    NamesRow(
        names,
        MaterialTheme.typography.displayMedium,
        heart = 30.dp,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 48.dp),
    )
}

/** Anreden, die vor dem eigentlichen Vornamen stehen („MD. Tariqul Islam“ → „Tariqul“) */
private val Honorifics = setOf(
    "md", "md.", "dr", "dr.", "mr", "mr.", "mrs", "mrs.", "ms", "ms.", "miss",
    "engr", "engr.", "adv", "adv.", "prof", "prof.", "haji", "hajj", "al-hajj",
    "alhajj", "maulana", "moulana", "mufti", "sheikh", "shaikh", "hafez", "qari",
)

/**
 * Rufname: erster Name ohne Anrede. „MD. Tariqul Islam“ wird „Tariqul“,
 * „Ainon“ bleibt „Ainon“, leer bleibt leer.
 */
fun firstName(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val first = parts.firstOrNull { it.lowercase() !in Honorifics } ?: parts.firstOrNull().orEmpty()
    return first.trimEnd('.', ',')
}

/**
 * Namen mit schlagendem Herz dazwischen, immer in EINER mittigen Reihe:
 * nur Vornamen, alle in derselben Größe. Passt die Reihe nicht, schrumpft
 * sie als Ganzes; zur Not kürzt ein Name mit „…“ statt überzulaufen.
 */
@Composable
fun NamesRow(names: List<String>, style: TextStyle, heart: Dp, modifier: Modifier = Modifier) {
    if (names.isEmpty()) return
    val firstNames = remember(names) { names.map(::firstName) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val availablePx = with(density) { maxWidth.toPx() }
        val heartPx = with(density) { (heart * 1.8f).toPx() }
        val oneLinePx = remember(firstNames, style, heart) {
            firstNames.sumOf { measurer.measure(AnnotatedString(it), style).size.width.toDouble() } +
                (firstNames.size - 1).coerceAtLeast(0) * heartPx
        }
        // 0,97 lässt Luft für kleine Unterschiede zwischen Messen und Zeichnen;
        // die Untergrenze 0,7: darunter wird nicht mehr geschrumpft, sondern
        // ein Name mit „…" gekürzt (maxLines = 1, Ellipsis unten)
        val scale = (availablePx * 0.97f / oneLinePx.toFloat()).coerceIn(0.7f, 1f)
        val rowStyle = style.copy(fontSize = style.fontSize * scale)
        val rowHeart = heart * scale
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            firstNames.forEachIndexed { i, name ->
                if (i > 0) BeatingHeart(Modifier.padding(horizontal = rowHeart * 0.4f), size = rowHeart)
                Text(
                    name,
                    style = rowStyle,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

@Composable
fun BeatingHeart(modifier: Modifier = Modifier, size: Dp = 30.dp) {
    val context = LocalContext.current
    // „Animationen entfernen" (Systemeinstellung): das Herz schlägt dann nicht,
    // sondern steht still — gleiche Stelle, gleiche Größe
    val animationsOff = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    if (animationsOff) {
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color(0xFFFF5C77),
            modifier = modifier.size(size),
        )
        return
    }
    val beat by rememberInfiniteTransition(label = "heart").animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "beat",
    )
    Icon(
        Icons.Rounded.Favorite,
        contentDescription = null,
        tint = Color(0xFFFF5C77),
        modifier = modifier
            .size(size)
            .scale(beat),
    )
}

@Composable
private fun CounterCard(label: String, big: String, unit: String, sub: String, onShare: () -> Unit) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label.uppercase(), style = LabelCaps, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        big,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        unit,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 12.dp),
                    )
                }
                Text(sub, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Icon(
                    Icons.Rounded.IosShare,
                    contentDescription = stringResource(R.string.share),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, value: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun TodayBanner(lines: List<String>) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Celebration, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.special_today), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** Rückblick auf das vergangene Jahr mit ein paar Fotos und dem Knopf zum Teilen */
@Composable
private fun YearReviewCard(review: YearReview, onShare: () -> Unit) {
    val photos = review.moments.flatMap { it.photoPaths }.take(3)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(R.string.year_review_title, review.year.toString()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                pluralStringResource(R.plurals.year_review_moments, review.moments.size, formatNumber(review.moments.size.toLong())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (photos.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    photos.forEach { path ->
                        AsyncImage(
                            model = File(path),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                }
            }
            review.moments.takeLast(3).forEach {
                Text(
                    it.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            FilledTonalButton(onClick = onShare, modifier = Modifier.padding(top = 12.dp)) {
                Icon(Icons.Rounded.Share, null)
                Text(stringResource(R.string.year_review_share), Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Die nächsten besonderen Tage, jeweils mit den Namen der Beziehung, wenn es mehrere gibt */
@Composable
internal fun UpcomingCard(upcoming: List<Pair<Milestone, String?>>, today: LocalDate) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 16.dp)) {
            Text(
                stringResource(R.string.upcoming).uppercase(),
                style = LabelCaps,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            upcoming.forEach { (m, who) ->
                val inDays = ChronoUnit.DAYS.between(today, m.date)
                // Bildschirmleser lesen Anlass, Datum und Abstand als eine Zeile vor
                Row(
                    Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            m.kind.icon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(Texts.milestoneTitle(context, m), style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(who, Texts.dateWithWeekday(m.date)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        when (inDays) {
                            1L -> stringResource(R.string.tomorrow)
                            2L -> stringResource(R.string.day_after_tomorrow)
                            else -> pluralStringResource(R.plurals.in_days, inDays.toInt(), formatNumber(inDays))
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun MilestoneKind.icon(): ImageVector = when (this) {
    MilestoneKind.YEARS -> Icons.Rounded.Cake
    MilestoneKind.MONTHS -> Icons.Rounded.Favorite
    MilestoneKind.DAYS -> Icons.Rounded.Star
    MilestoneKind.WEEKS -> Icons.Rounded.CalendarMonth
    MilestoneKind.MOMENT -> Icons.Rounded.Event
    MilestoneKind.BIRTHDAY -> Icons.Rounded.CardGiftcard
    MilestoneKind.PLANNED -> Icons.Rounded.Event
}

package app.ourdays.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ourdays.app.R

val Wine = Color(0xFF8B1E31)

private val Light = lightColorScheme(
    primary = Wine,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DC),
    onPrimaryContainer = Color(0xFF3F0010),
    secondary = Color(0xFF765659),
    secondaryContainer = Color(0xFFFFD9DC),
    onSecondaryContainer = Color(0xFF2C1517),
    tertiary = Color(0xFF7A5733),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF22191A),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF22191A),
    surfaceVariant = Color(0xFFF4DDDE),
    onSurfaceVariant = Color(0xFF524344),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF0F0),
    surfaceContainer = Color(0xFFFCEAEA),
    surfaceContainerHigh = Color(0xFFF6E4E4),
    surfaceContainerHighest = Color(0xFFF0DEDF),
    outlineVariant = Color(0xFFD7C1C2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB2B9),
    onPrimary = Color(0xFF670020),
    primaryContainer = Color(0xFF8B1E31),
    onPrimaryContainer = Color(0xFFFFD9DC),
    secondary = Color(0xFFE5BDC0),
    secondaryContainer = Color(0xFF5D3F42),
    onSecondaryContainer = Color(0xFFFFD9DC),
    tertiary = Color(0xFFEBBE90),
    background = Color(0xFF1A1112),
    onBackground = Color(0xFFF0DEDF),
    surface = Color(0xFF1A1112),
    onSurface = Color(0xFFF0DEDF),
    surfaceVariant = Color(0xFF524344),
    onSurfaceVariant = Color(0xFFD7C1C2),
    surfaceContainerLowest = Color(0xFF140C0D),
    surfaceContainerLow = Color(0xFF22191A),
    surfaceContainer = Color(0xFF271D1E),
    surfaceContainerHigh = Color(0xFF322828),
    surfaceContainerHighest = Color(0xFF3D3233),
    outlineVariant = Color(0xFF524344),
)

val LabelCaps = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)

/** Farbschemen: „light“ (helles Weiß) ist der Standard, „system“ folgt dem Handy.
 * System, Light und Dark sind frei; Rose, Ocean und Forest sind Premium. Ein
 * bereits gewähltes Premium-Schema bleibt immer wirksam — die Sperre gilt nur
 * fürs neu Auswählen. */
object AppThemes {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
    const val ROSE = "rose"
    const val OCEAN = "ocean"
    const val FOREST = "forest"

    data class AppTheme(val id: String, @androidx.annotation.StringRes val label: Int, val premium: Boolean = false)

    val all = listOf(
        AppTheme(SYSTEM, R.string.theme_system),
        AppTheme(LIGHT, R.string.theme_light),
        AppTheme(DARK, R.string.theme_dark),
        AppTheme(ROSE, R.string.theme_rose, premium = true),
        AppTheme(OCEAN, R.string.theme_ocean, premium = true),
        AppTheme(FOREST, R.string.theme_forest, premium = true),
    )

    /** Was der Theme-Dialog zeigt: ohne Premium gar keine Premium-Einträge. */
    fun forPicker(premiumAvailable: Boolean, isPremium: Boolean): List<AppTheme> =
        if (!premiumAvailable) all.filter { !it.premium } else all

    fun find(id: String): AppTheme = all.firstOrNull { it.id == id } ?: all[1]

    /** Helles Schema mit einer anderen Hauptfarbe, sonst wie das helle Standardschema */
    private fun tinted(primary: Color, primaryContainer: Color, onPrimaryContainer: Color, secondary: Color): androidx.compose.material3.ColorScheme =
        Light.copy(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            secondaryContainer = primaryContainer,
            onSecondaryContainer = onPrimaryContainer,
            tertiary = secondary,
        )

    private val Rose = tinted(
        primary = Color(0xFFC2185B),
        primaryContainer = Color(0xFFFFD9E3),
        onPrimaryContainer = Color(0xFF3F0016),
        secondary = Color(0xFF7A4A5E),
    )
    private val Ocean = tinted(
        primary = Color(0xFF1565C0),
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF001D35),
        secondary = Color(0xFF4A5E7A),
    )
    private val Forest = tinted(
        primary = Color(0xFF2E7D32),
        primaryContainer = Color(0xFFD3EFD4),
        onPrimaryContainer = Color(0xFF00210A),
        secondary = Color(0xFF4A6350),
    )

    @Composable
    fun scheme(id: String): androidx.compose.material3.ColorScheme = when (id) {
        SYSTEM -> if (isSystemInDarkTheme()) Dark else Light
        DARK -> Dark
        ROSE -> Rose
        OCEAN -> Ocean
        FOREST -> Forest
        else -> Light
    }
}

@Composable
fun LoveTheme(theme: String = AppThemes.LIGHT, font: String = "", presetIndex: Int = 0, content: @Composable () -> Unit) {
    // Dunkle Schemen bleiben dunkel: ein helles Motiv darf den Dunkelmodus nicht aufhellen.
    val dark = theme == AppThemes.DARK || (theme == AppThemes.SYSTEM && isSystemInDarkTheme())
    val base = AppThemes.scheme(theme)
    // Index 0 ist das Standardmotiv (Weinrot): Es lässt das helle Standardschema
    // unverändert, damit Nutzer ohne eigene Wahl weiterhin das gewohnte Rosa sehen.
    val colors = if (!dark && presetIndex != 0) {
        Presets.getOrNull(presetIndex)?.let { base.withPresetBackground(it) } ?: base
    } else {
        base
    }
    val typography = remember(font) { AppFonts.typography(AppFonts.find(font)) }
    MaterialTheme(colorScheme = colors, typography = typography) {
        // Standard-Textfarbe passend zum Hintergrund, sonst ist Text ohne eigene Farbe im Dunkelmodus schwarz
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
}

/**
 * App-Hintergrund aus dem gewählten Standardmotiv: Die hellste Farbe des
 * Verlaufs wird nur gut zur Hälfte mit Weiß aufgehellt (früher 90 %, fast
 * unsichtbar), damit der Hintergrund auf einen Blick als grün, beige oder
 * rosig erkennbar ist. Die surface-Familie wird nach oben hin stufenweise
 * tiefer getönt, und die tiefste Farbe des Verlaufs wird zur Akzentfarbe
 * (primary/secondary), damit das ganze Motiv sichtbar wechselt. Alle
 * Hintergrundtöne bleiben hell genug, dass der dunkle Text darauf lesbar
 * bleibt (onBackground #22191A auf z. B. #F0F6F1 hat Kontrast ~14:1);
 * die dunklen Schemen bleiben unverändert, weil LoveTheme diese Funktion
 * nur im hellen Modus aufruft.
 */
private fun androidx.compose.material3.ColorScheme.withPresetBackground(preset: Preset): androidx.compose.material3.ColorScheme {
    val deep = preset.colors.firstOrNull() ?: return this
    val mid = preset.colors.getOrNull(2) ?: deep
    val containerTint = preset.colors.getOrNull(4) ?: deep
    val tint = preset.colors.lastOrNull() ?: return this
    return copy(
        primary = deep,
        onPrimary = Color.White,
        primaryContainer = lerp(containerTint, Color.White, 0.45f),
        onPrimaryContainer = deep,
        secondary = mid,
        secondaryContainer = lerp(containerTint, Color.White, 0.45f),
        onSecondaryContainer = deep,
        tertiary = mid,
        background = lerp(tint, Color.White, 0.55f),
        surface = lerp(tint, Color.White, 0.55f),
        surfaceVariant = lerp(tint, Color.White, 0.42f),
        surfaceContainerLowest = lerp(tint, Color.White, 0.75f),
        surfaceContainerLow = lerp(tint, Color.White, 0.65f),
        surfaceContainer = lerp(tint, Color.White, 0.55f),
        surfaceContainerHigh = lerp(tint, Color.White, 0.48f),
        surfaceContainerHighest = lerp(tint, Color.White, 0.40f),
        outlineVariant = lerp(mid, Color.White, 0.55f),
    )
}

/** Standardmotive, falls kein eigenes Foto gewählt ist. Alle Verläufe sind Premium.
 * Jede Palette hat 6 Farbtöne, von tief nach hell: Index 0 ist die tiefe
 * Akzentfarbe, Index 2 ein mittlerer Ton, Index 5 der helle Ton, der im
 * hellen Modus den App-Hintergrund färbt. Index 0 der Liste ist das
 * Standardmotiv (Weinrot): Wer nie wählt, sieht weiterhin das gewohnte Rosa,
 * weil LoveTheme Index 0 keine Tönung anwendet. Die fünf Paletten sind die
 * Farbtöne seiner Vorlage „Trending Colour Palette" (2026-11-30). */
data class Preset(
    @androidx.annotation.StringRes val name: Int,
    val colors: List<Color>,
    val premium: Boolean = true,
) {
    val brush: Brush get() = Brush.linearGradient(colors)
}

val Presets = listOf(
    Preset(ourdays.app.R.string.preset_default, listOf(Color(0xFF4A0B18), Color(0xFF8B1E31), Color(0xFFB03A4E), Color(0xFFD4697A), Color(0xFFEFA9B4), Color(0xFFFADADD))),
    Preset(ourdays.app.R.string.preset_dark_green, listOf(Color(0xFF0A3323), Color(0xFF1B4D37), Color(0xFF2E6B4F), Color(0xFF4E8F6F), Color(0xFF8FB89A), Color(0xFFD6E7D6))),
    Preset(ourdays.app.R.string.preset_moss_green, listOf(Color(0xFF6B8A45), Color(0xFF839958), Color(0xFF8FAE6B), Color(0xFFA9C78A), Color(0xFFC8D9A6), Color(0xFFE5EED5))),
    Preset(ourdays.app.R.string.preset_beige, listOf(Color(0xFF7B6F56), Color(0xFF9E8F6E), Color(0xFFC2B08A), Color(0xFFD9C9A8), Color(0xFFEADFC6), Color(0xFFF7F4D5))),
    Preset(ourdays.app.R.string.preset_rosy_brown, listOf(Color(0xFF4E3A36), Color(0xFF6E4A46), Color(0xFF8F5B56), Color(0xFFA96A66), Color(0xFFC67F7A), Color(0xFFD3968C))),
    Preset(ourdays.app.R.string.preset_midnight_green, listOf(Color(0xFF105666), Color(0xFF1F7A8C), Color(0xFF3FA7B7), Color(0xFF6EC2CD), Color(0xFFA8DEE3), Color(0xFFD6F3F6))),
)

/**
 * Ein Motiv = Farbe und Hintergrund zusammen. Eine Vorschaukarte je Motiv —
 * Name, Haupt-Farbwert und der Verlauf aus den sechs Farbtönen, wie bei den
 * Hintergrund-Karten. Ein Tipp wechselt sofort in der ganzen App. Premium-Motive sind ohne Premium
 * gesperrt (Tippen führt zum Einlösen); in Builds ohne Premium (GitHub/
 * F-Droid) erscheinen sie gar nicht erst. Die alten Farbschemen Rose, Ocean
 * und Forest sowie „System" stehen hier nicht mehr zur Wahl; ein bereits
 * gespeicherter Wert bleibt wirksam, bis ein neues Motiv gewählt wird.
 */
data class ThemeChoice(
    val themeId: String,
    val presetIndex: Int,
    @androidx.annotation.StringRes val label: Int,
    val baseHex: String,
    val dots: List<Color>,
    val premium: Boolean = false,
)

/** Die Motive in der Reihenfolge der Vorlage: Standard zuerst, dann die fünf Paletten, dann Dunkel. */
val ThemeChoices = listOf(
    ThemeChoice(AppThemes.LIGHT, 0, R.string.preset_default, "#8B1E31", Presets[0].colors),
    ThemeChoice(AppThemes.LIGHT, 1, R.string.preset_dark_green, "#0A3323", Presets[1].colors, premium = true),
    ThemeChoice(AppThemes.LIGHT, 2, R.string.preset_moss_green, "#839958", Presets[2].colors, premium = true),
    ThemeChoice(AppThemes.LIGHT, 3, R.string.preset_beige, "#F7F4D5", Presets[3].colors, premium = true),
    ThemeChoice(AppThemes.LIGHT, 4, R.string.preset_rosy_brown, "#D3968C", Presets[4].colors, premium = true),
    ThemeChoice(AppThemes.LIGHT, 5, R.string.preset_midnight_green, "#105666", Presets[5].colors, premium = true),
    ThemeChoice(
        AppThemes.DARK, 0, R.string.theme_dark, "#1A1112",
        listOf(
            Color(0xFF140C0D), Color(0xFF1A1112), Color(0xFF22191A),
            Color(0xFF524344), Color(0xFF8B1E31), Color(0xFFFFB2B9),
        ),
    ),
)

/** Die gewählte Zeile aus (theme, presetIndex); kein Treffer = alter Wert (z. B. Rose), keine Zeile markiert. */
fun themeChoiceFor(themeId: String, presetIndex: Int): ThemeChoice? =
    ThemeChoices.firstOrNull { it.themeId == themeId && it.presetIndex == presetIndex }

@Composable
fun ThemeDialog(
    selected: String,
    presetIndex: Int,
    isPremium: Boolean,
    premiumAvailable: Boolean,
    onSelect: (String, Int) -> Unit,
    onLocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    val current = themeChoiceFor(selected, presetIndex)
    val choices = if (!premiumAvailable) ThemeChoices.filter { !it.premium } else ThemeChoices
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_title)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(choices) { choice ->
                    val locked = choice.premium && !isPremium
                    val selectedCard = choice == current
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = if (selectedCard) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(selected = selectedCard, role = Role.RadioButton) {
                                if (locked) onLocked() else onSelect(choice.themeId, choice.presetIndex)
                            },
                    ) {
                        Box {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(choice.dots)),
                            )
                            // Two hearts in the middle, like the Backgrounds cards.
                            Box(Modifier.align(Alignment.Center)) {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.30f),
                                    modifier = Modifier.size(44.dp),
                                )
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .offset(x = (-14).dp, y = 6.dp),
                                )
                            }
                            Column(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                                        ),
                                    )
                                    .padding(10.dp),
                            ) {
                                Text(
                                    stringResource(choice.label),
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    choice.baseHex,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            if (locked) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    LockedBadge()
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } },
    )
}

/** Kleines „Premium“-Schild für gesperrte Einträge in den Auswahl-Dialogen */
@Composable
internal fun LockedBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            stringResource(R.string.premium_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

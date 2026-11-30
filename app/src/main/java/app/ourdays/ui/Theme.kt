package app.ourdays.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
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
 * weil LoveTheme Index 0 keine Tönung anwendet. */
data class Preset(
    @androidx.annotation.StringRes val name: Int,
    val colors: List<Color>,
    val premium: Boolean = true,
) {
    val brush: Brush get() = Brush.linearGradient(colors)
}

val Presets = listOf(
    Preset(ourdays.app.R.string.preset_default, listOf(Color(0xFF4A0B18), Color(0xFF8B1E31), Color(0xFFB03A4E), Color(0xFFD4697A), Color(0xFFEFA9B4), Color(0xFFFADADD))),
    Preset(ourdays.app.R.string.preset_dark_green, listOf(Color(0xFF052015), Color(0xFF0A3323), Color(0xFF1B5A3C), Color(0xFF4E8F6E), Color(0xFF9CC3AC), Color(0xFFDDEBDF))),
    Preset(ourdays.app.R.string.preset_moss_green, listOf(Color(0xFF41532A), Color(0xFF5C7038), Color(0xFF839958), Color(0xFFA9BC85), Color(0xFFC9D6AE), Color(0xFFE9EEDC))),
    Preset(ourdays.app.R.string.preset_beige, listOf(Color(0xFF6B5E2E), Color(0xFF93864F), Color(0xFFB5A86A), Color(0xFFD3C893), Color(0xFFE9E4BC), Color(0xFFF7F4D5))),
    Preset(ourdays.app.R.string.preset_rosy_brown, listOf(Color(0xFF6E3A32), Color(0xFF96564B), Color(0xFFB97A6E), Color(0xFFD3968C), Color(0xFFE4B8AF), Color(0xFFF6E3DE))),
    Preset(ourdays.app.R.string.preset_midnight_green, listOf(Color(0xFF072E38), Color(0xFF105666), Color(0xFF1B7285), Color(0xFF4A9AA8), Color(0xFF93C6CE), Color(0xFFDDEEEE))),
)

/**
 * Ein Motiv = Farbe und Hintergrund zusammen. Eine Zeile je Motiv — Name,
 * Haupt-Farbwert und die sechs Farbtöne, wie auf der Vorlage. Ein Tipp
 * wechselt sofort in der ganzen App. Premium-Motive sind ohne Premium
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
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    val locked = choice.premium && !isPremium
                    val selectedRow = choice == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = selectedRow, role = Role.RadioButton) {
                                if (locked) onLocked() else onSelect(choice.themeId, choice.presetIndex)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selectedRow, onClick = null)
                        Column(
                            Modifier
                                .padding(start = 12.dp)
                                .weight(1f),
                        ) {
                            Text(
                                stringResource(choice.label),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                choice.baseHex,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            choice.dots.forEach { dot ->
                                Box(
                                    Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(dot)
                                        .border(
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                        if (locked) {
                            Box(Modifier.padding(start = 8.dp)) { LockedBadge() }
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

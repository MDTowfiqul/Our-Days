package app.ourdays.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * Verlaufs wird stark mit Weiß aufgehellt und färbt Hintergrund und Karten
 * (die surface-Familie) ein — sonst bliebe der Bildschirm rosa, weil alle
 * Karten ihre Farbe aus dem Schema nehmen. Hauptfarbe, Textfarben und die
 * dunklen Schemen bleiben unverändert; die aufgehellten Töne sind hell genug,
 * dass der dunkle Text darauf lesbar bleibt.
 */
private fun androidx.compose.material3.ColorScheme.withPresetBackground(preset: Preset): androidx.compose.material3.ColorScheme {
    val tint = preset.colors.lastOrNull() ?: return this
    return copy(
        background = lerp(tint, Color.White, 0.90f),
        surface = lerp(tint, Color.White, 0.90f),
        surfaceVariant = lerp(tint, Color.White, 0.82f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lerp(tint, Color.White, 0.94f),
        surfaceContainer = lerp(tint, Color.White, 0.88f),
        surfaceContainerHigh = lerp(tint, Color.White, 0.84f),
        surfaceContainerHighest = lerp(tint, Color.White, 0.80f),
        outlineVariant = lerp(tint, Color.White, 0.68f),
    )
}

/** Standardmotive, falls kein eigenes Foto gewählt ist. Alle Verläufe sind Premium. */
data class Preset(
    @androidx.annotation.StringRes val name: Int,
    val colors: List<Color>,
    val premium: Boolean = true,
) {
    val brush: Brush get() = Brush.linearGradient(colors)
}

val Presets = listOf(
    Preset(ourdays.app.R.string.preset_wine, listOf(Color(0xFF4A0B18), Color(0xFF8B1E31), Color(0xFFE0566B))),
    Preset(ourdays.app.R.string.preset_sunset, listOf(Color(0xFF3B1C4A), Color(0xFFC2466B), Color(0xFFF7A26B))),
    Preset(ourdays.app.R.string.preset_lavender, listOf(Color(0xFF2E2A5A), Color(0xFF7B63B8), Color(0xFFE6B7E0))),
    Preset(ourdays.app.R.string.preset_night, listOf(Color(0xFF05070F), Color(0xFF1B2450), Color(0xFF6A4C93))),
    Preset(ourdays.app.R.string.preset_rose, listOf(Color(0xFF8C4A5A), Color(0xFFE8A0A8), Color(0xFFFBE3DA))),
    Preset(ourdays.app.R.string.preset_ocean, listOf(Color(0xFF062B3A), Color(0xFF1C6E8C), Color(0xFF8FD3D1))),
)

/**
 * Theme-Auswahl: Farbschema und Hintergrund an einer Stelle. Ein Tipp wechselt
 * sofort in der ganzen App, so sieht man direkt, wie es wirkt. Premium-Einträge
 * sind ohne Premium gesperrt (Tippen führt zum Einlösen); in Builds ohne
 * Premium (GitHub/F-Droid) erscheinen sie gar nicht erst.
 */
@Composable
fun ThemeDialog(
    selected: String,
    presetIndex: Int,
    isPremium: Boolean,
    premiumAvailable: Boolean,
    onSelectTheme: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onLocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    val current = AppThemes.find(selected).id
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_title)) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.theme_section_colour),
                    style = LabelCaps,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                AppThemes.forPicker(premiumAvailable, isPremium).forEach { theme ->
                    val locked = theme.premium && !isPremium
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = theme.id == current, role = Role.RadioButton) {
                                if (locked) onLocked() else onSelectTheme(theme.id)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = theme.id == current, onClick = null)
                        Text(
                            stringResource(theme.label),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .weight(1f),
                        )
                        if (locked) LockedBadge()
                    }
                }
                if (premiumAvailable) {
                    Text(
                        stringResource(R.string.theme_section_background),
                        style = LabelCaps,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    )
                    // Zweispaltiges Raster ohne Lazy-Liste: Dialoge vertragen keine Lazy-Listen
                    Presets.chunked(2).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        ) {
                            row.forEach { preset ->
                                val i = Presets.indexOf(preset)
                                val locked = preset.premium && !isPremium
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(0.8f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (i == presetIndex) Modifier.border(
                                                BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
                                                RoundedCornerShape(16.dp),
                                            ) else Modifier,
                                        )
                                        .clickable { if (locked) onLocked() else onSelectPreset(i) },
                                ) {
                                    PresetBackground(preset, Modifier.fillMaxSize())
                                    Text(
                                        stringResource(preset.name),
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp),
                                    )
                                    if (locked) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = stringResource(R.string.premium_badge),
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(20.dp),
                                        )
                                    }
                                }
                            }
                            // Ungerade Anzahl: letzte Zeile auffüllen, damit die Karten gleich breit bleiben
                            if (row.size == 1) Spacer(Modifier.weight(1f))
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

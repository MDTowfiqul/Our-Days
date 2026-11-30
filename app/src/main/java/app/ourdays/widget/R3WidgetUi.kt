package app.ourdays.widget

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import ourdays.app.R

/** Text colours on the wine-red widget card, same as the old widgets. */
internal const val R3_WHITE = 0xFFFFFFFF.toInt()
internal const val R3_SOFT = 0xD9FFE3E7.toInt()

/**
 * Renders [text] as an image in the app font, shrinking it instead of
 * clipping when it is wider than [room] dp — the same behaviour the old
 * widgets had, in one place so the four new widgets cannot drift apart.
 */
internal fun fitLine(
    context: Context,
    text: String,
    typeface: Typeface,
    sizeSp: Float,
    color: Int,
    room: Float,
    weight: Int = 400,
    tight: Boolean = false,
): WidgetText.Line {
    val first = WidgetText.render(context, text, typeface, sizeSp, color, weight, tight)
    if (first.widthDp <= room) return first
    val scale = (room / first.widthDp).coerceAtLeast(0.55f)
    return WidgetText.render(context, text, typeface, sizeSp, color, weight, tight, scale)
}

/**
 * The shared half-height card: wine-red like the Love card, a faint heart
 * bottom-right, content centred. [action] is the tap target of the whole
 * card, null when the card itself does nothing (its children carry buttons).
 * The content runs in the card Column's scope, so a child can take the
 * remaining height with `GlanceModifier.defaultWeight()` (the Moments list).
 */
@androidx.compose.runtime.Composable
internal fun R3Card(action: Action?, content: @androidx.compose.runtime.Composable androidx.glance.layout.ColumnScope.() -> Unit) {
    var modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(28.dp)
        .background(ImageProvider(R.drawable.widget_card_bg))
    if (action != null) modifier = modifier.clickable(action)
    Box(modifier = modifier) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                ImageProvider(R.drawable.widget_heart_deco),
                contentDescription = null,
                modifier = GlanceModifier.size(56.dp),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

/**
 * A line of text drawn as an image (widgets cannot use the app font
 * directly), for screen readers with the text as description. Named R3Text
 * so it cannot clash with the old widgets' TextImage, which lives in the
 * file slated for deletion.
 */
@androidx.compose.runtime.Composable
internal fun R3Text(line: WidgetText.Line, description: String, modifier: GlanceModifier = GlanceModifier) {
    Image(
        ImageProvider(line.bitmap),
        contentDescription = description,
        modifier = modifier.width(line.widthDp.dp).height(line.heightDp.dp),
    )
}

/** This widget's own relationship choice, in Glance state (tap cycles it). */
internal val REL_KEY = stringPreferencesKey("relationship_id")

/**
 * The settings a widget shows: the app's widget relationship, overridden
 * by this widget's own switcher choice ([REL_KEY] in Glance state).
 * Read inside the content, like the Moments widget reads its index.
 */
@androidx.compose.runtime.Composable
internal fun effectiveWidgetSettings(base: LoveSettings): LoveSettings {
    val relId = currentState<Preferences>()[REL_KEY]
    return if (relId != null && base.relationships.any { it.id == relId }) {
        base.copy(selected = relId)
    } else {
        base
    }
}

/**
 * Connection switcher (round 4): the current relationship's names plus a
 * Switch mark, top row of the widget. Tapping cycles to the next
 * relationship — Android widgets cannot swipe sideways, tap-to-switch is
 * the closest. Only shown with 2+ relationships; the caller decides
 * whether there is room for the row (the 1-row widgets are tight).
 */
@androidx.compose.runtime.Composable
internal fun R3Switcher(settings: LoveSettings, widget: String) {
    if (settings.relationships.size < 2) return
    val context = LocalContext.current
    val size = LocalSize.current
    val room = size.width.value - 36f
    val body = WidgetText.typeface(context, settings.font, heading = false)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(
                actionRunCallback<SwitchRelationshipCallback>(
                    parameters = actionParametersOf(SwitchRelationshipCallback.WIDGET_KEY to widget),
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val names = settings.namesOf(settings.relationship)
        R3Text(fitLine(context, names, body, 12f, R3_SOFT, room - 64f), names)
        Spacer(GlanceModifier.defaultWeight())
        val switch = context.getString(R.string.widget_r3_switch)
        R3Text(fitLine(context, switch, body, 12f, R3_WHITE, 56f, weight = 600), switch)
    }
}

/** Next relationship id when the switcher is tapped (wraps around). */
internal fun nextRelationshipId(ids: List<String>, current: String?): String? {
    if (ids.size < 2) return null
    val idx = ids.indexOf(current).takeIf { it >= 0 } ?: 0
    return ids[(idx + 1) % ids.size]
}

/** Cycles one widget to the next relationship (see [R3Switcher]). */
class SwitchRelationshipCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val widget = parameters[WIDGET_KEY] ?: return
        val settings = LoveRepository(context).current().forWidget()
        val ids = settings.relationships.map { it.id }
        if (ids.size < 2) return
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                val current = this[REL_KEY] ?: settings.relationship.id
                this[REL_KEY] = nextRelationshipId(ids, current) ?: return@apply
            }
        }
        when (widget) {
            "love" -> LoveCardWidget().update(context, glanceId)
            "live" -> LiveCounterWidget().update(context, glanceId)
            "moments" -> MomentsCarouselWidget().update(context, glanceId)
        }
    }

    companion object {
        internal val WIDGET_KEY = ActionParameters.Key<String>("widget")
    }
}

package app.ourdays.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import app.ourdays.Shortcuts
import ourdays.app.R
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Moment
import app.ourdays.data.Texts

/**
 * Round 3 Moments widget, half height. Glance 1.1 has no horizontal swipe
 * list (only a vertical lazy list), so "slideable" here means stepping: the
 * arrows move through the moments one at a time, newest first, and wrap
 * around at the ends. The position is per-widget Glance state, so two
 * Moments widgets can sit on different moments. The add button opens the
 * app straight into a new moment, same as the app shortcut.
 */
class MomentsCarouselWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        val moments = recent(settings.visibleMoments)
        provideContent { MomentsCarouselContent(settings, moments) }
    }

    companion object {
        internal val INDEX_KEY = intPreferencesKey("moment_index")

        /** The newest moments first, at most [count]. */
        fun recent(moments: List<Moment>, count: Int = 20): List<Moment> =
            moments.sortedByDescending { it.date }.take(count)
    }
}

@androidx.compose.runtime.Composable
private fun MomentsCarouselContent(
    settings: LoveSettings,
    moments: List<Moment>,
) {
    val context = LocalContext.current
    // Per-widget position from Glance state (composable-only read); a second
    // Moments widget can sit on a different moment.
    val index = currentState<Preferences>()[MomentsCarouselWidget.INDEX_KEY]
        ?.coerceIn(0, (moments.size - 1).coerceAtLeast(0)) ?: 0
    val thumb = moments.getOrNull(index)?.photoPaths?.firstOrNull()
        ?.let { runCatching { WidgetPhoto.photo(it, 96, 96) }.getOrNull() }
    val size = LocalSize.current
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f - 64f // arrows on both sides

    R3Card(null) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = context.getString(R.string.tab_moments)
            R3Text(fitLine(context, title, heading, 14f, R3_WHITE, room, weight = 600), title)
            Spacer(GlanceModifier.defaultWeight())
            val add = "+ ${context.getString(R.string.widget_r3_add)}"
            R3Text(
                fitLine(context, add, body, 12f, R3_SOFT, room),
                add,
                modifier = GlanceModifier.clickable(WidgetActions.openApp(Shortcuts.ACTION_ADD_MOMENT)),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        if (moments.isEmpty()) {
            val empty = context.getString(R.string.widget_moments_empty)
            R3Text(fitLine(context, empty, heading, 16f, R3_WHITE, room, weight = 600), empty)
            Spacer(GlanceModifier.height(2.dp))
            val hint = context.getString(R.string.widget_moments_empty_hint)
            R3Text(fitLine(context, hint, body, 12f, R3_SOFT, room), hint)
        } else {
            val moment = moments[index]
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    ImageProvider(R.drawable.ic_chevron_left),
                    contentDescription = context.getString(R.string.widget_r3_previous_moment),
                    modifier = GlanceModifier.size(28.dp).clickable(actionRunCallback<StepMomentCallback>(
                        parameters = actionParametersOf(StepMomentCallback.DIRECTION_KEY to -1),
                    )),
                )
                if (thumb != null) {
                    Image(
                        ImageProvider(thumb),
                        contentDescription = null,
                        modifier = GlanceModifier.size(40.dp).cornerRadius(10.dp),
                    )
                    Spacer(GlanceModifier.width(10.dp))
                }
                Column(modifier = GlanceModifier.defaultWeight()) {
                    R3Text(fitLine(context, moment.title, body, 13f, R3_WHITE, room, weight = 600), moment.title)
                    val date = Texts.mediumDate(moment.date)
                    R3Text(fitLine(context, date, body, 11f, R3_SOFT, room), date)
                }
                Image(
                    ImageProvider(R.drawable.ic_chevron_right),
                    contentDescription = context.getString(R.string.widget_r3_next_moment),
                    modifier = GlanceModifier.size(28.dp).clickable(actionRunCallback<StepMomentCallback>(
                        parameters = actionParametersOf(StepMomentCallback.DIRECTION_KEY to 1),
                    )),
                )
            }
        }
    }
}

/** Steps the Moments widget to the previous (-1) or next (+1) moment. */
class StepMomentCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val direction = parameters[DIRECTION_KEY] ?: return
        val settings = LoveRepository(context).current().forWidget()
        val count = MomentsCarouselWidget.recent(settings.visibleMoments).size
        if (count == 0) return
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                val current = this[MomentsCarouselWidget.INDEX_KEY] ?: 0
                this[MomentsCarouselWidget.INDEX_KEY] = ((current + direction) % count + count) % count
            }
        }
        MomentsCarouselWidget().update(context, glanceId)
    }

    companion object {
        internal val DIRECTION_KEY = ActionParameters.Key<Int>("direction")
    }
}

class MomentsCarouselWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentsCarouselWidget()
}

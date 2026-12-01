package app.ourdays.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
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
 * Moments widget (round 4): a vertical list that scrolls up and down like
 * the Gmail widget, newest first — no more stepping through one moment at
 * a time with arrows. The + icon sits bottom-right and opens the app
 * straight into a new moment; the connection switcher sits on top when
 * the widget is tall enough (the 4x2 default) and there is more than one
 * relationship. The relationship shown is this widget's own choice
 * ([effectiveWidgetSettings]), so two Moments widgets can follow different
 * connections.
 */
class MomentsCarouselWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        provideContent { MomentsCarouselContent(effectiveWidgetSettings(settings)) }
    }

    companion object {
        /** The newest moments first, at most [count]. */
        fun recent(moments: List<Moment>, count: Int = 20): List<Moment> =
            moments.sortedByDescending { it.date }.take(count)
    }
}

@androidx.compose.runtime.Composable
private fun MomentsCarouselContent(settings: LoveSettings) {
    val context = LocalContext.current
    val moments = MomentsCarouselWidget.recent(settings.visibleMoments)
    val size = LocalSize.current
    val tall = size.height >= 110.dp
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f

    R3Card(null) {
        if (tall) {
            R3Switcher(settings, "moments")
            Spacer(GlanceModifier.height(4.dp))
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = context.getString(R.string.tab_moments)
            R3Text(fitLine(context, title, heading, 14f, R3_WHITE, room, weight = 600), title)
        }
        Spacer(GlanceModifier.height(6.dp))
        if (moments.isEmpty()) {
            val empty = context.getString(R.string.widget_moments_empty)
            R3Text(fitLine(context, empty, heading, 16f, R3_WHITE, room, weight = 600), empty)
            Spacer(GlanceModifier.height(2.dp))
            val hint = context.getString(R.string.widget_moments_empty_hint)
            R3Text(fitLine(context, hint, body, 12f, R3_SOFT, room), hint)
        } else {
            LazyColumn(modifier = GlanceModifier.defaultWeight()) {
                items(moments.size) { index ->
                    val moment = moments[index]
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val thumb = moment.photoPaths.firstOrNull()
                            ?.let { runCatching { WidgetPhoto.photo(it, 96, 96) }.getOrNull() }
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
                    }
                }
            }
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(GlanceModifier.defaultWeight())
            Image(
                ImageProvider(R.drawable.ic_plus),
                contentDescription = context.getString(R.string.widget_r3_add),
                modifier = GlanceModifier.size(28.dp).clickable(
                    WidgetActions.openApp(Shortcuts.ACTION_ADD_MOMENT),
                ),
            )
        }
    }
}

class MomentsCarouselWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentsCarouselWidget()
}

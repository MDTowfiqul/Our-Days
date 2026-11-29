package app.ourdays.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import app.ourdays.MainActivity
import app.ourdays.Shortcuts
import ourdays.app.R
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Moment
import app.ourdays.data.Texts

/**
 * Recent moments on the home screen, with a quick-add button that opens the
 * moment editor straight away (same as the app shortcut). Tapping a moment
 * opens the app; tapping "+" adds a new moment.
 */
class MomentsWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        provideContent { MomentsContent(settings) }
    }

    companion object {
        /** The newest moments first, at most [count]. */
        fun recent(moments: List<Moment>, count: Int = 3): List<Moment> =
            moments.sortedByDescending { it.date }.take(count)
    }
}

@androidx.compose.runtime.Composable
private fun MomentsContent(settings: LoveSettings) {
    val context = LocalContext.current
    val size = LocalSize.current
    val flat = size.height < 110.dp
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f
    val recent = MomentsWidget.recent(settings.visibleMoments)

    // Zu lange Texte verkleinern statt abschneiden
    fun line(text: String, typeface: android.graphics.Typeface, sizeSp: Float, color: Int, weight: Int = 400, tight: Boolean = false): WidgetText.Line {
        val first = WidgetText.render(context, text, typeface, sizeSp, color, weight, tight)
        if (first.widthDp <= room) return first
        val scale = (room / first.widthDp).coerceAtLeast(0.55f)
        return WidgetText.render(context, text, typeface, sizeSp, color, weight, tight, scale)
    }

    val addIntent = Intent(context, MainActivity::class.java).setAction(Shortcuts.ACTION_ADD_MOMENT)
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(ImageProvider(R.drawable.widget_card_bg))
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                ImageProvider(R.drawable.widget_heart_deco),
                contentDescription = null,
                modifier = GlanceModifier.size(if (flat) 70.dp else 84.dp),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = if (flat) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val title = context.getString(R.string.tab_moments)
                TextImage(line(title, heading, 14f, WHITE, weight = 600), title)
                Spacer(GlanceModifier.defaultWeight())
                // Schnelles Hinzufügen: derselbe Weg wie die App-Abkürzung
                val add = "+ ${context.getString(R.string.moment_new)}"
                TextImage(
                    line(add, body, 12f, SOFT),
                    add,
                    modifier = GlanceModifier.clickable(actionStartActivity(addIntent)),
                )
            }
            Spacer(GlanceModifier.height(8.dp))
            if (recent.isEmpty()) {
                val empty = context.getString(R.string.widget_moments_empty)
                TextImage(line(empty, heading, 16f, WHITE, weight = 600), empty)
                Spacer(GlanceModifier.height(4.dp))
                val hint = context.getString(R.string.widget_moments_empty_hint)
                TextImage(line(hint, body, 12f, SOFT), hint)
            } else {
                recent.forEachIndexed { i, moment ->
                    if (i > 0) Spacer(GlanceModifier.height(6.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextImage(line(moment.title, body, 13f, WHITE, weight = 600), moment.title)
                        Spacer(GlanceModifier.defaultWeight())
                        val date = Texts.mediumDate(moment.date)
                        TextImage(line(date, body, 11f, SOFT), date)
                    }
                }
            }
        }
    }
}

class MomentsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentsWidget()
}

package app.ourdays.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import app.ourdays.MainActivity
import ourdays.app.R
import app.ourdays.data.LoveMath
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Names
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Round 3 Love card: the old photo card, half the height. Names and the days
 * together, nothing else at the default size; stretched taller it also shows
 * the next special day. The day count comes from [LoveMath.daysTogether] —
 * the one shared source the Live counter uses too, so the two can never
 * disagree by a day again.
 */
class LoveCardWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact
    override val stateDefinition = androidx.glance.state.PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        provideContent { LoveCardContent(effectiveWidgetSettings(settings)) }
    }
}

@androidx.compose.runtime.Composable
private fun LoveCardContent(settings: LoveSettings) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val days = LoveMath.daysTogether(settings.startDate, today)
    val future = settings.startDate.isAfter(today)
    val next = LoveMath.upcoming(settings.startDate, today, 1).firstOrNull()
    val size = LocalSize.current
    val tall = size.height >= 110.dp
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f
    val label = if (future) {
        context.getString(R.string.widget_days_until)
    } else {
        context.resources.getQuantityString(R.plurals.unit_days_together, days.toInt())
    }

    R3Card(actionStartActivity<MainActivity>()) {
        // Round 4: connection switcher on top, when there is room for it.
        if (tall) {
            R3Switcher(settings, "love")
            Spacer(GlanceModifier.height(4.dp))
        }
        // Names with a small drawn heart between them, like the old card
        Row(verticalAlignment = Alignment.CenterVertically) {
            val names = settings.shownNames().let { if (it.size > 3) listOf(Names.join(it)) else it }
            var lines = names.map { WidgetText.render(context, it, heading, 13f, R3_SOFT) }
            val total = lines.sumOf { it.widthDp.toDouble() } + (names.size - 1) * 23
            if (total > room) {
                val scale = (room / total).toFloat().coerceAtLeast(0.6f)
                lines = names.map { WidgetText.render(context, it, heading, 13f, R3_SOFT, scale = scale) }
            }
            lines.forEachIndexed { i, line ->
                if (i > 0) {
                    Spacer(GlanceModifier.width(5.dp))
                    Image(
                        ImageProvider(R.drawable.ic_heart_small),
                        contentDescription = null,
                        modifier = GlanceModifier.size(13.dp),
                    )
                    Spacer(GlanceModifier.width(5.dp))
                }
                R3Text(line, names[i])
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        // Number and label side by side: the half-height layout
        Row(verticalAlignment = Alignment.Bottom) {
            val number = fitLine(context, formatNumber(days), heading, 28f, R3_WHITE, room, weight = 700, tight = true)
            R3Text(number, formatNumber(days))
            Spacer(GlanceModifier.width(8.dp))
            R3Text(fitLine(context, label, body, 13f, R3_SOFT, room), label)
        }
        if (tall && next != null && !future) {
            Spacer(GlanceModifier.height(8.dp))
            val previous = LoveMath.previousMilestoneDate(settings.startDate, today)
            val totalDays = ChronoUnit.DAYS.between(previous, next.date).coerceAtLeast(1)
            val done = ChronoUnit.DAYS.between(previous, today)
            LinearProgressIndicator(
                progress = done.toFloat() / totalDays,
                modifier = GlanceModifier.width(90.dp).height(4.dp),
                color = androidx.glance.unit.ColorProvider(androidx.compose.ui.graphics.Color(0xFFFFB2B9)),
                backgroundColor = androidx.glance.unit.ColorProvider(androidx.compose.ui.graphics.Color(0x33FFFFFF)),
            )
            Spacer(GlanceModifier.height(6.dp))
            val nextText = context.getString(R.string.widget_next, Texts.milestoneTitle(context, next))
            R3Text(fitLine(context, nextText, body, 11f, R3_SOFT, room), nextText)
        }
    }
}

class LoveCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoveCardWidget()
}

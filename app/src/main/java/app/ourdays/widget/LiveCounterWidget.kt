package app.ourdays.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.width
import app.ourdays.Shortcuts
import ourdays.app.R
import app.ourdays.data.LoveMath
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import app.ourdays.data.liveSpan
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Round 3 Live counter, half height: the Live tab as a widget. The big number
 * is [LoveMath.daysTogether] — the one shared source the Love card uses too,
 * so the two can never disagree by a day again (the old widget read
 * liveSpan().totalDays, complete 24-hour periods from the start *time*, and
 * showed one less until that time of day). The smaller breakdown underneath
 * (years/months/days, hours/minutes) still comes from [liveSpan], exactly
 * like the Live page, and only appears when the widget is stretched taller.
 * A widget cannot tick every second, so the values are a snapshot from the
 * last update (hourly); tapping it opens the live counter in the app.
 */
class LiveCounterWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact
    override val stateDefinition = androidx.glance.state.PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        val now = LocalDateTime.now()
        provideContent { LiveCounterContent(effectiveWidgetSettings(settings), now) }
    }
}

@androidx.compose.runtime.Composable
private fun LiveCounterContent(settings: LoveSettings, now: LocalDateTime) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val days = LoveMath.daysTogether(settings.startDate, today)
    val future = settings.startDateTime.isAfter(now)
    val span = liveSpan(settings.startDateTime, now)
    val size = LocalSize.current
    val tall = size.height >= 110.dp
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f

    R3Card(WidgetActions.openApp(Shortcuts.ACTION_LIVE)) {
        // Round 4: with 2+ relationships the top row is the connection
        // switcher (tap cycles) instead of the title — the 1-row widget
        // has no room for both.
        if (settings.relationships.size > 1) {
            R3Switcher(settings, "live")
        } else {
            val title = context.getString(R.string.tab_live)
            R3Text(fitLine(context, title, heading, 13f, R3_SOFT, room), title)
        }
        Spacer(GlanceModifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            val number = fitLine(context, formatNumber(days), heading, 28f, R3_WHITE, room, weight = 700, tight = true)
            R3Text(number, formatNumber(days))
            Spacer(GlanceModifier.width(8.dp))
            val label = if (future) {
                context.getString(R.string.widget_days_until)
            } else {
                context.resources.getQuantityString(R.plurals.unit_days_together, days.toInt())
            }
            R3Text(fitLine(context, label, body, 13f, R3_SOFT, room), label)
        }
        if (tall && !future) {
            Spacer(GlanceModifier.height(8.dp))
            // Years/months/days like on the Live tab, plus hours and minutes
            val detail = listOfNotNull(
                Texts.count(context, R.plurals.years, span.years.toLong()).takeIf { span.years > 0 },
                Texts.count(context, R.plurals.months, span.months.toLong()).takeIf { span.months > 0 || span.years > 0 },
                Texts.count(context, R.plurals.days, span.days.toLong()),
            ).joinToString(" · ")
            R3Text(fitLine(context, detail, body, 11f, R3_SOFT, room), detail)
            Spacer(GlanceModifier.height(4.dp))
            val hours = context.getString(
                R.string.widget_live_hours,
                formatNumber(span.totalHours),
                formatNumber(span.totalMinutes % 60),
            )
            R3Text(fitLine(context, hours, body, 11f, R3_SOFT, room), hours)
        }
    }
}

class LiveCounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveCounterWidget()
}

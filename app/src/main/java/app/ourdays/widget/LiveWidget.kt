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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import app.ourdays.MainActivity
import app.ourdays.Shortcuts
import ourdays.app.R
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import app.ourdays.data.liveSpan
import java.time.LocalDateTime

/**
 * The Live tab as a widget: days together plus the years/months/days and hours/minutes
 * breakdown. A widget cannot tick every second, so the values are a snapshot from the
 * last update (hourly); tapping it opens the live counter in the app.
 */
class LiveWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        val now = LocalDateTime.now()
        provideContent { LiveContent(settings, now) }
    }
}

@androidx.compose.runtime.Composable
private fun LiveContent(settings: LoveSettings, now: LocalDateTime) {
    val context = LocalContext.current
    val start = settings.startDateTime
    val future = start.isAfter(now)
    val span = liveSpan(start, now)
    val size = LocalSize.current
    val wide = size.width >= 200.dp
    val flat = size.height < 110.dp
    val heading = WidgetText.typeface(context, settings.font, heading = true)
    val body = WidgetText.typeface(context, settings.font, heading = false)
    val room = size.width.value - 36f

    // Zu lange Texte verkleinern statt abschneiden
    fun line(text: String, typeface: android.graphics.Typeface, sizeSp: Float, color: Int, weight: Int = 400, tight: Boolean = false): WidgetText.Line {
        val first = WidgetText.render(context, text, typeface, sizeSp, color, weight, tight)
        if (first.widthDp <= room) return first
        val scale = (room / first.widthDp).coerceAtLeast(0.55f)
        return WidgetText.render(context, text, typeface, sizeSp, color, weight, tight, scale)
    }

    val liveIntent = Intent(context, MainActivity::class.java).setAction(Shortcuts.ACTION_LIVE)
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(ImageProvider(R.drawable.widget_card_bg))
            .clickable(actionStartActivity(liveIntent)),
    ) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                ImageProvider(R.drawable.widget_heart_deco),
                contentDescription = null,
                modifier = GlanceModifier.size(if (flat) 70.dp else if (wide) 110.dp else 84.dp),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = if (flat) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = context.getString(R.string.tab_live)
            TextImage(line(title, heading, 13f, SOFT), title)
            Spacer(GlanceModifier.height(if (flat) 4.dp else 6.dp))
            val numberText = formatNumber(span.totalDays)
            val number = line(numberText, heading, if (flat) 30f else if (wide) 40f else 34f, WHITE, weight = 700, tight = true)
            val label = if (future) {
                context.getString(R.string.widget_days_until)
            } else {
                context.resources.getQuantityString(R.plurals.unit_days_together, span.totalDays.toInt())
            }
            if (wide || flat) {
                Row(verticalAlignment = Alignment.Bottom) {
                    TextImage(number, numberText)
                    Spacer(GlanceModifier.width(8.dp))
                    TextImage(WidgetText.render(context, label, body, 14f, SOFT), label)
                }
            } else {
                TextImage(number, numberText)
                Spacer(GlanceModifier.height(4.dp))
                TextImage(WidgetText.render(context, label, body, 13f, SOFT), label)
            }
            if (!flat && !future) {
                Spacer(GlanceModifier.height(8.dp))
                // Jahre/Monate/Tage wie auf dem Live-Tab, dazu Stunden und Minuten als Stand
                val detail = listOfNotNull(
                    Texts.count(context, R.plurals.years, span.years.toLong()).takeIf { span.years > 0 },
                    Texts.count(context, R.plurals.months, span.months.toLong()).takeIf { span.months > 0 || span.years > 0 },
                    Texts.count(context, R.plurals.days, span.days.toLong()),
                ).joinToString(" · ")
                TextImage(line(detail, body, 11f, SOFT), detail)
                Spacer(GlanceModifier.height(4.dp))
                val hours = context.getString(
                    R.string.widget_live_hours,
                    formatNumber(span.totalHours),
                    formatNumber(span.totalMinutes % 60),
                )
                TextImage(line(hours, body, 11f, SOFT), hours)
            }
        }
    }
}

class LiveWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveWidget()
}

package app.ourdays.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import app.ourdays.Shortcuts
import app.ourdays.data.LoveRepository
import ourdays.app.R
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Round 3 Special moment widget, half height. The first time it is blank:
 * a plus icon and nothing else — tapping it opens the app to choose a
 * special day or moment. Once chosen it counts the days until that day
 * arrives (a past date counts to its next yearly anniversary). Tapping it
 * again opens the app to choose a different one. The choice lives in
 * [WidgetSpecialMoment], shared by the widget and the app.
 */
class SpecialMomentWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val choice = WidgetSpecialMoment.load(context)
        val font = LoveRepository(context).current().forWidget().font
        provideContent { SpecialMomentContent(choice, font) }
    }
}

@androidx.compose.runtime.Composable
private fun SpecialMomentContent(choice: SpecialMomentChoice?, font: String) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val size = LocalSize.current
    val tall = size.height >= 110.dp
    val heading = WidgetText.typeface(context, font, heading = true)
    val body = WidgetText.typeface(context, font, heading = false)
    val room = size.width.value - 36f
    // Both states tap through to the same chooser in the app.
    R3Card(WidgetActions.openApp(Shortcuts.ACTION_PICK_SPECIAL_MOMENT)) {
        if (choice == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    ImageProvider(R.drawable.ic_plus),
                    contentDescription = context.getString(R.string.widget_r3_special_empty),
                    modifier = GlanceModifier.size(32.dp),
                )
                Spacer(GlanceModifier.height(6.dp))
                val empty = context.getString(R.string.widget_r3_special_empty)
                R3Text(
                    fitLine(context, empty, heading, 14f, R3_WHITE, room, weight = 600),
                    empty,
                )
                Spacer(GlanceModifier.height(2.dp))
                val hint = context.getString(R.string.widget_r3_special_empty_hint)
                R3Text(
                    fitLine(context, hint, body, 12f, R3_SOFT, room),
                    hint,
                )
            }
            return@R3Card
        }
        val target = WidgetSpecialMoment.targetDate(choice.date, today)
        val days = ChronoUnit.DAYS.between(today, target)
        R3Text(fitLine(context, choice.title, heading, 13f, R3_SOFT, room), choice.title)
        Spacer(GlanceModifier.height(4.dp))
        if (days == 0L) {
            val todayText = context.getString(R.string.widget_today)
            R3Text(fitLine(context, todayText, heading, 28f, R3_WHITE, room, weight = 700, tight = true), todayText)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                val number = fitLine(context, formatNumber(days), heading, 28f, R3_WHITE, room, weight = 700, tight = true)
                R3Text(number, formatNumber(days))
                Spacer(GlanceModifier.width(8.dp))
                val label = context.resources.getQuantityString(R.plurals.widget_countdown_days, days.toInt())
                R3Text(fitLine(context, label, body, 13f, R3_SOFT, room), label)
            }
        }
        if (tall) {
            Spacer(GlanceModifier.height(6.dp))
            val date = Texts.mediumDate(target)
            R3Text(fitLine(context, date, body, 11f, R3_SOFT, room), date)
        }
    }
}

class SpecialMomentWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SpecialMomentWidget()
}

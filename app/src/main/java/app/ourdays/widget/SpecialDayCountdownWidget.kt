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
import ourdays.app.R
import app.ourdays.data.BirthdayMath
import app.ourdays.data.LoveMath
import app.ourdays.data.LoveRepository
import app.ourdays.data.LoveSettings
import app.ourdays.data.Milestone
import app.ourdays.data.Moment
import app.ourdays.data.MomentMath
import app.ourdays.data.Person
import app.ourdays.data.Texts
import app.ourdays.data.formatNumber
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Days until the next special day: the nearest anniversary, round day, moment
 * anniversary or birthday. Unlike [CountdownWidget], which counts down to the
 * next *planned moment*, this one counts to the next *special day*.
 */
class SpecialDayCountdownWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = LoveRepository(context).current().forWidget()
        val next = nextSpecialDay(settings.startDate, settings.visibleMoments, settings.people, LocalDate.now())
        provideContent { SpecialDayContent(settings, next) }
    }

    companion object {
        /**
         * The next special day from [today] (today included): the nearest of the
         * relationship milestones, the moment anniversaries and the birthdays.
         * A relationship milestone always exists within weeks, so this never
         * returns null.
         */
        fun nextSpecialDay(
            startDate: LocalDate,
            moments: List<Moment>,
            people: List<Person>,
            today: LocalDate,
        ): Milestone {
            val candidates = buildList {
                addAll(LoveMath.milestonesOn(startDate, today))
                addAll(MomentMath.milestonesOn(moments, today))
                addAll(BirthdayMath.milestonesOn(people, today))
                addAll(LoveMath.upcoming(startDate, today, 1))
                addAll(MomentMath.upcoming(moments, today, 1))
                addAll(BirthdayMath.upcoming(people, today, 1))
            }
            // Bei gleichem Datum zuerst der eigene Jahrestag, dann Moment, dann Geburtstag
            return candidates.minWithOrNull(
                compareBy({ it.date }, { kindOrder(it.kind) }),
            ) ?: Milestone(app.ourdays.data.MilestoneKind.MONTHS, 1, today.plusDays(1))
        }

        private fun kindOrder(kind: app.ourdays.data.MilestoneKind): Int = when (kind) {
            app.ourdays.data.MilestoneKind.YEARS,
            app.ourdays.data.MilestoneKind.MONTHS,
            app.ourdays.data.MilestoneKind.DAYS,
            app.ourdays.data.MilestoneKind.WEEKS -> 0
            app.ourdays.data.MilestoneKind.MOMENT -> 1
            app.ourdays.data.MilestoneKind.BIRTHDAY -> 2
            app.ourdays.data.MilestoneKind.PLANNED -> 3
        }
    }
}

@androidx.compose.runtime.Composable
private fun SpecialDayContent(settings: LoveSettings, next: Milestone) {
    val context = LocalContext.current
    val today = LocalDate.now()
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
                modifier = GlanceModifier.size(if (flat) 70.dp else if (wide) 110.dp else 84.dp),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = if (flat) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = Texts.milestoneTitle(context, next)
            TextImage(line(title, heading, 13f, SOFT), title)
            Spacer(GlanceModifier.height(if (flat) 4.dp else 6.dp))
            val days = ChronoUnit.DAYS.between(today, next.date)
            val numberText = if (days == 0L) context.getString(R.string.widget_today) else formatNumber(days)
            val number = line(numberText, heading, if (flat) 30f else if (wide) 40f else 34f, WHITE, weight = 700, tight = true)
            if (days == 0L) {
                TextImage(number, numberText)
            } else {
                val label = context.resources.getQuantityString(R.plurals.widget_countdown_days, days.toInt())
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
            }
            if (!flat) {
                Spacer(GlanceModifier.height(8.dp))
                val date = Texts.mediumDate(next.date)
                TextImage(line(date, body, 11f, SOFT), date)
            }
        }
    }
}

class SpecialDayCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SpecialDayCountdownWidget()
}

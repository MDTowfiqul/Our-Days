package app.ourdays.widget

import android.content.Context
import java.time.LocalDate

/** The moment the Special moment widget counts down to, chosen in the app. */
data class SpecialMomentChoice(
    val id: String,
    val title: String,
    val date: LocalDate,
)

/**
 * The Special moment widget's choice. It lives in its own SharedPreferences
 * file (not in the Love data model and not in Glance state): the widget only
 * reads it, and the app writes it when the user picks a moment on the
 * Moments page. One choice for the widget type — every Special moment
 * widget on the home screen counts down to the same chosen day.
 */
object WidgetSpecialMoment {
    private const val PREFS = "widget_special_moment"
    private const val KEY_ID = "id"
    private const val KEY_TITLE = "title"
    private const val KEY_DATE = "date"

    fun load(context: Context): SpecialMomentChoice? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = prefs.getString(KEY_DATE, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return null
        val title = prefs.getString(KEY_TITLE, null) ?: return null
        return SpecialMomentChoice(prefs.getString(KEY_ID, "") ?: "", title, date)
    }

    fun save(context: Context, id: String, title: String, date: LocalDate) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ID, id)
            .putString(KEY_TITLE, title)
            .putString(KEY_DATE, date.toString())
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    /**
     * The day the widget counts down to. A date still ahead counts as-is;
     * a past date counts to its next yearly anniversary — the same rule
     * [app.ourdays.data.MomentMath.nextAnniversary] uses, so a past moment
     * (e.g. last year's trip) counts to this year's anniversary of it.
     * 29 February falls back to 28 February in non-leap years (plusYears).
     */
    fun targetDate(date: LocalDate, today: LocalDate): LocalDate {
        if (!date.isBefore(today)) return date
        var years = maxOf(1, today.year - date.year).toLong()
        var next = date.plusYears(years)
        while (next.isBefore(today)) next = date.plusYears(++years)
        return next
    }
}

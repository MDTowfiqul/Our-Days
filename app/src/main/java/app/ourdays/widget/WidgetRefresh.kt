package app.ourdays.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager

/**
 * Refreshes the four round 3 widgets. Deliberately not updateAll(): Glance
 * remembers which receiver belongs to which widget class by class name, and
 * R8 shortens those names — after an update the short names can swap and
 * updateAll() would draw the Love card as the counter widget and back again.
 * Going straight through each receiver's widget IDs (as the old refresh
 * helper did) avoids that.
 */
object WidgetRefresh {
    suspend fun refreshAll(context: Context) {
        update(context, LoveCardWidgetReceiver::class.java, LoveCardWidget())
        update(context, LiveCounterWidgetReceiver::class.java, LiveCounterWidget())
        update(context, MomentsCarouselWidgetReceiver::class.java, MomentsCarouselWidget())
        update(context, SpecialMomentWidgetReceiver::class.java, SpecialMomentWidget())
    }

    private suspend fun update(context: Context, receiver: Class<*>, widget: GlanceAppWidget) {
        val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, receiver))
        val glance = GlanceAppWidgetManager(context)
        ids.forEach { id -> runCatching { widget.update(context, glance.getGlanceIdBy(id)) } }
    }
}

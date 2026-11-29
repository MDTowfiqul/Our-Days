package app.ourdays.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import app.ourdays.MainActivity

/**
 * Glance offers actionStartActivity only as a plain activity type or a
 * ComponentName — neither can carry an Intent action. Widget taps that must
 * open a specific screen (same as the app shortcuts) therefore go through
 * this callback, which starts MainActivity with the Shortcuts action
 * (see Shortcuts and MainActivity.handleIntent).
 */
object WidgetActions {
    internal val actionKey = ActionParameters.Key<String>("action")

    /** Opens MainActivity and jumps to the screen for [action]. */
    fun openApp(action: String): Action =
        actionRunCallback<OpenMainActivityCallback>(
            parameters = actionParametersOf(actionKey to action),
        )
}

class OpenMainActivityCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val intent = Intent(context, MainActivity::class.java).apply {
            parameters[WidgetActions.actionKey]?.let(::setAction)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

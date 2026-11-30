package app.ourdays.widget

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import ourdays.app.R

/** Text colours on the wine-red widget card, same as the old widgets. */
internal const val R3_WHITE = 0xFFFFFFFF.toInt()
internal const val R3_SOFT = 0xD9FFE3E7.toInt()

/**
 * Renders [text] as an image in the app font, shrinking it instead of
 * clipping when it is wider than [room] dp — the same behaviour the old
 * widgets had, in one place so the four new widgets cannot drift apart.
 */
internal fun fitLine(
    context: Context,
    text: String,
    typeface: Typeface,
    sizeSp: Float,
    color: Int,
    room: Float,
    weight: Int = 400,
    tight: Boolean = false,
): WidgetText.Line {
    val first = WidgetText.render(context, text, typeface, sizeSp, color, weight, tight)
    if (first.widthDp <= room) return first
    val scale = (room / first.widthDp).coerceAtLeast(0.55f)
    return WidgetText.render(context, text, typeface, sizeSp, color, weight, tight, scale)
}

/**
 * The shared half-height card: wine-red like the Love card, a faint heart
 * bottom-right, content centred. [action] is the tap target of the whole
 * card, null when the card itself does nothing (its children carry buttons).
 */
@androidx.compose.runtime.Composable
internal fun R3Card(action: Action?, content: @androidx.compose.runtime.Composable () -> Unit) {
    var modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(28.dp)
        .background(ImageProvider(R.drawable.widget_card_bg))
    if (action != null) modifier = modifier.clickable(action)
    Box(modifier = modifier) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                ImageProvider(R.drawable.widget_heart_deco),
                contentDescription = null,
                modifier = GlanceModifier.size(56.dp),
            )
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

/**
 * A line of text drawn as an image (widgets cannot use the app font
 * directly), for screen readers with the text as description. Named R3Text
 * so it cannot clash with the old widgets' TextImage, which lives in the
 * file slated for deletion.
 */
@androidx.compose.runtime.Composable
internal fun R3Text(line: WidgetText.Line, description: String, modifier: GlanceModifier = GlanceModifier) {
    Image(
        ImageProvider(line.bitmap),
        contentDescription = description,
        modifier = modifier.width(line.widthDp.dp).height(line.heightDp.dp),
    )
}

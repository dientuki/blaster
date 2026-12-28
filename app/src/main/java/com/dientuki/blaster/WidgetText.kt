package com.dientuki.blaster

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.fillMaxWidth

private const val GAP = "\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0"

// Spec 011, REQ-3
// Spec 032, REQ-3
@Composable
fun MovingText(text: String, sizeSp: Float, width: Dp, moves: Boolean, atStart: Boolean = false) {
    AndroidRemoteViews(textViews(LocalContext.current, text, sizeSp, width, moves, atStart), GlanceModifier.fillMaxWidth())
}

private fun textViews(
    context: Context,
    text: String,
    sizeSp: Float,
    width: Dp,
    moves: Boolean,
    atStart: Boolean,
): RemoteViews {
    val metrics = context.resources.displayMetrics
    val paint = Paint().apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        typeface = Typeface.DEFAULT_BOLD
    }
    val still = !moves || paint.measureText(text) <= width.value * metrics.density
    val layout = when {
        still && atStart -> R.layout.widget_text_still_start
        still -> R.layout.widget_text_still
        else -> when (scrollOf(paint.measureText(text + GAP) / metrics.density)) {
            Scroll.Short -> R.layout.widget_text
            Scroll.Medium -> R.layout.widget_text_slow
            Scroll.Long -> R.layout.widget_text_slower
        }
    }
    return RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.widget_text, if (still) text else text + GAP + text + GAP)
        setTextViewTextSize(R.id.widget_text, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setContentDescription(R.id.widget_text, text)
    }
}

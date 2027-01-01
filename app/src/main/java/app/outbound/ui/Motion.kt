package app.outbound.ui

import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.outbound.Focus

/** Arrives fast and settles slowly. Everything that moves in the app uses this curve. */
val Settle = CubicBezierEasing(.16f, 1f, .3f, 1f)
fun <T> settle(ms: Int = 320) = tween<T>(ms, easing = Settle)

/** Deeper pages come from the right, and leave to the right on the way back. */
fun slide(forward: Boolean): ContentTransform {
    val way = if (forward) 1 else -1
    return (slideInHorizontally(settle(380)) { way * it / 5 } + fadeIn(tween(220, 50))) togetherWith
        (slideOutHorizontally(settle(380)) { -way * it / 8 } + fadeOut(tween(110)))
}

/** For places side by side, such as tabs. */
fun swap(): ContentTransform = (fadeIn(tween(240, 70)) + scaleIn(settle(340), .985f)) togetherWith fadeOut(tween(90))

/** Opens downwards, for text that appears inside a page. */
@Composable
fun ColumnScope.Unfold(visible: Boolean, content: @Composable ColumnScope.() -> Unit) = AnimatedVisibility(
    visible, enter = expandVertically(settle()) + fadeIn(tween(220, 60)), exit = shrinkVertically(settle(240)) + fadeOut(tween(110)),
) { Column(content = content) }

/** True when the user switched animations off in Android. Compose follows that by itself, except for loops driven by frames. */
@Composable
fun rememberStill(): Boolean {
    val context = LocalContext.current
    return remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Sets [seen] to whether any part is on screen, so loops can rest when nobody sees them. */
fun Modifier.watch(seen: MutableState<Boolean>) = onGloballyPositioned { val b = it.boundsInWindow(); seen.value = b.height > 0 && b.width > 0 }

/** Gives a little under the finger. */
@Composable
fun Modifier.give(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, settle(if (pressed) 120 else 300), label = "give")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun Chevron(left: Boolean = false, color: Color = Dim, modifier: Modifier = Modifier) = Canvas(modifier.size(8.dp, 14.dp)) {
    val p = Path().apply { val a = if (left) size.width else 0f; moveTo(a, 1.dp.toPx()); lineTo(size.width - a, size.height / 2); lineTo(a, size.height - 1.dp.toPx()) }
    drawPath(p, color, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** How far out a journey goes: one ring for each level, the same picture as in the introduction. */
@Composable
fun LevelMark(level: Focus?, modifier: Modifier = Modifier) = Canvas(modifier.size(34.dp, 40.dp)) {
    val all = Focus.entries.size - 1; val to = level?.ordinal ?: 0
    repeat(all) { i ->
        val y = size.height * (.8f - .66f * i / (all - 1).coerceAtLeast(1)); val rx = size.width * (.2f + .3f * i / (all - 1).coerceAtLeast(1))
        drawOval(if (i < to) Ember.copy(alpha = .55f + .45f * (i + 1) / to) else Line, Offset(center.x - rx, y - rx * .3f), Size(rx * 2, rx * .6f), style = Stroke((if (i == to - 1) 1.8f else 1.2f).dp.toPx()))
    }
    drawCircle(if (to == 0) Ember else Bone, 2.dp.toPx(), Offset(center.x, size.height * .96f))
}

@Composable
private fun TabIcon(i: Int, color: Color) = Canvas(Modifier.size(24.dp)) {
    val u = size.width / 24; val line = Stroke(1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, o(x1, y1), o(x2, y2), line.width, StrokeCap.Round)
    when (i) {
        0 -> { drawCircle(color, 6.5f * u, o(8.8f, 12f), style = line); drawCircle(color, 6.5f * u, o(15.2f, 12f), style = line) }
        1 -> {
            drawRoundRect(color, o(2.5f, 5f), Size(19 * u, 14 * u), CornerRadius(2.5f * u), style = line)
            drawCircle(color, 2.2f * u, o(8f, 11.5f), style = line); drawCircle(color, 2.2f * u, o(16f, 11.5f), style = line); l(9f, 16.2f, 15f, 16.2f)
        }
        2 -> for ((x, y) in listOf(5.5f to 15f, 12f to 8f, 18.5f to 13f)) { l(x, 4f, x, y - 2.3f); l(x, y + 2.3f, x, 20f); drawCircle(color, 2.3f * u, o(x, y), style = line) }
        else -> {
            drawRoundRect(color, o(4.5f, 3.5f), Size(15 * u, 17 * u), CornerRadius(2.5f * u), style = line)
            l(8.5f, 8.5f, 15.5f, 8.5f); l(8.5f, 12f, 15.5f, 12f); l(8.5f, 15.5f, 12.5f, 15.5f)
        }
    }
}

@Composable
fun TabBar(names: List<String>, tab: Int, pick: (Int) -> Unit) {
    val at by animateFloatAsState(tab.toFloat(), settle(420), label = "tab")
    Row(Modifier.fillMaxWidth().background(Night).drawBehind {
        drawLine(Line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx())
        val w = size.width / names.size; val long = 28.dp.toPx(); val thick = 2.5.dp.toPx()
        drawRoundRect(Ember, Offset(w * (at + .5f) - long / 2, 0f), Size(long, thick), CornerRadius(thick))
    }.navigationBarsPadding()) {
        names.forEachIndexed { i, name ->
            val color by animateColorAsState(if (tab == i) Ember else Dim, tween(220), label = "tab colour")
            Column(Modifier.weight(1f).height(66.dp).selectable(tab == i, role = Role.Tab) { pick(i) }, Arrangement.Center, Alignment.CenterHorizontally) {
                TabIcon(i, color); Text(name, Modifier.padding(top = 3.dp), style = Small, color = color)
            }
        }
    }
}

package app.outbound.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.outbound.Figure
import kotlin.math.*

/** One small moving picture. Everything is drawn by code, so no one else's artwork is in the app. */
@Composable
fun Drawing(figure: Figure) {
    val clock = rememberInfiniteTransition("flow").animateFloat(0f, 1f, infiniteRepeatable(tween(if (figure == Figure.BRIDGE || figure == Figure.TRIANGLES) 27000 else 5000, easing = LinearEasing)), "flow")
    // Nothing is redrawn while the drawing is scrolled out of view.
    val seen = remember { mutableStateOf(true) }
    val t by remember(clock) { derivedStateOf { if (seen.value) clock.value else 0f } }
    Row(Modifier.fillMaxWidth().padding(top = 20.dp).watch(seen), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (figure) {
            Figure.BREATH -> {
                Panel("In: draw it up to the head") { body(); rise(t, Ember) }
                Panel("Out: let it run out at the feet") { body(); rise(1 - t, Dim) }
            }
            Figure.TEN -> Panel("The body sleeps. You stay awake.") {
                body(color = Line)
                val c = Offset(size.width / 2, size.height * (.02f + .085f * .96f)); val r = size.height * .072f
                drawCircle(Ember.copy(alpha = .25f), r * (1.15f + .2f * sin(2 * PI * t).toFloat()), c); drawCircle(Ember, r * .55f, c)
            }
            Figure.TWELVE -> Panel("Awareness spreads past the edges of the body.") {
                repeat(4) { val f = (t + it / 4f) % 1f; drawCircle(Ember.copy(alpha = .8f * (1 - f)), size.height * (.12f + .5f * f), center, style = Stroke(1.5.dp.toPx())) }
                body(.55f, color = Dim)
            }
            Figure.EXITS -> {
                val go = sin(PI * t).toFloat()
                Panel("Roll", 120) { body(.7f, color = Line); translate(size.width * .22f * go) { rotate(20f * go) { body(.7f, color = Ember) } } }
                Panel("Rise", 120) { body(.7f, color = Line); rotate(-24f * go, Offset(size.width / 2, size.height * .83f)) { body(.7f, color = Ember) } }
                Panel("Back away", 120) { body(.7f - .3f * go, color = Ember); if (go < .5f) body(.7f, color = Line) else body(.7f, .5f - .25f * go, Line) }
                Panel("Mist", 120) { body(.7f, color = Line); repeat(9) { val f = (t * 2 + it / 9f) % 1f; dot(Offset(size.width / 2 + size.width * .3f * f * sin(it * 2.4f), size.height * (.16f * (1 - f))), Ember.copy(alpha = 1 - f)) } }
                Panel("Float", 120) { body(.7f, color = Line); translate(0f, -size.height * .14f * go) { body(.7f, color = Ember) } }
            }
            Figure.BRIDGE -> {
                Panel("One triangle for each point, from the head down", 280) { side(.72f); triangles(t) }
                Panel("Then up through all of it, turning, until it widens", 280) { side(.72f); channel(t * 6 % 1f) }
            }
            Figure.WHIRLWIND -> Panel("It sweeps down around you, and into the ground.", 260) {
                val h = size.height; val c = size.width / 2
                translate(0f, h * .17f) { body(.55f) }
                repeat(12) {
                    val f = it / 11f; val rx = h * (.02f + .34f * (1 - f).pow(1.6f)); val y = h * (.05f + .9f * f)
                    drawOval(Dim.copy(alpha = .55f), Offset(c - rx, y - rx * .16f), Size(rx * 2, rx * .32f), style = Stroke(1.2.dp.toPx()))
                    val a = 2 * PI * (t * 3 + it * .13f); dot(Offset(c + rx * cos(a).toFloat(), y + rx * .16f * sin(a).toFloat()), Ember)
                }
            }
            Figure.BALLOON -> {
                Panel("First over the head and in at the feet") { body(.62f); for (s in listOf(-1f, 1f)) { ring(.30f, .47f); orbit(t, .30f * s, .47f) } }
                Panel("Then around you as well") { body(.62f); ring(.30f, .47f); for (y in listOf(-.22f, 0f, .22f)) { ring(.27f, .06f, y); orbit(t, .27f, .06f, y) } }
            }
            Figure.BAR -> Panel("One end with you, the other at the target. What is there flows back.") {
                val a = Offset(size.width * .2f, size.height * .4f); val b = Offset(size.width * .86f, size.height * .3f)
                body(.8f, .2f)
                drawLine(Ember.copy(alpha = .35f), a, b, 7.dp.toPx(), StrokeCap.Round)
                drawCircle(Bone, 15.dp.toPx(), b, style = Stroke(1.5.dp.toPx()))
                repeat(6) { val f = (t + it / 6f) % 1f; dot(b + (a - b) * f, Ember) }
            }
            Figure.MAP -> listOf("All" to Bone, "Blood" to Color(0xFFFF5A5A), "Nerves" to Color(0xFF6FA8FF), "Organs, glands" to Color(0xFFFFD75A), "Muscle, bone" to Color(0xFFFF9F45))
                .forEach { (name, c) -> Panel(name, 120) { body(color = c) } }
            Figure.CLOCK -> {
                Clock("Seen from behind: 3 on your right") { body(.5f) }
                Clock("Turned: 3 in front of you, 9 behind") { side(.5f) }
            }
            Figure.ANSWERS -> {
                Panel("An image", 120) {
                    val u = size.height * .3f; val a = center - Offset(u * 1.25f, u)
                    drawRect(Dim, a, Size(u * 2.5f, u * 2), style = Stroke(1.5.dp.toPx()))
                    drawCircle(Ember.copy(alpha = .5f + .5f * pulse(t)), u * .3f, center + Offset(u * .5f, -u * .35f))
                    drawLine(Bone, a + Offset(0f, u * 1.7f), center + Offset(-u * .3f, -u * .1f), 1.5.dp.toPx()); drawLine(Bone, center + Offset(-u * .3f, -u * .1f), a + Offset(u * 2.5f, u * 1.9f), 1.5.dp.toPx())
                }
                Panel("Words", 120) {
                    val u = size.height * .3f
                    listOf(1.25f, .8f, 1.05f).forEachIndexed { i, w ->
                        val y = center.y + (i - 1) * u * .65f; val x = center.x - u * 1.25f; val f = (t * 4 - i).coerceIn(0f, 1f)
                        drawLine(Line, Offset(x, y), Offset(x + u * 2 * w, y), 3.dp.toPx(), StrokeCap.Round)
                        if (f > 0) drawLine(Ember, Offset(x, y), Offset(x + u * 2 * w * f, y), 3.dp.toPx(), StrokeCap.Round)
                    }
                }
                Panel("Just knowing", 120) { body(.95f); glow(at(.95f, 0f, .3f), .07f + .03f * pulse(t)) }
            }
            Figure.RECEIVE -> Panel("You stay open. It comes to you.") {
                val head = at(.6f, 0f, .085f, .18f)
                repeat(16) { val f = (t + scatter(it)) % 1f; val from = Offset(size.width / 2 + size.height * 1.5f * (scatter(it + 50) - .5f), 0f); dot(from + (head - from) * f, Ember.copy(alpha = f)) }
                translate(0f, size.height * .18f) { body(.6f) }
            }
            Figure.COMPARE -> {
                Panel("A time you knew. Where is it?") { body(); glow(at(.96f, 0f, .42f), .08f) }
                Panel("A time you hoped. And this one?") { body(); val j = size.height * .012f; glow(at(.96f, 0f, .24f) + Offset(j * sin(t * 88f), j * cos(t * 63f)), .05f + .03f * pulse(t * 5 % 1f)) }
            }
            Figure.PICTURE -> Panel("Look at it, as if through a window. It is already so.") {
                val h = size.height; val x = size.width * .66f
                body(.75f, .22f, Dim)
                drawRect(Ember.copy(alpha = .10f + .06f * pulse(t)), Offset(x - h * .36f, h * .04f), Size(h * .72f, h * .92f)); drawRect(Dim, Offset(x - h * .36f, h * .04f), Size(h * .72f, h * .92f), style = Stroke(1.5.dp.toPx()))
                body(.75f, .66f, Ember)
            }
            Figure.STEP_IN -> Panel("Step inside, until there is only one of you.") {
                val f = (t * 1.5f).coerceAtMost(1f); val s = f * f * (3 - 2 * f)
                body(.9f, .68f, Ember)
                if (f < 1) body(.9f, .32f + .36f * s, Bone) else glow(Offset(size.width * .68f, size.height * .4f), .10f + .05f * pulse(t * 3 % 1f))
            }
            Figure.LET_GO -> Panel("Let it leave, past where you can see.") {
                body(.8f, .3f)
                val from = Offset(size.width * .3f, size.height * .36f); val f = t * t
                glow(from + (Offset(size.width, 0f) - from) * f, .07f * (1 - f) + .008f, 1 - f * .8f)
            }
            Figure.STILL -> Panel("No before and no after. Only now.") {
                val fade = .1f + .9f * (1 - pulse(t)); val r = size.height * .42f
                repeat(12) { val a = it * PI.toFloat() / 6; val o = Offset(sin(a), -cos(a)); drawLine(Ember.copy(alpha = fade), center + o * r, center + o * r * .88f, 2.dp.toPx(), StrokeCap.Round) }
                drawCircle(Dim.copy(alpha = fade * .6f), r * 1.08f, center, style = Stroke(1.2.dp.toPx()))
                body(.5f)
            }
            Figure.MOMENTS -> Panel("Every moment is here. You go to one.", 130) {
                val y = size.height * .5f; val r = size.height * .09f; val grow = pulse(t)
                repeat(9) { val x = size.width * (.06f + .11f * it); if (it == 6) glow(Offset(x, y), .12f + .14f * grow) else drawCircle(Dim.copy(alpha = 1 - .5f * grow), r, Offset(x, y), style = Stroke(1.5.dp.toPx())) }
            }
            Figure.EDGE -> Panel("This world ends here. Walk up to it.") {
                val h = size.height; val w = size.width; val x = w * .62f
                repeat(5) { val f = (t + it / 5f) % 1f; drawCircle(Ember.copy(alpha = .5f * (1 - f)), h * (.1f + .6f * f), Offset(w * .95f, h * .5f), style = Stroke(1.5.dp.toPx())) }
                drawLine(Dim, Offset(0f, h * .86f), Offset(x, h * .86f), 1.5.dp.toPx()); drawLine(Dim, Offset(x, h * .86f), Offset(x, h), 1.5.dp.toPx())
                translate(0f, h * .075f) { body(.62f, .12f + .42f * (t * 1.25f).coerceAtMost(1f)) }
            }
            Figure.CONTACT -> Panel("Ask who it is, and wait.") {
                body(.8f, .26f); body(.8f, .74f, Ember.copy(alpha = .3f + .6f * pulse(t)))
                repeat(5) { val f = (t + it / 5f) % 1f; dot(Offset(size.width * (.64f - .28f * f), size.height * (.3f - .06f * sin(PI * f).toFloat())), Ember) }
            }
            Figure.EXPAND -> Panel("The second body fills you, then grows past you.") {
                List(3) { (t + it / 3f) % 1f }.sortedDescending().forEach { f -> body(.55f + .43f * f, color = Ember.copy(alpha = .9f * (1 - f))) }
                body(.55f)
            }
            Figure.ROPE -> Panel("Climb with the other arms. The real ones stay still.") {
                val h = size.height; val x = center.x - h * .2f; val up = .24f * pulse(t)
                lying(.8f, Line); lying(.8f - up, Ember)
                drawLine(Bone, Offset(x, 0f), Offset(x, h * (.76f - up)), 2.dp.toPx())
                repeat(5) { dot(Offset(x, h * (.76f - up) * ((t * 2 + it / 5f) % 1f)), Ember) }
            }
            Figure.TURN -> Panel("It rolls over inside you. The physical one stays.") {
                body(.9f, color = Line)
                scale(cos(2 * PI * t).toFloat().let { if (abs(it) < .06f) .06f else it }, 1f) { outline(.9f, Ember) }
            }
            Figure.FLOAT -> Panel("Straight up, lighter than the air.") { lying(.76f, Line); lying(.76f - .52f * (1 - (1 - t) * (1 - t)), Ember.copy(alpha = if (t > .85f) (1 - t) / .15f else 1f)) }
            Figure.REPAIR -> Panel("Gather it in your hands. Send it where it is needed.") {
                val purple = Color(0xFFB48CFF); val to = at(.96f, .055f, .74f)
                body()
                for (s in listOf(-1f, 1f)) { val from = at(.96f, .18f * s, .53f); glow(from, .05f + .02f * pulse(t), color = purple); repeat(4) { val f = (t + it / 4f) % 1f; dot(from + (to - from) * f, purple) } }
                glow(to, .05f + .05f * t, color = purple)
            }
            Figure.GOLD -> Panel("Up the spine to the head, then out along every nerve.") { body(); glow(at(.96f, 0f, .47f), .06f, color = gold); lit(.96f, 0f, (t * 1.2f).coerceAtMost(1f), gold, .47f) }
            Figure.MIST -> Panel("What is old leaves as grey mist. The gold stays.") {
                repeat(26) {
                    val f = (t + scatter(it)) % 1f; val side = if (it % 2 == 0) 1 else -1; val from = at(.9f, .1f * side, .12f + .75f * scatter(it + 50))
                    drawCircle(Dim.copy(alpha = .6f * (1 - f)), (2 + 5 * f).dp.toPx(), from + Offset(side * size.height * (.2f + .3f * scatter(it + 90)) * f, -size.height * .14f * f))
                }
                body(.9f, color = gold); lit(.9f, 0f, 1f, gold, .47f)
            }
            Figure.LIGHT_IN -> Panel("In through the top of your head, until you are full.") {
                val head = at(.66f, 0f, 0f, .15f); val w = size.height * .035f
                drawLine(Bone.copy(alpha = .18f), Offset(head.x, 0f), head, w * 2); drawLine(Bone.copy(alpha = .35f), Offset(head.x, 0f), head, w)
                repeat(4) { dot(Offset(head.x, head.y * ((t * 3 + it / 4f) % 1f)), Bone) }
                translate(0f, size.height * .15f) { body(.66f, color = Dim); lit(.66f, 0f, (t * 1.2f).coerceAtMost(1f), Bone, .06f) }
            }
            Figure.EARTH -> Panel("It is not your light. You only let it through.", 250) {
                val h = size.height; val x = size.width / 2; val r = h * .7f; val c = Offset(x, h * 1.33f)
                drawLine(gold.copy(alpha = .3f), Offset(x, 0f), c, h * .03f)
                drawCircle(Night, r, c); drawCircle(gold.copy(alpha = .10f + .20f * pulse(t)), r, c); drawCircle(Color(0xFF6FA8FF), r, c, style = Stroke(1.5.dp.toPx()))
                translate(0f, -h * .105f) { body(.5f) }
                repeat(9) { dot(Offset(x, h * ((t + it / 9f) % 1f)), gold) }
            }
            Figure.BOX -> Panel("Put it in. Close the lid. Leave it there.", 170) {
                val h = size.height; val w = h * .31f; val l = center.x - w; val top = h * .68f; val shut = ((t - .6f) / .2f).coerceIn(0f, 1f)
                repeat(4) { i ->
                    val f = ((t - i * .1f) / .28f).coerceIn(0f, 1f); val x = l + w * (.4f + .4f * i)
                    if (f > 0 && f < 1) drawCircle(Ember.copy(alpha = if (f > .8f) (1 - f) / .2f else 1f), h * .045f, Offset(x + (center.x - x) * f, h * (.05f + .78f * f)))
                }
                drawRect(Night, Offset(l, top), Size(w * 2, h * .3f)); drawRect(Bone, Offset(l, top), Size(w * 2, h * .3f), style = Stroke(1.5.dp.toPx()))
                rotate(-75f * (1 - shut), Offset(l, top)) { drawRect(Night, Offset(l - h * .02f, top - h * .08f), Size(w * 2 + h * .04f, h * .08f)); drawRect(Bone, Offset(l - h * .02f, top - h * .08f), Size(w * 2 + h * .04f, h * .08f), style = Stroke(1.5.dp.toPx())) }
            }
            Figure.SLEEP -> Panel("One part at a time, from the feet up. You stay awake.") {
                val line = size.height * (1 - .88f * (t * 1.3f).coerceAtMost(1f))
                body()
                clipRect(top = line) { drawRect(Night); body(color = Line) }
                glow(at(.96f, 0f, .085f), .05f + .02f * pulse(t))
            }
            Figure.FOLLOW -> Panel("Something pulls. Go there, then stop and look.", 140) {
                fun way(f: Float) = Offset(size.width * (.06f + .82f * f), size.height * (.5f + .3f * sin(f * 7f)))
                repeat(40) { drawLine(Dim, way(it / 40f), way((it + .55f) / 40f), 1.5.dp.toPx()) }
                glow(way(1f), .10f + .06f * pulse(t)); drawCircle(Bone, 5.dp.toPx(), way((t * 1.3f).coerceAtMost(.96f)))
            }
            Figure.SEALED -> Panel("Colours, shapes, textures. Do not name it.", 150) {
                val h = size.height; val a = Offset(center.x - h * .42f, h * .25f); val s = Size(h * .84f, h * .55f)
                drawRect(Dim, a, s, style = Stroke(1.5.dp.toPx())); drawLine(Dim, a, center + Offset(0f, h * .08f), 1.5.dp.toPx()); drawLine(Dim, a + Offset(s.width, 0f), center + Offset(0f, h * .08f), 1.5.dp.toPx())
                fun show(i: Int) = pulse((t + i / 3f) % 1f)
                drawCircle(Ember.copy(alpha = show(0)), h * .11f, Offset(center.x - h * .85f, h * .5f))
                drawRect(Bone.copy(alpha = show(1)), Offset(center.x + h * .72f, h * .4f), Size(h * .2f, h * .2f), style = Stroke(2.dp.toPx()))
                fun wave(i: Int, n: Int) = Offset(center.x - h * .2f + n * h * .04f, h * (.06f + i * .05f) + h * .012f * sin(n * 1.6f))
                repeat(3) { i -> repeat(10) { k -> drawLine(Dim.copy(alpha = show(2)), wave(i, k), wave(i, k + 1), 1.5.dp.toPx()) } }
            }
            Figure.TAPE -> Panel("One tone for each ear, on tape.", 190) {
                val h = size.height; val w = h * .78f; val line = Stroke(1.5.dp.toPx())
                drawRoundRect(Bone, Offset(center.x - w, h * .06f), Size(w * 2, h * .88f), CornerRadius(h * .07f), style = line)
                drawRoundRect(Line, Offset(center.x - w * .8f, h * .2f), Size(w * 1.6f, h * .46f), CornerRadius(h * .05f), style = line)
                for ((side, colour) in listOf(-1 to Ember, 1 to Bone)) {
                    val c = Offset(center.x + side * w * .44f, h * .43f)
                    drawCircle(colour.copy(alpha = .35f), h * (if (side < 0) .2f - .04f * t else .15f + .04f * t), c, style = line)
                    drawCircle(colour, h * .1f, c, style = line)
                    repeat(3) { val a = 2 * PI * (t + it / 3f); val d = Offset(cos(a).toFloat(), sin(a).toFloat()); drawLine(colour, c + d * (h * .05f), c + d * (h * .1f), 2.dp.toPx(), StrokeCap.Round) }
                }
                for ((side, colour) in listOf(-1 to Ember, 1 to Bone)) repeat(9) {
                    val tall = h * (.02f + .05f * pulse(t * 2 + it * .17f + side * .1f)); val x = center.x + side * w * (.08f + .07f * it)
                    drawLine(colour, Offset(x, h * .8f - tall), Offset(x, h * .8f + tall), 2.dp.toPx(), StrokeCap.Round)
                }
            }
            Figure.EARS -> Panel("Two tones go in. Where they meet, a slow beat appears.", 250) {
                val h = size.height; val w = size.width; val c = Offset(center.x, h * .3f); val r = h * .2f
                // Waves per width differ far more than in the real tones, or the beat would not be visible.
                fun wave(from: Float, to: Float, y: Float, tall: (Float) -> Float, colour: Color) {
                    var last = Offset(from, y + tall(0f)); val n = 160
                    for (i in 1..n) { val f = i / n.toFloat(); val p = Offset(from + (to - from) * f, y + tall(f)); drawLine(colour, last, p, 1.6.dp.toPx(), StrokeCap.Round); last = p }
                }
                fun s(x: Float) = sin(2 * PI * x).toFloat()
                wave(0f, c.x - r * 1.1f, c.y, { h * .05f * s(it * 5 - t * 5) }, Ember)
                wave(w, c.x + r * 1.1f, c.y, { h * .05f * s(it * 6 - t * 6) }, Bone)
                glow(c, .06f + .03f * pulse(t * 3))
                drawCircle(Bone, r, c, style = Stroke(1.5.dp.toPx()))
                for (side in listOf(-1, 1)) {
                    val neck = Offset(c.x + side * r * .38f, c.y + r * 1.25f)
                    drawLine(Bone, Offset(neck.x, c.y + r * .92f), neck, 1.5.dp.toPx(), StrokeCap.Round)
                    drawLine(Bone, neck, Offset(c.x + side * r * 1.5f, c.y + r * 1.6f), 1.5.dp.toPx(), StrokeCap.Round)
                }
                drawCircle(Ember, h * .018f, Offset(c.x - r, c.y)); drawCircle(Bone, h * .018f, Offset(c.x + r, c.y))
                wave(0f, w, h * .8f, { h * .075f * (s(it * 21 - t * 7) + s(it * 24 - t * 10)) }, Ember)
            }
            Figure.LEVELS -> Panel("Each level is a little further out.", 250) {
                val h = size.height; val up = pulse(t) * 4
                lying(.8f, Dim)
                repeat(4) { i ->
                    val y = h * (.62f - .17f * i); val rx = h * (.24f + .12f * i); val near = (1 - abs(up - i - .5f)).coerceIn(0f, 1f)
                    drawOval(Ember.copy(alpha = .25f + .75f * near), Offset(center.x - rx, y - rx * .15f), Size(rx * 2, rx * .3f), style = Stroke((1.2f + near).dp.toPx()))
                }
                glow(Offset(center.x, h * (.74f - .155f * up)), .05f)
            }
            Figure.TRIP -> Panel("Down, across, and back up.", 190) {
                val h = size.height; val w = size.width
                fun path(f: Float): Offset {
                    val deep = when { f < .12f -> 0f; f < .36f -> pulse((f - .12f) / .48f); f < .74f -> 1f; f < .9f -> 1 - pulse((f - .74f) / .32f); else -> 0f }
                    return Offset(w * (.04f + .92f * f), h * (.2f + .6f * deep))
                }
                drawLine(Line, Offset(0f, h * .2f), Offset(w, h * .2f), 1.dp.toPx())
                for (i in 0 until 100) { val f = i / 100f; drawLine(if (f < t) Ember else Dim.copy(alpha = .5f), path(f), path(f + .01f), 2.dp.toPx(), StrokeCap.Round) }
                repeat(5) { i -> val p = path(.42f + .07f * i); val on = ((t - .42f - .07f * i) / .05f).coerceIn(0f, 1f); drawLine(Bone.copy(alpha = on), p - Offset(0f, h * .07f), p - Offset(0f, h * (.1f + .12f * scatter(i + 1))), 2.dp.toPx(), StrokeCap.Round) }
                glow(path(t), .06f)
            }
            Figure.STAR -> Panel("A hand's width above your head.") {
                translate(0f, size.height * .1f) { body(.76f) }
                val c = at(.76f, 0f, -.08f, .1f); glow(c, .05f + .035f * pulse(t), color = Bone)
                repeat(4) { val f = (t + it / 4f) % 1f; dot(c + Offset(0f, size.height * .09f * f), Bone.copy(alpha = 1 - f)) }
            }
            Figure.TRIANGLES -> Panel("Out in front, down, in at one point, and back up. Then the next.", 280) { side(.72f); triangles(t) }
            Figure.CHANNEL -> Panel("Up through all of it, turning, until it widens.", 280) { side(.72f); channel(t) }
        }
    }
}

@Composable
private fun RowScope.Panel(label: String, height: Int = 210, draw: DrawScope.() -> Unit) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(Modifier.fillMaxWidth().height(height.dp).clipToBounds()) { draw() }
    Text(label, Modifier.padding(top = 8.dp), style = Small, color = Dim, textAlign = TextAlign.Center)
}

@Composable
private fun RowScope.Clock(label: String, draw: DrawScope.() -> Unit) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f).clearAndSetSemantics {}) {
        Canvas(Modifier.fillMaxSize()) { drawCircle(Dim, size.minDimension * .36f, style = Stroke(1.2.dp.toPx())); draw() }
        Text("12", Modifier.align(Alignment.TopCenter), color = Ember); Text("6", Modifier.align(Alignment.BottomCenter), color = Ember)
        Text("3", Modifier.align(Alignment.CenterEnd), color = Ember); Text("9", Modifier.align(Alignment.CenterStart), color = Ember)
    }
    Text(label, Modifier.padding(top = 8.dp), style = Small, color = Dim, textAlign = TextAlign.Center)
}

private val gold = Color(0xFFFFC94D)
/** 0 to 1 and back as [t] goes from 0 to 1. */
private fun pulse(t: Float) = (.5 - .5 * cos(2 * PI * t)).toFloat()

/** 0 to 1, different for each [i] but always the same one. */
private fun scatter(i: Int) = (sin(i * 12.9898) * 43758.5453).let { (it - floor(it)).toFloat() }

/** A point on a [body] of this [scale], in the body's own measures. [down] is how far the body was moved. */
private fun DrawScope.at(scale: Float, x: Float, y: Float, down: Float = 0f) = Offset(size.width / 2 + x * scale * size.height, size.height * ((1 - scale) / 2 + y * scale + down))
private fun DrawScope.glow(c: Offset, r: Float, alpha: Float = 1f, color: Color = Ember) {
    drawCircle(color.copy(alpha = .25f * alpha), size.height * r * 1.6f, c); drawCircle(color.copy(alpha = alpha), size.height * r * .6f, c)
}

/** A thin figure without a filled inside, to lay over another. */
private fun DrawScope.outline(scale: Float, color: Color) {
    val w = 1.8.dp.toPx(); drawCircle(color, size.height * scale * .075f, at(scale, 0f, .085f), style = Stroke(w))
    nerves.flatten().forEach { (a, b) -> drawLine(color, at(scale, a.x, a.y), at(scale, b.x, b.y), w, StrokeCap.Round) }
}

/** On its back, head to the left, at height [y]. */
private fun DrawScope.lying(y: Float, color: Color) = translate(0f, size.height * (y - .5f)) { rotate(-90f) { body(.9f, color = color) } }

private fun line(x1: Float, y1: Float, x2: Float, y2: Float) = Offset(x1, y1) to Offset(x2, y2)
/** The spine, then arms and legs in two steps each. */
private val nerves = listOf(
    listOf(line(0f, .16f, 0f, .47f)),
    listOf(line(0f, .2f, -.09f, .23f), line(0f, .2f, .09f, .23f)), listOf(line(-.09f, .23f, -.18f, .52f), line(.09f, .23f, .18f, .52f)),
    listOf(line(0f, .47f, -.045f, .5f), line(0f, .47f, .045f, .5f)), listOf(line(-.045f, .5f, -.09f, .95f), line(.045f, .5f, .09f, .95f)))

/** Light running through a body: between the head and the base of the spine, starting at height [from], then into the limbs. */
private fun DrawScope.lit(scale: Float, down: Float, f: Float, color: Color, from: Float) {
    val to = if (from > .3f) .06f else .47f; val w = 2.5.dp.toPx()
    fun part(a: Offset, b: Offset, g: Float) { if (g > 0) { val p = at(scale, a.x, a.y, down); drawLine(color, p, p + (at(scale, b.x, b.y, down) - p) * g.coerceAtMost(1f), w, StrokeCap.Round) } }
    part(Offset(0f, from), Offset(0f, to), f / .4f)
    nerves.drop(1).forEachIndexed { i, l -> val start = listOf(.4f, .45f, .6f, .65f)[i]; val long = if (i % 2 == 0) .05f else if (i == 1) .25f else .35f; l.forEach { (a, b) -> part(a, b, (f - start) / long) } }
}

private fun DrawScope.dot(at: Offset, color: Color) = drawCircle(color, 2.6.dp.toPx(), at)

/** Limbs as thick round lines: once in [color], then slightly thinner in the background colour, which leaves the outline. */
private fun DrawScope.limbs(scale: Float, x: Float, color: Color, head: Offset, lines: List<Triple<Offset, Offset, Float>>) {
    val h = size.height * scale; val origin = Offset(size.width * x, (size.height - h) / 2)
    fun at(o: Offset) = origin + o * h
    for ((c, grow) in listOf(color to 1.5.dp.toPx(), Night to 0f)) {
        drawCircle(c, h * .075f + grow, at(head))
        lines.forEach { (a, b, w) -> drawLine(c, at(a), at(b), h * w + grow * 2, StrokeCap.Round) }
    }
}

private fun DrawScope.body(scale: Float = .96f, x: Float = .5f, color: Color = Bone) = limbs(scale, x, color, Offset(0f, .085f), listOf(
    Triple(Offset(0f, .15f), Offset(0f, .26f), .06f), Triple(Offset(0f, .27f), Offset(0f, .47f), .16f),
    Triple(Offset(-.09f, .23f), Offset(-.18f, .52f), .05f), Triple(Offset(.09f, .23f), Offset(.18f, .52f), .05f),
    Triple(Offset(-.045f, .5f), Offset(-.09f, .95f), .07f), Triple(Offset(.045f, .5f), Offset(.09f, .95f), .07f)))

/** From the side, facing right. */
private fun DrawScope.side(scale: Float) = limbs(scale, .5f, Bone, Offset(0f, .085f), listOf(
    Triple(Offset(.07f, .09f), Offset(.095f, .1f), .02f), Triple(Offset(0f, .15f), Offset(0f, .26f), .06f), Triple(Offset(0f, .27f), Offset(0f, .5f), .12f),
    Triple(Offset(0f, .5f), Offset(0f, .95f), .08f), Triple(Offset(0f, .95f), Offset(.07f, .96f), .04f)))

/** Dots from the feet up both legs to the head as [t] goes from 0 to 1. */
private fun DrawScope.rise(t: Float, color: Color) {
    val h = size.height * .96f; val top = (size.height - h) / 2
    for (s in listOf(-1f, 1f)) repeat(7) {
        val f = (t + it / 7f) % 1f; val y = .97f - f * .9f
        val x = s * if (y > .5f) .045f + (y - .5f) * .1f else .03f * (y / .5f)
        dot(Offset(size.width / 2 + x * h, top + y * h), color)
    }
}

/** Star, head, throat, heart, solar plexus, sacrum, base of the spine, knees, soles, lower star: heights for [side] at scale .72. */
private val points = listOf(.07f, .2f, .262f, .34f, .406f, .464f, .507f, .658f, .853f, .94f)
private val rainbow = listOf(0xFFFF5A5A, 0xFFFF9F45, 0xFFFFD75A, 0xFF6FD08C, 0xFF6FA8FF, 0xFFB48CFF).map(::Color)

private fun DrawScope.star(y: Float) { val c = Offset(size.width / 2, size.height * y); drawCircle(Bone.copy(alpha = .25f), 9.dp.toPx(), c); drawCircle(Bone, 4.dp.toPx(), c) }

/** The star's path out, in at one point and back up. [t] runs through all nine. */
private fun DrawScope.triangles(t: Float) {
    val h = size.height; val x = size.width / 2; val top = Offset(x, h * points[0])
    val now = (t * 9).toInt().coerceAtMost(8); val f = t * 9 - now
    for (i in 0..8) {
        val out = Offset(x + h * .24f, h * points[i + 1]); val at = Offset(x, h * points[i + 1]); val on = i == now
        val c = if (on) Ember else Line; val w = (if (on) 1.8f else 1f).dp.toPx()
        drawLine(c, top, out, w); drawLine(c, out, at, w)
        if (i <= now) drawLine(Ember.copy(alpha = .7f), top, if (on && f < .99f && i > 0) Offset(x, h * points[i]) else if (on) top else at, 2.dp.toPx())
        dot(at, if (i < now || on && f > .6f) Ember else Dim)
    }
    val out = Offset(x + h * .24f, h * points[now + 1]); val at = Offset(x, h * points[now + 1])
    star(points[0]); star(points[9])
    drawCircle(Ember, 4.5.dp.toPx(), when { f < .4f -> top + (out - top) * (f / .4f); f < .6f -> out + (at - out) * ((f - .4f) / .2f); else -> at + (top - at) * ((f - .6f) / .4f) })
}

/** The finished channel, with the star climbing it as [t] goes from 0 to 1. */
private fun DrawScope.channel(t: Float) {
    val h = size.height; val x = size.width / 2; val w = 1.7.dp.toPx(); val y0 = h * points[0]; val y1 = h * points[9]
    rainbow.forEachIndexed { i, c -> val dx = (i - 2.5f) * w; drawLine(c, Offset(x + dx, y0), Offset(x + dx, y1), w) }
    star(points[0]); star(points[9])
    val y = y1 + (y0 - y1) * t
    repeat(14) { val b = it / 14f; dot(Offset(x + 11.dp.toPx() * sin(2 * PI * (t * 5 - b * .9f)).toFloat(), (y + h * .11f * b).coerceAtMost(y1)), Ember.copy(alpha = 1 - b)) }
}

private fun DrawScope.ring(rx: Float, ry: Float, y: Float = 0f) {
    val h = size.height
    drawOval(Line, Offset(size.width / 2 - rx * h, h * (.5f + y - ry)), Size(rx * h * 2, ry * h * 2), style = Stroke(1.2.dp.toPx()))
}

/** Down the outside from the top. A negative [rx] goes down the left. */
private fun DrawScope.orbit(t: Float, rx: Float, ry: Float, y: Float = 0f) {
    // A flat ring is a full turn around the body. A tall one is only the outer side, from head to feet.
    val turn = if (abs(rx) > ry) 2 * PI else PI
    repeat(6) { val a = ((t + it / 6f) % 1f) * turn; dot(Offset(size.width / 2 + rx * size.height * sin(a).toFloat(), size.height * (.5f + y - ry * cos(a).toFloat())), Ember) }
}

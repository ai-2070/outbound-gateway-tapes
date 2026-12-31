package app.outbound.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.outbound.*
import kotlin.math.*

@Composable
fun TermsPage(onBack: () -> Unit, open: (String) -> Unit) = Page("Terms and tools", onBack) {
    Text("What each thing is, how to do it, and which tape or journey teaches it. These are Monroe's ideas, explained as he meant them. Whether they do more than guide your attention is for you to find out.")
    Terms.groups.forEach { (title, terms) ->
        Text(title, Modifier.padding(top = 30.dp, bottom = 2.dp), style = Title, color = Ember)
        terms.forEach { t ->
            Column(Modifier.fillMaxWidth().clickable { open(t.id) }.padding(vertical = 13.dp)) { Text(t.name); Text(t.use, style = Small, color = Dim) }
            HorizontalDivider(color = Line)
        }
    }
}

@Composable
fun TermPage(t: Term, shelf: Shelf?, onBack: () -> Unit, tape: (String) -> Unit, journey: (String) -> Unit) = Page(t.name, onBack) {
    Text(t.use, color = Ember)
    Text(t.what, Modifier.padding(top = 10.dp))
    HowTo(t, shelf)
    t.daily?.let { Text("In daily life", Modifier.padding(top = 22.dp, bottom = 4.dp), style = Title); Text(it) }
    t.note?.let { Text("Good to know", Modifier.padding(top = 22.dp, bottom = 4.dp), style = Title); Text(it) }
    if (t.tapes.isNotEmpty()) {
        Text("On the tapes", Modifier.padding(top = 26.dp), style = Title)
        t.tapes.mapNotNull { Tapes[it] }.forEach { x ->
            Link(x.title, listOfNotNull("Wave ${Tapes.roman[x.wave - 1]}, tape ${x.number}", x.level).joinToString(", ")) { tape(x.id) }
        }
    }
    if (t.journeys.isNotEmpty()) {
        Text("Journeys in this app", Modifier.padding(top = 26.dp), style = Title)
        t.journeys.mapNotNull { id -> Programs.all.find { it.id == id } }.forEach { p -> Link(p.title, p.summary) { journey(p.id) } }
    }
}

/** The drawing, the steps, and the workbook's own pages if the user has that PDF. */
@Composable
fun HowTo(t: Term, shelf: Shelf?) {
    t.figure?.let { Drawing(it) }
    Text("How to do it", Modifier.padding(top = 22.dp), style = Title)
    t.steps.forEachIndexed { i, s ->
        Row(Modifier.padding(top = 10.dp)) { Text("${i + 1}", Modifier.width(26.dp), color = Ember); Text(s, Modifier.weight(1f)) }
    }
    val workbook = shelf?.documents?.find { "workbook" in it.name.lowercase() } ?: return
    if (t.pages.isEmpty()) return
    val context = LocalContext.current
    val count by produceState<Int?>(null, workbook.uri) { value = pageCount(context, workbook.uri) }
    // Another edition would have these pages elsewhere.
    if (count != Terms.WORKBOOK_PAGES) return
    var shown by rememberSaveable(t.id) { mutableStateOf(false) }
    Quiet(if (shown) "Hide the workbook" else "Show it in your workbook", Modifier.offset(x = (-12).dp).padding(top = 8.dp), color = Ember) { shown = !shown }
    if (shown) t.pages.forEach { ManualImage(workbook.uri, it, true) }
}

@Composable
fun Link(title: String, detail: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp)) { Text(title); Text(detail, style = Small, color = Dim) }
    HorizontalDivider(color = Line)
}

@Composable
private fun Drawing(figure: Figure) {
    val t by rememberInfiniteTransition("flow").animateFloat(0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)), "flow")
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (figure) {
            Figure.BREATH -> {
                Panel("In: draw it up to the head") { body(); rise(t, Ember) }
                Panel("Out: let it run out at the feet") { body(); rise(1 - t, Dim) }
            }
            Figure.TEN -> Panel("The body sleeps. You stay awake.") {
                body(color = Line)
                val c = Offset(size.width / 2, size.height * (.02f + .085f * .96f)); val r = size.height * .072f
                drawCircle(Ember.copy(alpha = .25f), r * (1.5f + .25f * sin(2 * PI * t).toFloat()), c); drawCircle(Ember, r * .55f, c)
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
        }
    }
}

@Composable
private fun RowScope.Panel(label: String, height: Int = 210, draw: DrawScope.() -> Unit) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(Modifier.fillMaxWidth().height(height.dp)) { draw() }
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

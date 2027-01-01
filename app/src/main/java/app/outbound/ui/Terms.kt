package app.outbound.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.outbound.*

@Composable
fun TermsPage(onBack: () -> Unit, open: (String) -> Unit) = Page("Gateway terms and tools", onBack) {
    Text("What each thing is, how to do it, and which tape or journey teaches it. These are Monroe's ideas, explained as he meant them. Whether they do more than guide your attention is for you to find out.")
    Terms.groups.forEach { (title, terms) ->
        Text(title, Modifier.padding(top = 30.dp, bottom = 2.dp), style = Title, color = Ember)
        terms.forEach { t ->
            Link(t.name, t.use) { open(t.id) }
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

@Composable
fun BridgePage(onBack: () -> Unit, term: (String) -> Unit, journey: (String) -> Unit) = Page("Rainbow Bridge", onBack) {
    val context = LocalContext.current
    @Composable fun part(title: String) = Text(title, Modifier.padding(top = 34.dp), style = Title, color = Ember)
    @Composable fun texts(list: List<Pair<String, String>>) = list.forEach { (name, text) -> Text(name, Modifier.padding(top = 16.dp, bottom = 4.dp), style = Title); Text(text) }

    texts(Bridge.intro)
    part("Do it")
    listOf(Programs.rainbow, Programs.dailyBridge).forEach { p -> Link(p.title, p.summary) { journey(p.id) } }
    HowTo(Bridge.build, null)
    Text("Then the whirlwind", Modifier.padding(top = 26.dp), style = Title)
    HowTo(Bridge.whirlwind, null)
    Bridge.whirlwind.daily?.let { Text(it, Modifier.padding(top = 14.dp)) }
    part("How long it takes"); texts(Bridge.plan)
    part("What you get"); texts(Bridge.gains)
    part("How it connects")
    Text("It is not part of Gateway, but nearly every piece has a partner there. Tap one to read about it.", Modifier.padding(top = 4.dp))
    Bridge.links.forEach { (name, to) -> Link(name, to.first) { term(to.second) } }
    Text("In other traditions", Modifier.padding(top = 20.dp, bottom = 4.dp), style = Title); Text(Bridge.ELSEWHERE)
    part("Questions"); Fold(Bridge.questions)
    part("Words you will meet"); Fold(Bridge.terms)
    Spacer(Modifier.height(28.dp))
    Outlined("Read the original at soul1.org", Modifier.fillMaxWidth()) { browse(context, "https://soul1.org/site-map") }
    Text("Opens in your browser. It has the original texts, pictures and videos, which belong to their authors.", Modifier.padding(top = 6.dp), style = Small, color = Dim)
}

/** Titles that open to their text when tapped. */
@Composable
private fun Fold(list: List<Pair<String, String>>) = list.forEach { (title, text) ->
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Close" else "Open") { open = !open }.padding(vertical = 13.dp)) {
        val turn by animateFloatAsState(if (open) 90f else 0f, settle(), label = "fold")
        Row(verticalAlignment = Alignment.CenterVertically) { Text(title, Modifier.weight(1f)); Chevron(color = Ember, modifier = Modifier.padding(start = 14.dp).rotate(turn)) }
        Unfold(open) { Text(text, Modifier.padding(top = 6.dp, end = 20.dp), color = Dim) }
    }
    HorizontalDivider(color = Line)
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
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title); Text(detail, style = Small, color = Dim) }
        Chevron(modifier = Modifier.padding(start = 14.dp, end = 2.dp))
    }
    HorizontalDivider(color = Line)
}

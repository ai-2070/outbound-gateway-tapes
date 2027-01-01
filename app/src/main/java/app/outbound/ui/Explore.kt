package app.outbound.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.outbound.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun Explore(data: Data, basics: () -> Unit, settings: () -> Unit, bridge: () -> Unit, open: (String) -> Unit) = Box(Modifier.fillMaxSize()) {
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
    Box(Modifier.fillMaxWidth().height(270.dp)) {
        Rings(Layer(196f, 204f), Modifier.fillMaxSize(), opens = true)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Night)))
        Text("Where to?", Modifier.align(Alignment.BottomStart).padding(horizontal = 22.dp, vertical = 8.dp), style = Display.copy(fontSize = 46.sp, lineHeight = 50.sp))
    }
    Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Outlined("Read the basics", Modifier.weight(1f), basics)
            Outlined("Settings, about", Modifier.weight(1f), settings)
        }
        Programs.groups.forEachIndexed { i, g ->
            Text(g.title, Modifier.padding(top = if (i == 0) 14.dp else 34.dp), style = Title, color = Ember)
            Text(g.note, Modifier.padding(top = 2.dp, bottom = 4.dp), style = Small, color = Dim)
            if (Programs.rainbow in g.programs) Outlined("What it is, and how to do it", Modifier.fillMaxWidth().padding(top = 8.dp), bridge)
            g.programs.forEach { p -> ProgramRow(if (data.prepare && Programs.canPrepare(p)) Programs.prepared(p) else p) { open(p.id) } }
        }
        Text("Play", Modifier.padding(top = 34.dp), style = Title, color = Ember)
        Text("A guessing game with real odds. Describe a hidden picture, then find it among four.", Modifier.padding(top = 2.dp, bottom = 4.dp), style = Small, color = Dim)
        ProgramRow(Programs.target) { open(Programs.target.id) }
        if (data.programs.isNotEmpty()) {
            Text("Your own journeys", Modifier.padding(top = 34.dp, bottom = 4.dp), style = Title, color = Ember)
            data.programs.forEach { ProgramRow(it) { open(it.id) } }
        }
    }
    }
    // The rings may run under the clock. Text may not.
    val past by remember { derivedStateOf { scroll.value > 0 } }
    if (past) Box(Modifier.fillMaxWidth().background(Night).statusBarsPadding())
}

@Composable
fun Basics(onBack: () -> Unit, terms: () -> Unit, bridge: () -> Unit, story: () -> Unit) = Page("The basics", onBack) {
    Outlined("Gateway terms and tools", Modifier.fillMaxWidth(), terms)
    Spacer(Modifier.height(10.dp))
    Outlined("The Rainbow Bridge", Modifier.fillMaxWidth(), bridge)
    Spacer(Modifier.height(10.dp))
    Outlined("The story of Gateway, the Army and the CIA", Modifier.fillMaxWidth(), story)
    Notes.basics.forEach { (title, text) ->
        Text(title, Modifier.padding(top = 14.dp, bottom = 4.dp), style = Title); Text(text)
    }
    Text("The levels", Modifier.padding(top = 26.dp), style = Title)
    Text("Monroe numbered them. The numbers are only labels.", style = Small, color = Dim)
    Focus.entries.filter { it != Focus.AWAKE }.forEach {
        Text("${it.label}: ${it.meaning.lowercase()}", Modifier.padding(top = 10.dp), color = Ember); Text(it.signs, style = Small, color = Dim)
    }
}

@Composable
fun StoryPage(onBack: () -> Unit) = Page("The Gateway story", onBack) {
    val context = LocalContext.current
    Story.parts.forEach { (title, text) ->
        Text(title, Modifier.padding(top = 18.dp, bottom = 4.dp), style = Title); Text(text)
    }
    Text("Read the report yourself", Modifier.padding(top = 26.dp, bottom = 4.dp), style = Title)
    Text("It is 29 pages, scanned from paper. The button opens the CIA's website in your browser. If you have the PDF, put it in your tapes folder and it appears under Documents in the Tapes tab.")
    Spacer(Modifier.height(14.dp))
    Outlined("Open the report in the browser", Modifier.fillMaxWidth()) {
        browse(context, Story.REPORT)
    }
}

fun browse(context: android.content.Context, url: String) =
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (_: ActivityNotFoundException) { Toast.makeText(context, "No browser found.", Toast.LENGTH_LONG).show() }

@Composable
fun ProgramRow(p: Program, onClick: () -> Unit) = Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
    Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.Top) {
        LevelMark(Programs.deepest(p), Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(p.title, style = Title)
            Text(p.summary.ifEmpty { "${p.stages.size} " + if (p.stages.size == 1) "stage" else "stages" }, color = Dim, style = Small)
        }
        Column(Modifier.padding(top = 4.dp), horizontalAlignment = Alignment.End) {
            Text(if (p.holdLast) "open" else "${(p.seconds / 60f).roundToInt()} min", color = Dim, style = Small)
            Programs.deepest(p)?.let { Text(it.label, color = Ember, style = Small) }
        }
    }
    HorizontalDivider(color = Line)
}

@Composable
fun rememberHeadphones(): Boolean {
    val audio = LocalContext.current.getSystemService(AudioManager::class.java)
    fun check() = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
        it.type in setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_HEARING_AID)
    }
    val on by produceState(check()) { while (true) { delay(1000); value = check() } }
    return on
}

/** Every beat (difference between the ears) in each stage across the whole program. */
@Composable
fun Shape(p: Program, modifier: Modifier = Modifier) = Canvas(modifier) {
    val top = p.stages.maxOf { s -> s.layers.maxOf { it.beat } }.coerceAtLeast(8f) * 1.15f
    val total = p.seconds.coerceAtLeast(1).toFloat()
    var x = 0f
    p.stages.forEachIndexed { i, s ->
        val w = s.seconds / total * size.width
        if (i > 0) drawLine(Line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        s.layers.forEach { l ->
            val y = size.height * (1 - l.beat / top)
            drawLine(Ember, Offset(x + 2.dp.toPx(), y), Offset(x + w - 2.dp.toPx(), y), (1f + l.gain * 2).dp.toPx())
        }
        x += w
    }
}

private val delays = listOf("Now" to 0, "30 min" to 1800, "4½ h" to 16200, "6 h" to 21600)

@Composable
fun StartDelay(wait: Int, set: (Int) -> Unit) = Column {
    Text("Start", style = Small, color = Dim)
    Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        delays.forEach { (name, s) -> Choice(name, wait == s) { set(s) } }
    }
    Unfold(wait > 0) { Text("Silent until then. Plug the phone in and leave the app running.", Modifier.padding(top = 8.dp), style = Small, color = Dim) }
}

@Composable
fun Prepare(plain: Program, onBack: () -> Unit, onEdit: (() -> Unit)?, term: (String) -> Unit, bridge: () -> Unit, game: @Composable () -> Unit, start: (Program, String, Int, Boolean, Int?, Int?) -> Unit) = Page(plain.title, onBack) {
    var ask by rememberSaveable { mutableStateOf("") }
    var wait by rememberSaveable { mutableIntStateOf(0) }
    var blind by rememberSaveable { mutableStateOf(false) }
    var before by rememberSaveable { mutableIntStateOf(5) }
    var months by rememberSaveable { mutableIntStateOf(1) }
    val headphones = rememberHeadphones()
    val data by Store.data.collectAsState()
    val canPrepare = Programs.canPrepare(plain)
    // Someone who starts hours later is meant to be asleep by then.
    val preparing = canPrepare && data.prepare && wait == 0
    val p = if (preparing) Programs.prepared(plain) else plain
    val guide = JourneyGuides[p]
    val builtIn = Programs.all.any { it.id == p.id }
    val levels = p.stages.mapNotNull(Programs::focus).distinct().filter { it != Focus.AWAKE }.sorted()
    var sample by remember { mutableStateOf<Player?>(null) }
    fun hush() { sample?.synth?.stop(); sample = null }
    DisposableEffect(Unit) { onDispose { sample?.synth?.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hush() }
    @Composable fun heading(text: String) = Text(text, Modifier.padding(top = 26.dp, bottom = 4.dp), style = Title)

    Text((listOf("${(p.seconds + 30) / 60} min") + levels.map { it.label }).joinToString(", "), color = Ember)
    if (guide != null) {
        Text(guide.aim, Modifier.padding(top = 8.dp))
        Text("First time? Read how it goes, further down, before you begin.", Modifier.padding(top = 8.dp), style = Small, color = Dim)
    }
    Spacer(Modifier.height(20.dp))

    p.ask?.let { Field(ask, { v -> ask = v }, it, lines = 2); Spacer(Modifier.height(18.dp)) }
    if (p.pattern) {
        Text("Check it in", style = Small, color = Dim)
        Row(Modifier.padding(top = 6.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1 month" to 1, "3 months" to 3, "1 year" to 12).forEach { (n, m) -> Choice(n, months == m) { months = m } }
        }
    }
    p.rate?.let { Rating("$it Right now, 0 to 10", before, { v -> before = v }); Spacer(Modifier.height(14.dp)) }
    if (!p.sealedTarget && p.id != "walk") { StartDelay(wait) { wait = it }; Spacer(Modifier.height(14.dp)) }
    if (canPrepare && wait == 0) {
        Toggle("Prepare first", "The box, the hum, your reason and a count to 10. ${((Programs.prepared(plain).seconds - plain.seconds) / 60f).roundToInt()} minutes longer.", data.prepare) { v -> Store.update { it.copy(prepare = v) } }
        Spacer(Modifier.height(10.dp))
    }
    if (builtIn) {
        SoundChoice(data.sound) { n -> Store.update { it.copy(sound = n) }; sample?.synth?.edit(Programs.sample(p, n).stages[0]) }
        if (Session.running.collectAsState().value == null)
            Quiet(if (sample == null) "Listen" else "Stop listening", Modifier.offset(x = (-12).dp), color = Ember) {
                if (sample == null) sample = Player(Synth(Player.RATE, Programs.sample(p, data.sound))) else hush()
            }
        Unfold(sample != null) { Mix(voice = false) }
    }
    Spacer(Modifier.height(10.dp))
    Unfold(!headphones && !data.mono) { Text("Connect headphones. Without them both ears hear both tones and there is no beat.", Modifier.padding(bottom = 12.dp), color = Ember) }
    val missing = p.pattern && ask.isBlank()
    Unfold(missing) { Text("Fill in your line above first.", Modifier.padding(bottom = 12.dp), color = Ember) }
    Primary(if (headphones || data.mono) "Begin" else "Begin without headphones", Modifier.fillMaxWidth(), !missing) { hush(); start(p, ask, wait, blind, if (p.rate != null) before else null, if (p.pattern) months else null) }

    if (p.sealedTarget) game()
    if (p.brief.isNotEmpty()) { heading("Good to know"); Text(p.brief) }
    if (guide != null) { heading("What it can be like"); Text(guide.like) }

    Text("How it goes", Modifier.padding(top = 34.dp), style = Title, color = Ember)
    Shape(p, Modifier.fillMaxWidth().padding(top = 10.dp).height(72.dp))
    Text("The beats in each step, from start to finish. Higher lines are faster.", Modifier.padding(top = 6.dp), style = Small, color = Dim)
    val explained = p.stages.any { Notes.of(p, it) != null }
    p.stages.forEachIndexed { i, s ->
        val note = Notes.of(p, s)
        val gap by animateDpAsState(if (note != null && data.explain) 26.dp else 10.dp, settle(), label = "gap")
        Row(Modifier.fillMaxWidth().padding(top = gap)) {
            Text("${i + 1}", Modifier.width(26.dp), color = Ember)
            Column(Modifier.weight(1f)) {
                Text(s.title)
                Text(listOfNotNull(Programs.focus(s)?.label, "${beats(s.layers)} Hz").joinToString(", "), style = Small, color = Dim)
            }
            Text(clock(s.seconds), style = Small, color = Dim)
        }
        Unfold(note != null && data.explain) {
            JourneyGuides.figure(p, s)?.let { Drawing(it) }
            Text(note.orEmpty(), Modifier.padding(top = 10.dp))
        }
    }
    if (explained) Quiet(if (data.explain) "Show only the list" else "Explain each step", Modifier.offset(x = (-12).dp).padding(top = 8.dp), color = Ember) { Store.update { it.copy(explain = !it.explain) } }

    if (levels.isNotEmpty()) {
        heading("How to know you are there")
        levels.forEach {
            Text("${it.label}: ${it.meaning.lowercase()}", Modifier.padding(top = 8.dp), color = Ember)
            Text(it.signs, style = Small, color = Dim)
        }
        Text("The sound and the voice take you through them in order. There is no test to pass.", Modifier.padding(top = 10.dp), style = Small, color = Dim)
    }
    val terms = JourneyGuides.terms(p) + if (preparing) Terms.ready else emptyList(); val fromBridge = p.id == "rainbow" || p.id == "bridgeday"
    if (terms.isNotEmpty() || fromBridge) {
        heading("What it uses")
        if (fromBridge) Link("Rainbow Bridge", "What it is, how long it takes and what it is for", bridge)
        terms.forEach { t -> Link(t.name, t.use) { term(t.id) } }
    }

    heading("More options")
    Toggle("Blind test", "Half the time, secretly play the same tone in both ears. Shows whether the beat itself does anything for you.", blind) { blind = it }
    if (onEdit != null) Quiet(if (builtIn) "Copy to Lab and change it" else "Edit in Lab", Modifier.fillMaxWidth(), onClick = onEdit)
}

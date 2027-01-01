package app.outbound

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import app.outbound.ui.*
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(Night.toArgb()))
        setContent { OutboundTheme { App() } }
    }
}

private val tabs = listOf("Explore", "Tapes", "Lab", "Journal")

@Composable
private fun App() {
    val context = LocalContext.current
    val data by Store.data.collectAsState()
    val running by Session.running.collectAsState()
    val shelf by Shelves.state.collectAsState()
    LaunchedEffect(Unit) { data.tapesFolder?.let { if (Shelves.state.value == null) Shelves.scan(context, it) } }
    val ended by Session.ended.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    /** "kind:id" of the page over the tab, or null. */
    var route by rememberSaveable { mutableStateOf<String?>(null) }
    /** The pages under [route], for Back. */
    var trail by rememberSaveable { mutableStateOf(listOf<String>()) }
    /** Keeps the scroll position of pages in [trail] and of the tabs. */
    val pages = rememberSaveableStateHolder()
    fun follow(to: String) { trail = trail + listOfNotNull(route); route = to }
    fun leave() { (trail + listOfNotNull(route)).forEach(pages::removeState); trail = emptyList(); route = null }
    var hidden by rememberSaveable { mutableStateOf(false) }

    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun start(p: Program, intent: String, delay: Int, blind: Boolean, before: Int?, months: Int? = null) {
        if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        hidden = false; leave()
        Session.start(context, p, intent, delay, blind, before, months)
    }
    LaunchedEffect(ended) { ended?.let { leave(); route = "entry:$it"; Session.ended.value = null } }

    if (!data.introSeen) return Intro { route = it }
    running?.let { if (!hidden) return SessionScreen(it) { hidden = true } }

    fun quick() { val e = Entry(kind = Kind.SESSION, title = "Quick trial", trial = Pictures.newTrial()); Store.add(e); follow("entry:${e.id}") }
    fun program(id: String) = data.programs.find { it.id == id } ?: Programs.all.find { it.id == id }
    val back = { route?.let(pages::removeState); route = trail.lastOrNull(); trail = trail.dropLast(1) }
    BackHandler(route != null, back)

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            val id = route?.substringAfter(':').orEmpty()
            pages.SaveableStateProvider(route ?: "tab$tab") {
                when (route?.substringBefore(':')) {
                    "prep" -> program(id)?.let { p ->
                        Prepare(p, back, if (p.sealedTarget) null else ({
                            val own = data.programs.any { it.id == p.id }
                            val copy = if (own) p else p.copy(id = UUID.randomUUID().toString(), title = "${p.title} (mine)")
                            if (!own) Store.save(copy)
                            route = "edit:${copy.id}"
                        }), { follow("term:$it") }, { follow("bridge:") }, { SealedGame(data, ::quick) { follow("entry:$it") } }) { run, q, d, b, r, m ->
                            val own = data.programs.any { it.id == p.id }
                            start(if (own) run else run.copy(stages = run.stages.map { it.copy(sound = data.sound) }), q, d, b, r, m)
                        }
                    }
                    "basics" -> Basics(back, { follow("terms:") }, { follow("bridge:") }) { follow("story:") }
                    "terms" -> TermsPage(back) { follow("term:$it") }
                    "term" -> Terms[id]?.let { t -> TermPage(t, shelf, back, { follow("tape:$it") }) { follow("prep:$it") } }
                    "bridge" -> BridgePage(back, { follow("term:$it") }) { follow("prep:$it") }
                    "story" -> StoryPage(back)
                    "settings" -> Settings(data, back) { follow("backup:") }
                    "backup" -> BackupPage(data, back)
                    "tape" -> TapePage(id, shelf, back, { follow("manual:$it") }, { follow("term:$it") }) { p, q, d -> start(p, q, d, false, null) }
                    "manual" -> ManualPage(id.toInt(), shelf, back)
                    "doc" -> shelf?.documents?.find { it.uri == id }?.let { DocumentPage(it.name, it.uri, true, back) }
                    "edit" -> program(id)?.let { p -> Editor(p, back) { route = "prep:$id" } }
                    "new" -> NewEntry(Kind.valueOf(id), back) { route = "entry:$it" }
                    "symbols" -> SymbolsPage(data, back) { follow("symbol:$it") }
                    "symbol" -> SymbolPage(id, data, back) { follow("entry:$it") }
                    "results" -> Results(data, back) { follow("prep:target") }
                    "entry" -> data.entries.find { it.id == id }?.let { EntryScreen(it, data, back) { s -> follow("symbol:$s") } }
                    else -> when (tab) {
                        0 -> Explore(data, { route = "basics:" }, { route = "settings:" }, { route = "bridge:" }) { route = "prep:$it" }
                        1 -> TapesTab(data, shelf, { route = "doc:$it" }) { route = "tape:$it" }
                        2 -> Lab(data) { route = "edit:$it" }
                        else -> Journal(data, { route = "entry:$it" }, { route = "backup:" }, { route = "symbols:" }, { route = "results:" }) { route = "new:${it.name}" }
                    }
                }
            }
        }
        running?.let { r ->
            Row(Modifier.fillMaxWidth().background(Ember).clickable { hidden = false }.padding(horizontal = 22.dp, vertical = 14.dp)) {
                Text(r.program.title, Modifier.weight(1f), color = Night); Text(if (r.delay > 0) "in ${clock(r.delay)}" else if (r.paused) "Paused" else r.program.stages[r.stage].title, color = Night)
            }
        }
        if (route?.startsWith("edit") != true) {
            HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth().navigationBarsPadding()) {
                tabs.forEachIndexed { i, name ->
                    Box(Modifier.weight(1f).height(58.dp).clickable(role = Role.Tab) { leave(); tab = i }, contentAlignment = Alignment.Center) {
                        Text(name, style = Small, color = if (tab == i) Ember else Dim)
                    }
                }
            }
        }
    }
}

/** Shown once. Whoever skips still sees the last page, because of the warning on it. */
@Composable
private fun Intro(go: (String?) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(step > 0) { step-- }
    fun done(to: String?) { go(to); Store.update { it.copy(introSeen = true) } }
    key(step) {
        Page(null) {
            @Composable fun title(text: String) { Text(text, Modifier.padding(top = 20.dp, bottom = 14.dp), style = Display) }
            when (step) {
                0 -> {
                    Rings(Layer(196f, 204f), Modifier.fillMaxWidth().height(230.dp))
                    title("Go and look.")
                    Text("Each ear gets its own tone. The difference between them is a beat that exists only in your brain. The journeys use it as a way in, then give you something to do there.")
                }
                1 -> {
                    title("Where you go")
                    Text("Robert Monroe gave these states numbers. The first two are where nearly everything happens.")
                    Drawing(Figure.TEN)
                    Text("Focus 10: mind awake, body asleep", Modifier.padding(top = 10.dp), color = Ember)
                    Drawing(Figure.TWELVE)
                    Text("Focus 12: wider than your body", Modifier.padding(top = 10.dp), color = Ember)
                    Text("You do not have to know how. Two journeys teach you, step by step.", Modifier.padding(top = 14.dp))
                }
                2 -> {
                    title("What you do there")
                    Text("You ask, explore or change something, and say out loud what comes.")
                    Drawing(Figure.ANSWERS)
                    Text("It is often faint at first, and can feel made up. Say it anyway. The Journal keeps it, shows what comes back, and helps you find out what holds up.", Modifier.padding(top = 20.dp))
                }
                else -> {
                    title("Before you start")
                    Text("Put on headphones, lie down or lean back, and choose a time when nobody needs you.")
                    Text("Your journal is private. The app cannot go online, and nothing you write or record is sent to us or analysed.", Modifier.padding(top = 14.dp))
                    Text(SAFETY, Modifier.padding(top = 22.dp, bottom = 22.dp))
                    Primary("Start with First look, 5 min", Modifier.fillMaxWidth()) { done("prep:first") }
                    Spacer(Modifier.height(10.dp))
                    Outlined("Look around on my own", Modifier.fillMaxWidth()) { done(null) }
                }
            }
            if (step < 3) {
                Spacer(Modifier.height(26.dp))
                Primary("Continue", Modifier.fillMaxWidth()) { step++ }
                Quiet("Skip", Modifier.fillMaxWidth(), color = Dim) { step = 3 }
            }
        }
    }
}

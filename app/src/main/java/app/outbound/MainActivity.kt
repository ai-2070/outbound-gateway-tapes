package app.outbound

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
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
        // Not again when the phone only rebuilds the screen.
        if (savedInstanceState == null) Shared.from(intent)?.let { Shared.incoming.value = it }
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(Night.toArgb()))
        setContent { OutboundTheme { App() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Shared.from(intent)?.let { Shared.incoming.value = it }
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
    fun start(p: Program, intent: String, delay: Int, blind: Boolean, before: Int?, months: Int? = null, from: Int = 0) {
        if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        hidden = false; leave()
        Session.start(context, p, intent, delay, blind, before, months, from)
    }
    LaunchedEffect(ended) { ended?.let { leave(); route = "entry:$it"; Session.ended.value = null } }

    fun quick() { val e = Entry(kind = Kind.SESSION, title = "Quick trial", trial = Pictures.newTrial()); Store.add(e); follow("entry:${e.id}") }
    fun program(id: String) = data.programs.find { it.id == id } ?: Programs.all.find { it.id == id }
    val back = { route?.let(pages::removeState); route = trail.lastOrNull(); trail = trail.dropLast(1) }

    // Kept while its screen fades out.
    val last = remember { mutableStateOf(running) }
    running?.let { last.value = it }
    val layer = when { !data.introSeen -> INTRO; running != null && !hidden -> SESSION; else -> PAGES }
    BackHandler(layer == PAGES && route != null, back)
    OpenShared { leave(); tab = 2; route = "edit:$it" }

    AnimatedContent(layer, Modifier.fillMaxSize(), { if (targetState == SESSION) fadeIn(tween(700, 90)) togetherWith fadeOut(tween(110)) else fadeIn(tween(320, 60)) togetherWith fadeOut(tween(160)) }, label = "layer") { shown ->
    when (shown) {
    INTRO -> Intro { route = it }
    SESSION -> (running ?: last.value)?.let { SessionScreen(it, running != null) { hidden = true } }
    else -> Column(Modifier.fillMaxSize()) {
        AnimatedContent(Place(route, tab, if (route == null) 0 else trail.size + 1), Modifier.weight(1f), {
            val from = initialState; val to = targetState
            if (to.depth == from.depth) swap() else slide(to.depth > from.depth)
        }, contentKey = { it.key }, label = "page") { at ->
            val id = at.route?.substringAfter(':').orEmpty()
            pages.SaveableStateProvider(at.key) {
                when (at.route?.substringBefore(':')) {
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
                    "tape" -> TapePage(id, shelf, back, { follow("manual:$it") }, { follow("get:") }, { follow("term:$it") }) { p, q, d, from -> start(p, q, d, false, null, from = from) }
                    "get" -> GetTapes(back, { follow("terms:") }, { follow("story:") }) { follow("prep:$it") }
                    "manual" -> ManualPage(id.toInt(), shelf, back)
                    "doc" -> shelf?.documents?.find { it.uri == id }?.let { DocumentPage(it.name, it.uri, true, back) }
                    "edit" -> program(id)?.let { p -> Editor(p, back) { route = "prep:$id" } }
                    "new" -> NewEntry(Kind.valueOf(id), back) { route = "entry:$it" }
                    "symbols" -> SymbolsPage(data, back) { follow("symbol:$it") }
                    "symbol" -> SymbolPage(id, data, back) { follow("entry:$it") }
                    "results" -> Results(data, back) { follow("prep:target") }
                    "entry" -> data.entries.find { it.id == id }?.let { EntryScreen(it, data, back) { s -> follow("symbol:$s") } }
                    else -> when (at.tab) {
                        0 -> Explore(data, { route = "basics:" }, { route = "settings:" }, { route = "bridge:" }) { route = "prep:$it" }
                        1 -> TapesTab(data, shelf, { route = "get:" }, { route = "doc:$it" }) { route = "tape:$it" }
                        2 -> Lab(data) { route = "edit:$it" }
                        else -> Journal(data, { route = "entry:$it" }, { route = "backup:" }, { route = "symbols:" }, { route = "results:" }) { route = "new:${it.name}" }
                    }
                }
            }
        }
        AnimatedVisibility(running != null, enter = expandVertically(settle()) + fadeIn(), exit = shrinkVertically(settle()) + fadeOut()) {
            (running ?: last.value)?.let { r ->
                Row(Modifier.fillMaxWidth().background(Ember).clickable { hidden = false }.padding(horizontal = 22.dp, vertical = 14.dp)) {
                    Text(r.program.title, Modifier.weight(1f), color = Night); Text(if (r.delay > 0) "in ${clock(r.delay)}" else if (r.paused) "Paused" else r.program.stages[r.stage].title, color = Night)
                }
            }
        }
        AnimatedVisibility(route?.startsWith("edit") != true, enter = expandVertically(settle()), exit = shrinkVertically(settle())) {
            TabBar(tabs, tab) { leave(); tab = it }
        }
    }
    }
    }
}

private const val INTRO = 0
private const val SESSION = 1
private const val PAGES = 2

/** Where the user is. [depth] tells whether a move goes deeper or back. */
private data class Place(val route: String?, val tab: Int, val depth: Int) { val key get() = route ?: "tab$tab" }

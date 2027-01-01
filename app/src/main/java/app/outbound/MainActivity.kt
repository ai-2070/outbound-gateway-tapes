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

private val tabs = listOf("Explore", "Tapes", "Lab", "Tests", "Journal")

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

    if (!data.introSeen) return Intro()
    running?.let { if (!hidden) return SessionScreen(it) { hidden = true } }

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
                        }), { follow("term:$it") }, { follow("bridge:") }) { q, d, b, r, m ->
                            val own = data.programs.any { it.id == p.id }
                            start(if (own) p else p.copy(stages = p.stages.map { it.copy(sound = data.sound) }), q, d, b, r, m)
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
                    "new" -> NewEntry(Kind.valueOf(id), back)
                    "entry" -> data.entries.find { it.id == id }?.let { EntryScreen(it, back) }
                    else -> when (tab) {
                        0 -> Explore(data, { route = "basics:" }, { route = "settings:" }, { route = "bridge:" }) { route = "prep:$it" }
                        1 -> TapesTab(data, shelf, { route = "doc:$it" }) { route = "tape:$it" }
                        2 -> Lab(data) { route = "edit:$it" }
                        3 -> Tests(data, { route = "prep:target" }, {
                            val e = Entry(kind = Kind.SESSION, title = "Quick trial", trial = Pictures.newTrial()); Store.add(e); route = "entry:${e.id}"
                        }) { route = "entry:$it" }
                        else -> Journal(data, { route = "entry:$it" }, { route = "backup:" }) { route = "new:${it.name}" }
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

@Composable
private fun Intro() = Page(null) {
    Rings(Layer(196f, 204f), Modifier.fillMaxWidth().height(230.dp))
    Text("Go and look.", style = Display)
    Spacer(Modifier.height(14.dp))
    Text("Each ear gets its own tone. The difference between them is a beat that exists only in your brain. The journeys use it as a way in, then give you something to do there.")
    Spacer(Modifier.height(14.dp))
    Text("Speak what you receive. Test it. Keep what holds up.")
    Spacer(Modifier.height(14.dp))
    Text("Your journal is private. The app cannot go online, and nothing you write or record is sent to us or analysed.")
    Spacer(Modifier.height(22.dp))
    Text(SAFETY, style = Small, color = Dim)
    Spacer(Modifier.height(22.dp))
    Primary("Continue", Modifier.fillMaxWidth()) { Store.update { it.copy(introSeen = true) } }
}

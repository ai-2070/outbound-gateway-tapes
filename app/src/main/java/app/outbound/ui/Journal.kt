package app.outbound.ui

import android.content.Intent
import android.media.MediaPlayer
import android.text.format.DateUtils
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Log
import androidx.compose.animation.core.tween
import app.outbound.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

fun day(t: Long): String = DateFormat.getDateInstance(DateFormat.LONG).format(Date(t))
fun date(t: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(t))

@Composable
fun Journal(data: Data, open: (String) -> Unit, backup: () -> Unit, symbols: () -> Unit, results: () -> Unit, new: (Kind) -> Unit) {
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf<Kind?>(null) }
    val shown = remember(data.entries, query, kind) {
        data.entries.filter { e -> (kind == null || e.kind == kind) && (query.isBlank() || (listOf(e.title, e.text, e.intent) + e.symbols.map { it.name }).any { it.contains(query.trim(), true) }) }
            .sortedByDescending { it.time }
    }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().imePadding(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 32.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Journal", Modifier.weight(1f), style = Display)
                Quiet("Back up", color = Dim, onClick = backup)
            }
            if (data.entries.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (data.entries.any { it.symbols.isNotEmpty() }) Outlined("Your symbols", Modifier.weight(1f), symbols)
                Outlined("What holds up", Modifier.weight(1f), results)
            }
            val ready = data.entries.filter { it.ready(System.currentTimeMillis()) }
            if (ready.isNotEmpty()) {
                Text("Time to check. Did it happen?", Modifier.padding(top = 14.dp), style = Small, color = Dim)
                ready.forEach { e -> Quiet("“${e.intent}”", Modifier.offset(x = (-12).dp), color = Ember) { open(e.id) } }
            }
            Text("Log", Modifier.padding(top = 14.dp), style = Small, color = Dim)
            FlowRow(Modifier.padding(top = 6.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Kind.SYNC, Kind.PREDICTION, Kind.DREAM).forEach { k -> Choice("+ ${k.label}", false) { new(k) } }
                Choice("+ Past session", false) { new(Kind.SESSION) }
            }
            if (data.entries.isNotEmpty()) {
                Field(query, { query = it }, "Search for a word, name or number")
                Row(Modifier.padding(vertical = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("All", kind == null) { kind = null }
                    Kind.entries.forEach { k -> Choice(k.label, kind == k) { kind = k } }
                }
            } else Text("Sessions land here on their own. Add coincidences and dreams the moment they happen, then search for what repeats.", color = Dim)
        }
        items(shown, key = { it.id }) { e ->
            Column(Modifier.animateItem(tween(220), settle(), tween(120)).fillMaxWidth().clickable { open(e.id) }.padding(top = 14.dp)) {
                Text(e.title.ifBlank { e.kind.label }, style = Title)
                Text("${e.kind.label}, ${DateUtils.getRelativeTimeSpanString(e.time)}" + when (e.outcome) { Outcome.OPEN -> if (e.due != null) ", check on ${day(e.due)}" else ", waiting"; Outcome.HIT -> ", came true"; Outcome.MISS -> ", did not happen"; null -> "" }, style = Small, color = Dim)
                val body = e.text.ifBlank { e.intent }
                if (body.isNotBlank()) Text(body, Modifier.padding(top = 4.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                HorizontalDivider(Modifier.padding(top = 14.dp), color = Line)
            }
        }
        if (shown.isEmpty() && data.entries.isNotEmpty()) item { Text("Nothing matches.", Modifier.padding(top = 16.dp), color = Dim) }
    }
}

@Composable
fun BackupPage(data: Data, onBack: () -> Unit) = Page("Back up", onBack) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    fun run(failed: String, work: () -> String) {
        busy = true; result = null
        scope.launch {
            result = try { withContext(Dispatchers.IO) { work() } } catch (e: Exception) { Log.e("Backup", "Failed", e); failed }
            busy = false
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) run("The backup could not be saved. Try another folder.") {
            val d = Store.data.value
            Backup.write(d, Store.captures, checkNotNull(context.contentResolver.openOutputStream(uri, "wt")))
            "Saved ${count(d.entries.size, "entry", "entries")}, ${count(d.entries.sumOf { it.captures.size }, "recording", "recordings")} and ${count(d.programs.size, "Lab journey", "Lab journeys")}."
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run("That file could not be read as an Outbound backup. Your journal was not changed.") {
            val other = Backup.read(checkNotNull(context.contentResolver.openInputStream(uri)), Store.captures)
            val old = Store.data.value
            Store.update { Backup.merge(it, other) }
            val entries = Store.data.value.entries.size - old.entries.size
            val journeys = Store.data.value.programs.size - old.programs.size
            val added = listOfNotNull(count(entries, "entry", "entries").takeIf { entries > 0 }, count(journeys, "Lab journey", "Lab journeys").takeIf { journeys > 0 })
            if (added.isEmpty()) "Nothing new in that backup. Everything in it is already here." else "Added ${added.joinToString(" and ")}."
        }
    }
    Text("Your journal is kept on this phone. Uninstalling the app erases it, so keep a copy somewhere else.")
    Spacer(Modifier.height(18.dp))
    Primary("Save a backup", Modifier.fillMaxWidth(), !busy && (data.entries.isNotEmpty() || data.programs.isNotEmpty())) {
        save.launch("outbound-${java.time.LocalDate.now()}.zip")
    }
    Text("One file with your entries, voice recordings and Lab journeys. It is not encrypted, so anyone who has it can read it.", Modifier.padding(top = 8.dp), style = Small, color = Dim)
    Spacer(Modifier.height(18.dp))
    Quiet("Restore from a backup", Modifier.offset(x = (-12).dp), !busy, Ember) { load.launch(arrayOf("application/zip", "application/octet-stream")) }
    Text("Adds what is missing. Nothing on this phone is replaced or deleted.", style = Small, color = Dim)
    if (data.entries.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Quiet("Share as text", Modifier.offset(x = (-12).dp), !busy, Ember) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, export(data))
            context.startActivity(Intent.createChooser(send, "Share journal"))
        }
        Text("Readable anywhere, but it cannot be restored and has no recordings.", style = Small, color = Dim)
    }
    if (busy) Text("Working. Keep this page open.", Modifier.padding(top = 22.dp), color = Dim)
    result?.let { Text(it, Modifier.padding(top = 22.dp), color = Ember) }
}

private fun count(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

private fun export(d: Data) = d.entries.sortedBy { it.time }.joinToString("\n\n") { e ->
    buildList {
        add("${date(e.time)}${if (e.remembered) ", from memory" else ""}  ${e.kind.label}: ${e.title}")
        if (e.intent.isNotBlank()) add((if (e.due != null) "Pattern: " else "Asked: ") + e.intent)
        e.due?.let { add("Check on: ${day(it)}") }
        if (e.text.isNotBlank()) add(e.text)
        if (e.symbols.isNotEmpty()) add("Symbols: " + e.symbols.joinToString(", ") { s -> s.name + (s.came?.let { " (${it.label.lowercase()})" } ?: "") })
        e.depth?.let { add("Depth: $it/10") }
        if (e.before != null) add("${e.rate} Before ${e.before}, after ${e.after ?: "not rated"}")
        e.outcome?.let { add("Outcome: ${it.name.lowercase()}") }
        e.trial?.pick?.let { p -> add("Picture: ${Pictures[e.trial.target].name}. Picked: ${Pictures[p].name}") }
        if (e.captures.isNotEmpty()) add("${e.captures.size} voice recordings, in the app")
    }.joinToString("\n")
}

@Composable
fun NewEntry(kind: Kind, onBack: () -> Unit, saved: (String) -> Unit) = Page(if (kind == Kind.SESSION) "Past session" else kind.label, onBack) {
    val past = kind == Kind.SESSION
    var asked by remember { mutableStateOf("") }
    /** Null means now. */
    var on by remember { mutableStateOf<LocalDate?>(null) }
    var picking by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    Text(when (kind) {
        Kind.PREDICTION -> "Be specific enough that a stranger could say whether it happened. The wording locks when you save."
        Kind.SYNC -> "What lined up with what? Include what you were thinking or doing just before."
        Kind.SESSION -> "Something that came to you before you had this app, or with a tape or another method. It is marked as written from memory."
        else -> "Write it before you move around. Fragments are fine."
    }, color = Dim)
    Spacer(Modifier.height(14.dp))
    if (past) { Field(asked, { asked = it }, "What you asked, if anything"); Spacer(Modifier.height(10.dp)) }
    Field(title, { title = it }, when (kind) { Kind.PREDICTION -> "What will happen, and by when"; Kind.SESSION -> "How you did it, such as Wave I or on my own"; else -> "Title" })
    Spacer(Modifier.height(10.dp))
    Field(text, { text = it }, if (past) "What came" else "Details", lines = 6)
    if (kind != Kind.PREDICTION) {
        Text(if (past) "When was it? A rough date is fine." else "When", Modifier.padding(top = 16.dp), style = Small, color = Dim)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!past) Choice("Now", on == null) { on = null }
            Choice(on?.let { day(noon(it)) } ?: if (past) "Pick a date" else "Earlier", on != null) { picking = true }
        }
    }
    if (picking) PastDate({ picking = false }) { on = it }
    Spacer(Modifier.height(16.dp))
    Primary(if (kind == Kind.PREDICTION) "Lock it in" else "Save", Modifier.fillMaxWidth(), (title.isNotBlank() || text.isNotBlank()) && (!past || on != null)) {
        val e = Entry(kind = kind, title = title.trim(), text = text.trim(), intent = asked.trim(), outcome = if (kind == Kind.PREDICTION) Outcome.OPEN else null,
            time = on?.let(::noon) ?: System.currentTimeMillis(), remembered = on != null)
        Store.add(e)
        // The next page is where symbols are added.
        if (kind == Kind.PREDICTION) onBack() else saved(e.id)
    }
}

private fun noon(d: LocalDate) = d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDate(close: () -> Unit, pick: (LocalDate) -> Unit) {
    // The picker counts in UTC days.
    val today = remember { LocalDate.now().toEpochDay() * 86_400_000L }
    val state = rememberDatePickerState(selectableDates = remember { object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today } })
    DatePickerDialog(close, { Quiet("Choose", enabled = state.selectedDateMillis != null, color = Ember) { state.selectedDateMillis?.let { pick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }; close() } },
        dismissButton = { Quiet("Cancel", onClick = close) }) { DatePicker(state) }
}

/** Both the debrief right after a session and the place to reread any entry. */
@Composable
fun EntryScreen(e: Entry, data: Data, onBack: () -> Unit, symbol: (String) -> Unit) = Page(e.title.ifBlank { e.kind.label }, onBack) {
    var deleting by remember { mutableStateOf(false) }
    fun set(change: (Entry) -> Entry) = Store.edit(e.id, change)
    val t = e.trial

    Text((if (e.remembered) "${day(e.time)}, from memory" else date(e.time)) + if (e.seconds > 0) ", ${clock(e.seconds)}" else "", color = Dim, style = Small)
    if (e.intent.isNotBlank()) Text("“${e.intent}”", Modifier.padding(top = 10.dp), style = Title)
    Spacer(Modifier.height(16.dp))

    if (e.captures.isNotEmpty()) { Captures(e.captures); Spacer(Modifier.height(16.dp)) }

    val fixed = t?.locked == true || e.kind == Kind.PREDICTION
    if (fixed) { if (e.text.isNotBlank()) Text(e.text) }
    else {
        var text by remember(e.id) { mutableStateOf(e.text) }
        Field(text, { v -> text = v; set { it.copy(text = v) } }, when { t != null -> "Colours, shapes, textures"; e.kind == Kind.SESSION -> "What came through?"; else -> "Details" }, lines = 5)
    }

    // Trials and predictions keep their own score, and nothing else should colour it.
    if (t == null && e.kind != Kind.PREDICTION) SymbolPicker(e, remember(data.entries) { symbolStories(data.entries) }, symbol)

    if (t != null) {
        Spacer(Modifier.height(16.dp))
        if (!t.locked) {
            Text("Once you lock your description you cannot change it. Then you see the four pictures.", color = Dim, style = Small)
            Spacer(Modifier.height(10.dp))
            Primary("Lock it and show the pictures", Modifier.fillMaxWidth(), e.text.isNotBlank() || e.captures.isNotEmpty()) { set { it.copy(trial = t.copy(locked = true)) } }
        } else TrialPick(t) { pick -> set { it.copy(trial = t.copy(pick = pick)) } }
    }

    if (e.rate != null && e.before != null) {
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Line)
        var after by remember(e.id) { mutableIntStateOf(e.after ?: e.before) }
        // Once a blind session is revealed, a new rating would no longer be blind.
        if (e.sham == null || e.depth == null) {
            Rating("${e.rate} Now, 0 to 10", after, { after = it }) { set { it.copy(after = after) } }
            // Without this, "no change" would never be recorded and the averages would flatter the journey.
            if (e.after == null) Quiet("Save, even if nothing changed", Modifier.offset(x = (-12).dp), color = Ember) { set { it.copy(after = after) } }
        }
        Text("Before: ${e.before}" + (e.after?.let { ". After: $it." } ?: "."), color = Dim)
        val past = Store.data.collectAsState().value.entries.filter { it.title == e.title && it.before != null && it.after != null }
        if (past.size > 1) Text("Across ${past.size} sessions: ${"%.1f".format(past.map { it.before!! }.average())} before, ${"%.1f".format(past.map { it.after!! }.average())} after.", color = Dim)
    }

    if (e.kind == Kind.SESSION && !e.remembered && (t == null || e.sham != null)) {
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Line)
        if (e.sham != null && e.depth != null) {
            Text("Depth ${e.depth} of 10")
            Text(if (e.sham) "There was no beat this time. Both ears heard the same tone." else "The beat was real this time.", Modifier.padding(top = 4.dp), color = Ember)
        } else {
            var depth by remember(e.id) { mutableIntStateOf(e.depth ?: 0) }
            Rating("How far from ordinary did you go?", depth, { depth = it }) { if (e.sham == null) set { it.copy(depth = depth) } }
            if (e.sham != null) Primary("Save rating and reveal the sound", Modifier.fillMaxWidth()) { set { it.copy(depth = depth) } }
        }
    }

    if (e.outcome != null) {
        Spacer(Modifier.height(18.dp))
        Text(if (e.due != null) "Check on ${day(e.due)}. Did it happen?" else "What happened?", style = Small, color = Dim)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Waiting" to Outcome.OPEN, "Came true" to Outcome.HIT, "Did not" to Outcome.MISS).forEach { (n, o) -> Choice(n, e.outcome == o) { set { it.copy(outcome = o) } } }
        }
    }
    Spacer(Modifier.height(24.dp))
    Quiet("Delete entry", Modifier.offset(x = (-12).dp), color = Dim) { deleting = true }
    if (deleting) Confirm("Delete this entry?", "Its recordings are deleted too." + if (t?.pick != null) " Removing trials after seeing the result makes your score meaningless." else "", "Delete", { onBack(); Store.delete(e.id) }, { deleting = false })
}

@Composable
private fun Captures(list: List<Capture>) {
    var playing by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun stop() { player?.release(); player = null; playing = null }
    DisposableEffect(Unit) { onDispose { player?.release() } }
    list.forEach { c ->
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) {
            val same = playing == c.file
            stop()
            if (!same) try {
                player = MediaPlayer().apply { setDataSource(File(Store.captures, c.file).path); setOnCompletionListener { stop() }; prepare(); start() }
                playing = c.file
            } catch (_: java.io.IOException) { stop() }
        }, verticalAlignment = Alignment.CenterVertically) {
            Text(if (playing == c.file) "Stop" else "Play", Modifier.width(52.dp), color = Ember)
            Text(c.stage, Modifier.weight(1f)); Text("at ${clock(c.at)}, ${c.seconds}s", style = Small, color = Dim)
        }
    }
}

@Composable
private fun TrialPick(t: Trial, choose: (String) -> Unit) {
    Text(when { t.pick == null -> "Which one was sealed?"; t.hit -> "Hit. It was the ${Pictures[t.target].name.lowercase()}."; else -> "Miss. It was the ${Pictures[t.target].name.lowercase()}." }, style = Title)
    if (t.pick == null) Text("Match it against what you described, not what you like. One choice, no undo.", style = Small, color = Dim)
    Spacer(Modifier.height(12.dp))
    t.options.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { id ->
                val p = Pictures[id]
                val edge = when { t.pick == null -> Color.Transparent; id == t.target -> Ember; id == t.pick -> Bone; else -> Color.Transparent }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(p.colour)).border(2.dp, edge, RoundedCornerShape(14.dp))
                    .clickable(t.pick == null) { choose(id) }.padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.glyph, fontSize = 64.sp, lineHeight = 78.sp)
                    Text(if (t.pick != null && id == t.pick && id != t.target) "${p.name}, your pick" else if (t.pick != null && id == t.target) "${p.name}, sealed" else p.name, style = Small)
                }
            }
        }
    }
}

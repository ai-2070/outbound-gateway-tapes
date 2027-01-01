package app.outbound.ui

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.platform.LocalContext
import app.outbound.*
import java.util.UUID
import kotlin.math.*

private const val LOW = Shared.LOW
private const val HIGH = Shared.HIGH

@Composable
fun Lab(data: Data, open: (String) -> Unit) = Page("Lab") {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) Shared.incoming.value = it }
    Text("Set each ear yourself. Chain stages so the sound changes on a timer, then stops or holds.", color = Dim)
    Spacer(Modifier.height(18.dp))
    Primary("New journey", Modifier.fillMaxWidth()) {
        val p = Programs.blank(UUID.randomUUID().toString()); Store.save(p); open(p.id)
    }
    Spacer(Modifier.height(10.dp))
    Outlined("Open a shared journey", Modifier.fillMaxWidth()) { pick.launch(arrayOf("*/*")) }
    if (data.programs.isNotEmpty()) Text("Your own journeys", Modifier.padding(top = 28.dp), style = Title, color = Ember)
    else Text("What you build is kept here. You can share a journey with anyone who has the app, and open theirs.", Modifier.padding(top = 18.dp), style = Small, color = Dim)
    data.programs.forEach { ProgramRow(it) { open(it.id) } }
}

@Composable
fun Editor(p: Program, onBack: () -> Unit, onRun: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val i = index.coerceAtMost(p.stages.lastIndex)
    val stage = p.stages[i]
    var preview by remember { mutableStateOf<Player?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val sessionOn = Session.running.collectAsState().value != null

    fun silence() { preview?.synth?.stop(); preview = null }
    val context = LocalContext.current
    fun setStage(s: Stage) { Store.save(p.copy(stages = p.stages.toMutableList().also { it[i] = s })); preview?.synth?.edit(s) }
    fun setLayer(k: Int, l: Layer) = setStage(stage.copy(layers = stage.layers.toMutableList().also { it[k] = l }))
    fun select(n: Int, list: List<Stage> = p.stages) { index = n; preview?.synth?.edit(list[n]) }

    DisposableEffect(Unit) { onDispose { preview?.synth?.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { silence() }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Page(null, onBack) {
                Field(p.title, { Store.save(p.copy(title = it)) }, "Name")
                Spacer(Modifier.height(14.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.stages.forEachIndexed { n, s -> Choice("${s.title.ifBlank { "Stage ${n + 1}" }}  ${clock(s.seconds)}", n == i) { select(n) } }
                    Choice("Add stage", false) {
                        val list = p.stages + stage.copy(title = "Stage ${p.stages.size + 1}", cues = emptyList())
                        Store.save(p.copy(stages = list)); select(list.lastIndex, list)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Rings(stage.layers.first(), Modifier.fillMaxWidth().height(130.dp), moving = preview != null)

                stage.layers.forEachIndexed { k, l ->
                    if (k > 0) HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Line)
                    LayerEditor(if (stage.layers.size > 1) "Tone pair ${k + 1}" else null, l, { setLayer(k, it) },
                        if (stage.layers.size > 1) ({ setStage(stage.copy(layers = stage.layers.filterIndexed { n, _ -> n != k })) }) else null)
                }
                if (stage.layers.size < Synth.MAX_LAYERS) Quiet("Add another tone pair", Modifier.offset(x = (-12).dp)) {
                    val last = stage.layers.last()
                    setStage(stage.copy(layers = stage.layers + Layer(min(last.left * 2, 600f), min(last.left * 2, 600f) + 4f, 0.3f)))
                }

                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Line)
                SoundChoice(stage.sound) { setStage(stage.copy(sound = it)) }
                Level("Volume", stage.noise) { setStage(stage.copy(noise = it)) }

                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Line)
                Field(stage.title, { setStage(stage.copy(title = it)) }, "Stage name")
                Spacer(Modifier.height(10.dp))
                Stepper("Lasts", clock(stage.seconds), listOf("−5m" to -300, "−1m" to -60, "−10s" to -10, "+10s" to 10, "+1m" to 60, "+5m" to 300)) {
                    val len = (stage.seconds + it).coerceIn(10, 8 * 3600)
                    setStage(stage.copy(seconds = len, glide = min(stage.glide, len), cues = stage.cues.filter { c -> c.at < len }))
                }
                if (i > 0) Stepper("Slides in over", clock(stage.glide), listOf("−30s" to -30, "−5s" to -5, "+5s" to 5, "+30s" to 30)) {
                    setStage(stage.copy(glide = (stage.glide + it).coerceIn(0, stage.seconds)))
                }
                Spacer(Modifier.height(10.dp))
                val note = Narrator.note(context, stage)
                Field(note?.text.orEmpty(), { t ->
                    val rest = stage.cues.filter { it !== note }
                    setStage(stage.copy(cues = if (t.isEmpty()) rest else (rest + Cue(note?.at ?: 3, t)).sortedBy { it.at }))
                }, "Note on the screen during this stage", lines = 2)
                if (p.stages.size > 1) Quiet("Remove this stage", Modifier.offset(x = (-12).dp), color = Ember) {
                    val list = p.stages.filterIndexed { n, _ -> n != i }
                    Store.save(p.copy(stages = list)); select(min(i, list.lastIndex), list)
                }

                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Line)
                Text("When the last stage ends", style = Small, color = Dim)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("Fade out and stop", !p.holdLast) { Store.save(p.copy(holdLast = false)) }
                    Choice("Hold until I stop", p.holdLast) { Store.save(p.copy(holdLast = true)) }
                }
                HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Line)
                Outlined("Share this journey", Modifier.fillMaxWidth()) {
                    try { context.startActivity(Shared.send(context, p)) }
                    catch (e: Exception) { android.util.Log.e("Shared", "Could not share", e); android.widget.Toast.makeText(context, "The journey could not be shared.", android.widget.Toast.LENGTH_LONG).show() }
                }
                Text("Sends a small file with all stages, sounds, names and notes. Nothing from your Journal is in it.", Modifier.padding(top = 8.dp), style = Small, color = Dim)
                Spacer(Modifier.height(10.dp))
                Quiet("Delete journey", Modifier.offset(x = (-12).dp), color = Ember) { deleting = true }
            }
        }
        HorizontalDivider(color = Line)
        if (preview != null) Box(Modifier.padding(horizontal = 22.dp).padding(top = 6.dp)) { Mix(voice = false) }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton({
                if (preview != null) silence()
                else preview = Player(Synth(Player.RATE, Program("live", "live", stages = listOf(stage), holdLast = true)))
            }, Modifier.weight(1f).heightIn(min = 54.dp), enabled = !sessionOn, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Line)) {
                Text(if (preview != null) "Silence" else "Listen", style = Body, color = Bone)
            }
            Primary("Run", Modifier.weight(1f)) { silence(); onRun() }
        }
    }
    if (deleting) Confirm("Delete “${p.title}”?", "Journal entries from past sessions stay.", "Delete", { silence(); onBack(); Store.deleteProgram(p.id) }, { deleting = false })
}

/** Shows what is in a file from someone else before anything is kept. */
@Composable
fun OpenShared(added: (String) -> Unit) {
    val context = LocalContext.current
    val uri by Shared.incoming.collectAsState()
    var found by remember { mutableStateOf<Program?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(uri) {
        val from = uri ?: return@LaunchedEffect
        found = null; failed = false
        try { found = withContext(Dispatchers.IO) { checkNotNull(context.contentResolver.openInputStream(from)).use(Shared::read) } }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { android.util.Log.e("Shared", "Not a journey", e); failed = true }
        Shared.incoming.value = null
    }
    if (failed) AlertDialog({ failed = false }, { Quiet("Close", color = Ember) { failed = false } }, title = { Text("This is not a journey", style = Title) }, containerColor = Raised,
        text = { Text("Shared journeys end in .outbound.json. If the file is right, it may have been damaged on the way, or made with a newer version of the app.") })
    found?.let { p ->
        AlertDialog({ found = null }, { Quiet("Add to my Lab", color = Ember) { Store.save(p); found = null; added(p.id) } }, dismissButton = { Quiet("Not now", color = Dim) { found = null } },
            title = { Text(p.title, style = Title) }, containerColor = Raised,
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("A journey someone shared. ${p.stages.size} ${if (p.stages.size == 1) "stage" else "stages"}, ${if (p.holdLast) "then it holds" else clock(p.seconds)}.")
                    Shape(p, Modifier.fillMaxWidth().padding(vertical = 14.dp).height(60.dp))
                    p.stages.take(8).forEach { Text("${it.title.ifBlank { "Stage" }}: ${beats(it.layers)} Hz", style = Small, color = Dim) }
                    if (p.stages.size > 8) Text("and ${p.stages.size - 8} more", style = Small, color = Dim)
                }
            })
    }
}

@Composable
fun SoundChoice(value: Noise, set: (Noise) -> Unit) = Column {
    Text("Sound behind the tones", style = Small, color = Dim)
    Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Noise.entries.forEach { n -> Choice(n.label, value == n) { set(n) } }
    }
}

@Composable
private fun LayerEditor(name: String?, l: Layer, set: (Layer) -> Unit, remove: (() -> Unit)?) = Column {
    if (name != null) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = Title); remove?.let { Quiet("Remove", color = Dim, onClick = it) }
    }
    Frequency("Left ear", l.left, Ember) { set(l.copy(left = it)) }
    Frequency("Right ear", l.right, Bone) { set(l.copy(right = it)) }
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Beat ${hz(l.beat)} Hz, ${band(l.beat)}", Modifier.weight(1f))
        Quiet("Move both −") { move(l, -5f, set) }
        Quiet("+") { move(l, 5f, set) }
    }
    val note = when {
        l.beat > 30f -> "Past about 30 Hz apart, most people hear two separate tones instead of a beat."
        max(l.left, l.right) > 1000f -> "The beat fades out above about 1000 Hz. Lower tones work better."
        else -> null
    }
    if (note != null) Text(note, style = Small, color = Dim)
    Level("Volume", l.gain) { set(l.copy(gain = it)) }
}

private fun move(l: Layer, by: Float, set: (Layer) -> Unit) {
    if (min(l.left, l.right) + by >= LOW && max(l.left, l.right) + by <= HIGH) set(l.copy(left = l.left + by, right = l.right + by))
}

private fun tidy(v: Float) = ((v * 100).roundToInt() / 100f).coerceIn(LOW, HIGH)

@Composable
private fun Frequency(name: String, value: Float, color: Color, set: (Float) -> Unit) {
    var typing by remember { mutableStateOf(false) }
    Column(Modifier.padding(top = 8.dp)) {
        Text(name, style = Small, color = color)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${hz(value)} Hz", Modifier.weight(1f).clickable(onClickLabel = "Type a frequency") { typing = true }, style = Number,
                maxLines = 1, autoSize = TextAutoSize.StepBased(16.sp, Number.fontSize, 1.sp))
            Quiet("−1") { set(tidy(value - 1)) }
            Quiet("−.1") { set(tidy(value - 0.1f)) }
            Quiet("+.1") { set(tidy(value + 0.1f)) }
            Quiet("+1") { set(tidy(value + 1)) }
        }
        val span = ln(HIGH / LOW)
        Slider(ln(value / LOW) / span, { set(tidy((LOW * exp(it * span) * 2).roundToInt() / 2f)) }, Modifier.semantics { contentDescription = name },
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color, inactiveTrackColor = Line))
    }
    if (typing) {
        var text by remember { mutableStateOf("") }
        val number = text.replace(',', '.').toFloatOrNull()?.takeIf { it in LOW..HIGH }
        AlertDialog({ typing = false }, { Quiet("Set", enabled = number != null, color = Ember) { set(tidy(number!!)); typing = false } },
            title = { Text(name, style = Title) }, containerColor = Raised,
            text = { OutlinedTextField(text, { text = it }, label = { Text("20 to 1200 Hz") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)) })
    }
}

@Composable
private fun Level(name: String, value: Float, set: (Float) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(name, Modifier.width(100.dp), style = Small, color = Dim)
    Slider(value, set, Modifier.weight(1f).semantics { contentDescription = name },
        colors = SliderDefaults.colors(thumbColor = Dim, activeTrackColor = Dim, inactiveTrackColor = Line))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Stepper(name: String, value: String, steps: List<Pair<String, Int>>, change: (Int) -> Unit) = Column(Modifier.padding(top = 8.dp)) {
    Row(verticalAlignment = Alignment.Bottom) { Text(name, Modifier.weight(1f), color = Dim); Text(value, style = Number) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { steps.forEach { (t, v) -> Quiet(t) { change(v) } } }
}

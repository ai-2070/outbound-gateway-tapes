package app.outbound.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.outbound.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TapesTab(data: Data, shelf: Shelf?, get: () -> Unit, read: (String) -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Shelves.state.value = null
            Store.update { it.copy(tapesFolder = uri.toString()) }
            scope.launch { Shelves.scan(context, uri.toString()) }
        }
    }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 32.dp)) {
        item {
            Text("Tapes", style = Display)
            Spacer(Modifier.height(14.dp))
            if (data.tapesFolder == null) {
                Text("The original Gateway course by Robert Monroe. Play your own copy here, with its manual pages, voice recording and journal.")
                Text("Tap any tape below to read what it is for and what you do in it.", Modifier.padding(top = 10.dp), color = Dim)
                Spacer(Modifier.height(16.dp))
                Primary("Choose my tapes folder", Modifier.fillMaxWidth()) { pick.launch(null) }
                Spacer(Modifier.height(10.dp))
                Outlined("How to get them and add them", Modifier.fillMaxWidth(), get)
            } else {
                Text(when {
                    shelf == null -> "Looking through your folder…"
                    shelf.problem != null -> shelf.problem
                    shelf.tapes.isEmpty() && shelf.others.isEmpty() -> "No recordings in that folder yet. Copy them in, then look again."
                    else -> "${shelf.tapes.size} of ${Tapes.all.size} tapes and ${shelf.manuals.size} of ${Tapes.waves.size} manuals found."
                }, color = Dim)
                Row(Modifier.offset(x = (-12).dp)) {
                    Quiet("Look again", enabled = shelf != null) { Shelves.state.value = null; scope.launch { Shelves.scan(context, data.tapesFolder) } }
                    Quiet("Change folder", color = Dim) { pick.launch(null) }
                }
                val have = shelf?.tapes?.keys.orEmpty()
                val half = Marks.unfinished(data.marks, have)
                (half ?: Marks.next(data.marks, have))?.let { t -> UpNext(t, data.marks[t.id]?.takeIf { half != null }, Marks.heard(data.marks)) { open(t.id) } }
                if (shelf != null && shelf.tapes.size < Tapes.all.size) Outlined("Get or add the missing ones", Modifier.fillMaxWidth().padding(top = 6.dp), get)
            }
        }
        Tapes.waves.forEachIndexed { w, name ->
            item { Text("Wave ${Tapes.roman[w]}: $name", Modifier.padding(top = 28.dp, bottom = 4.dp), style = Title) }
            items(Tapes.all.filter { it.wave == w + 1 }, key = { it.id }) { t ->
                val have = shelf?.tapes?.containsKey(t.id) == true
                Column(Modifier.fillMaxWidth().clickable { open(t.id) }) {
                    Row(Modifier.padding(vertical = 13.dp)) {
                        Column(Modifier.weight(1f).padding(end = 14.dp)) {
                            Text(t.title, color = if (have) Bone else Dim); Text(t.about, style = Small, color = Dim)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            t.level?.let { Text(it, style = Small, color = Ember) }
                            val m = data.marks[t.id]
                            if (!have && shelf != null) Text("missing", style = Small, color = Dim)
                            else if (m?.resume != null && !m.counted) Text("at ${clock(m.at)}", style = Small, color = Bone)
                            else if (m != null && m.times > 0) Text(if (m.times == 1) "heard" else "heard ${m.times}×", style = Small, color = Bone)
                        }
                    }
                    HorizontalDivider(color = Line)
                }
            }
        }
        val documents = shelf?.documents.orEmpty()
        if (documents.isNotEmpty()) {
            item { Text("Documents", Modifier.padding(top = 28.dp, bottom = 4.dp), style = Title) }
            items(documents, key = { it.uri }) { d ->
                Text(d.name, Modifier.fillMaxWidth().clickable { read(d.uri) }.padding(vertical = 15.dp)); HorizontalDivider(color = Line)
            }
        }
        val others = shelf?.others.orEmpty()
        if (others.isNotEmpty()) {
            item { Text("Other recordings", Modifier.padding(top = 28.dp, bottom = 4.dp), style = Title) }
            items(others, key = { it.uri }) { r ->
                Text(r.name, Modifier.fillMaxWidth().clickable { open(r.uri) }.padding(vertical = 15.dp)); HorizontalDivider(color = Line)
            }
        }
    }
}

/** The tape to go on with: the one left half way, or the next in the course. */
@Composable
private fun UpNext(t: Tape, left: Mark?, heard: Int, open: () -> Unit) =
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp).clip(RoundedCornerShape(16.dp)).background(Raised).clickable(onClick = open).padding(18.dp)) {
        Text(if (left != null) "Continue" else if (heard == 0) "Start here" else "Next", style = Small, color = Ember)
        Text(t.title, Modifier.padding(top = 2.dp), style = Title)
        Text(listOfNotNull("Wave ${Tapes.roman[t.wave - 1]}, no. ${t.number}", t.level).joinToString(", "), style = Small, color = Dim)
        if (left != null) Text("You stopped at ${clock(left.at)} of ${clock(left.length)}.", Modifier.padding(top = 8.dp), style = Small)
        if (heard > 0) {
            LinearProgressIndicator({ heard / Tapes.all.size.toFloat() }, Modifier.fillMaxWidth().padding(top = 14.dp).height(3.dp), color = Ember, trackColor = Line, drawStopIndicator = {})
            Text("$heard of ${Tapes.all.size} heard", Modifier.padding(top = 6.dp), style = Small, color = Dim)
        }
    }

private const val SHOP = "https://hemi-sync.com/product-category/by-genre/gateway-experience/"
private const val INSTITUTE = "https://www.monroeinstitute.org/"

/** Only the official shop is linked. The recordings and manuals belong to their makers. */
@Composable
fun GetTapes(onBack: () -> Unit, terms: () -> Unit, story: () -> Unit, journey: (String) -> Unit) = Page("Getting the tapes", onBack) {
    val context = LocalContext.current
    @Composable fun heading(text: String) = Text(text, Modifier.padding(top = 30.dp, bottom = 4.dp), style = Title, color = Ember)
    @Composable fun step(n: Int, title: String, text: String) = Row(Modifier.padding(top = 14.dp)) {
        Text("$n", Modifier.width(30.dp), style = Title, color = Ember)
        Column(Modifier.weight(1f)) { Text(title); Text(text, Modifier.padding(top = 2.dp), style = Small, color = Dim) }
    }
    Text("Everything here grew out of Robert Monroe's work. The Gateway Experience is his original course, and it is still sold by the people who carry it on. Buying it supports them.")

    heading("Get the originals")
    Text("They come in eight parts, called Waves. Start with Wave I. You do not need all eight at once, and some exercises are sold on their own.")
    Text("Pick MP3 or FLAC, which you can copy to this phone. The shop says a manual is included with each Wave. Ask them first if you want to be sure it comes with the files.", Modifier.padding(top = 10.dp), color = Dim)
    Spacer(Modifier.height(14.dp))
    Primary("Open the official shop", Modifier.fillMaxWidth()) { browse(context, SHOP) }
    Spacer(Modifier.height(10.dp))
    Outlined("Visit the Monroe Institute", Modifier.fillMaxWidth()) { browse(context, INSTITUTE) }
    Text("Both open in your browser. Outbound is not connected to either of them and earns nothing from it.", Modifier.padding(top = 10.dp), style = Small, color = Dim)

    heading("Add them to this app")
    Text("The same steps work for a copy you already have.")
    step(1, "Make one folder on this phone", "For example Gateway, inside Download.")
    step(2, "Copy the recordings into it", "MP3, FLAC, M4A, WAV, OGG, OPUS or AAC. Unpack ZIP files first. CDs have to be turned into files on a computer.")
    step(3, "Add the manuals, if you have them", "As PDF files. Keep the Wave in the name, such as Wave I.pdf.")
    step(4, "Keep the original names", "The app finds each tape by its title, such as Introduction to Focus 10. Folders for each Wave are fine.")
    step(5, "Choose the folder in the Tapes tab", "Everything stays where it is. If you add more later, tap Look again.")
    Folder()

    heading("Until you have them")
    Text("Learn what Monroe discovered, and try the first experiences here.")
    Spacer(Modifier.height(6.dp))
    Link("The story of Gateway", "Who Monroe was, and how the Army and the CIA came into it", story)
    Link("Gateway terms and tools", "What each tool is, and how to use it", terms)
    listOf("first", "ten", "twelve").mapNotNull { id -> Programs.all.find { it.id == id } }.forEach { p -> Link(p.title, p.summary) { journey(p.id) } }
}

@Composable
private fun Folder() = Column(Modifier.fillMaxWidth().padding(top = 20.dp).border(1.dp, Line, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 14.dp)) {
    listOf(0 to "Gateway", 1 to "Wave I", 2 to "Orientation.mp3", 2 to "Introduction to Focus 10.mp3", 2 to "Wave I.pdf", 1 to "Wave II", 2 to "Introduction to Focus 12.mp3").forEach { (deep, name) ->
        val file = deep == 2
        Row(Modifier.padding(start = (deep * 22).dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(18.dp, 15.dp)) {
                val line = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round); val w = size.width; val h = size.height
                if (file) drawPath(Path().apply { moveTo(w * .2f, 0f); lineTo(w * .6f, 0f); lineTo(w * .85f, h * .28f); lineTo(w * .85f, h); lineTo(w * .2f, h); close() }, Dim, style = line)
                else drawPath(Path().apply { moveTo(0f, h); lineTo(0f, h * .08f); lineTo(w * .36f, h * .08f); lineTo(w * .5f, h * .26f); lineTo(w, h * .26f); lineTo(w, h); close() }, Ember, style = line)
            }
            Text(name, Modifier.padding(start = 10.dp), style = Small, color = if (file) Dim else Bone)
        }
    }
}

/** [key] is a tape id, or the uri of a recording that is not in the list. */
@Composable
fun TapePage(key: String, shelf: Shelf?, onBack: () -> Unit, openManual: (Int) -> Unit, get: () -> Unit, term: (String) -> Unit, play: (Program, String, Int, Int) -> Unit) {
    val tape = Tapes[key]
    val recording = if (tape != null) shelf?.tapes?.get(tape.id) else shelf?.others?.find { it.uri == key }
    val context = LocalContext.current
    val title = tape?.title ?: recording?.name ?: "Recording"
    Page(title, onBack) {
        var purpose by remember { mutableStateOf("") }
        var wait by remember { mutableIntStateOf(0) }
        val headphones = rememberHeadphones()
        if (tape != null) {
            Text(listOfNotNull("Wave ${Tapes.roman[tape.wave - 1]}, no. ${tape.number}", tape.level).joinToString(", "), color = Ember)
            Text(tape.about, Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(18.dp))
        }
        if (recording != null) {
            Field(purpose, { purpose = it }, "Your purpose for this one, if any", lines = 2)
            Spacer(Modifier.height(14.dp))
            StartDelay(wait) { wait = it }
            Spacer(Modifier.height(16.dp))
            if (!headphones) Text("Connect headphones, or the tones cannot do their work.", Modifier.padding(bottom = 12.dp), color = Ember)
            val data by Store.data.collectAsState()
            val mark = data.marks[key]; val resume = mark?.resume
            fun begin(from: Int) = play(Program(key, title, stages = listOf(Stage(title, 0, emptyList())), tape = recording.uri), purpose, wait, from)
            val how = if (headphones) "" else " without headphones"
            Primary(if (resume != null) "Continue from ${clock(resume)}$how" else "Play$how", Modifier.fillMaxWidth()) { begin(resume ?: 0) }
            if (resume != null) Outlined("Play from the start", Modifier.fillMaxWidth().padding(top = 10.dp)) { begin(0) }
            val times = mark?.times ?: 0
            if (times > 0) Text("Heard ${if (times == 1) "once" else "$times times"}.", Modifier.padding(top = 12.dp), style = Small)
            if (tape != null) Quiet(if (times > 0) "Mark as not heard" else "I have heard this one before", Modifier.offset(x = (-12).dp), color = Dim) {
                Store.mark(key) { m -> (m ?: Mark()).let { if (times > 0) it.copy(times = 0, counted = false) else it.copy(at = 0, times = 1, last = System.currentTimeMillis()) } }
            }
            Text(recording.name, Modifier.padding(top = 8.dp), style = Small, color = Dim)
        } else if (shelf != null || Store.data.value.tapesFolder == null) {
            Text(if (shelf != null) "This recording is not in your folder yet." else "With your own copy of this tape you can play it here.", Modifier.padding(bottom = 10.dp), color = Dim)
            if (tape != null) Outlined("How to get it and add it", Modifier.fillMaxWidth(), get)
        }

        tape?.let { TapeGuides[it.id] }?.let { g ->
            listOf("What it is for" to g.aim, "What you do" to g.steps, "Good to know" to g.tip).forEach { (name, text) ->
                Text(name, Modifier.padding(top = 22.dp, bottom = 4.dp), style = Title); Text(text)
            }
        }

        if (tape != null) {
            val full = Terms.inFull(tape.id)
            full.forEach { t ->
                HorizontalDivider(Modifier.padding(top = 28.dp), color = Line)
                Text(t.name, Modifier.padding(top = 20.dp), style = Title, color = Ember); Text(t.what, Modifier.padding(top = 4.dp))
                HowTo(t, shelf)
            }
            val rest = Terms.taught(tape.id) - full.toSet() + Terms.usedBy(tape.id)
            val ready = if (tape.id == "1-1") emptyList() else Terms.ready
            for ((name, terms) in listOf("Also used here" to rest, "Get ready with" to ready)) if (terms.isNotEmpty()) {
                Text(name, Modifier.padding(top = 30.dp), style = Title)
                terms.forEach { Link(it.name, it.use) { term(it.id) } }
            }
        }

        val manual = tape?.let { shelf?.manuals?.get(it.wave) }
        if (tape != null && manual != null) {
            Text("From the manual", Modifier.padding(top = 26.dp, bottom = 10.dp), style = Title)
            val pages by produceState<Int?>(null, manual) { value = pageCount(context, manual) }
            ManualExcerpt(manual, tape, pages)
            Quiet("Read the whole manual", Modifier.offset(x = (-12).dp)) { openManual(tape.wave) }
        } else if (tape != null && shelf != null) Text("Add the Wave ${Tapes.roman[tape.wave - 1]} PDF to the folder to read its page here.", Modifier.padding(top = 20.dp), style = Small, color = Dim)
    }
}

@Composable
private fun ManualExcerpt(manual: String, tape: Tape, pages: Int?) = when (pages) {
    null -> Unit
    0 -> Text("This PDF could not be opened.", style = Small, color = Dim)
    Tapes.manualPages[tape.wave - 1] -> Column { tape.halves.forEach { ManualImage(manual, it, tape.wave in Tapes.wholePages) } }
    else -> Text("This is a different edition, so the page cannot be found automatically. Open the whole manual instead.", style = Small, color = Dim)
}

/** Editions of the older manuals other than the known scan are taken to have two pages side by side as well. */
@Composable
fun ManualPage(wave: Int, shelf: Shelf?, onBack: () -> Unit) =
    DocumentPage("Wave ${Tapes.roman[wave - 1]} manual", shelf?.manuals?.get(wave), wave in Tapes.wholePages, onBack)

@Composable
fun DocumentPage(title: String, uri: String?, whole: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val pages by produceState<Int?>(null, uri) { value = uri?.let { pageCount(context, it) } }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val past by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
    BackBar(title.takeIf { past }, onBack)
    LazyColumn(Modifier.weight(1f), list, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 32.dp)) {
        item {
            Text(title, Modifier.padding(horizontal = 8.dp).padding(top = 6.dp, bottom = 14.dp), style = Display)
            if (pages == 0) Text("This PDF could not be opened.", Modifier.padding(horizontal = 8.dp), color = Dim)
        }
        if (uri != null) items((pages ?: 0) * if (whole) 1 else 2) { ManualImage(uri, it, whole) }
    }
    }
}

suspend fun pageCount(context: Context, uri: String): Int = withContext(Dispatchers.IO) {
    try { context.contentResolver.openFileDescriptor(Uri.parse(uri), "r")!!.use { fd -> PdfRenderer(fd).use { it.pageCount } } }
    catch (e: Exception) { android.util.Log.e("Tapes", "Unreadable PDF", e); 0 }
}

/** Most scans hold two booklet pages side by side. Shows one booklet page, margins trimmed, light on dark. */
@Composable
fun ManualImage(uri: String, page: Int, whole: Boolean) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, uri, page) {
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openFileDescriptor(Uri.parse(uri), "r")!!.use { fd ->
                    PdfRenderer(fd).use { pdf ->
                        pdf.openPage(if (whole) page else page / 2).use { sheet ->
                            val span = if (whole) sheet.width.toFloat() else sheet.width / 2f
                            val margin = if (whole) 0.03f else 0.07f
                            val left = span * ((if (whole) 0 else page % 2) + margin); val width = span * if (whole) 0.94f else 0.89f
                            val scale = 1200 / width
                            val bitmap = Bitmap.createBitmap(1200, (sheet.height * scale).toInt(), Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            sheet.render(bitmap, null, Matrix().apply { setTranslate(-left, 0f); postScale(scale, scale) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap.asImageBitmap()
                        }
                    }
                }
            } catch (e: Exception) { android.util.Log.e("Tapes", "Page $page", e); null }
        }
    }
    val shown = image
    if (shown == null) Spacer(Modifier.fillMaxWidth().aspectRatio(0.9f))
    else Image(shown, "Manual page. This is a scanned picture.", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth, colorFilter = inkOnNight)
}

/** Paper becomes the app's black and ink becomes bone. */
private val inkOnNight = ColorFilter.colorMatrix(ColorMatrix(FloatArray(20).also { m ->
    listOf(Bone.red to Night.red, Bone.green to Night.green, Bone.blue to Night.blue).forEachIndexed { c, (ink, paper) ->
        m[c * 5 + c] = paper - ink; m[c * 5 + 4] = ink * 255
    }
    m[18] = 1f
}))

package app.outbound.ui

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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.outbound.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TapesTab(data: Data, shelf: Shelf?, read: (String) -> Unit, open: (String) -> Unit) {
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
                Text("Play your own Gateway tapes here, with their manual pages, voice recording and journal.")
                Text("Put the recordings and the PDF manuals in one folder on this phone, such as Download/Gateway. Subfolders are fine. Then choose it. The app reads them there and copies nothing.", Modifier.padding(top = 10.dp), color = Dim)
                Spacer(Modifier.height(16.dp))
                Primary("Choose folder", Modifier.fillMaxWidth()) { pick.launch(null) }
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
                            if (!have && shelf != null) Text("missing", style = Small, color = Dim)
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

/** [key] is a tape id, or the uri of a recording that is not in the list. */
@Composable
fun TapePage(key: String, shelf: Shelf?, onBack: () -> Unit, openManual: (Int) -> Unit, term: (String) -> Unit, play: (Program, String, Int) -> Unit) {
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
            Primary(if (headphones) "Play" else "Play without headphones", Modifier.fillMaxWidth()) {
                play(Program("tape", title, stages = listOf(Stage(title, 0, emptyList())), tape = recording.uri), purpose, wait)
            }
            Text(recording.name, Modifier.padding(top = 8.dp), style = Small, color = Dim)
        } else if (shelf != null) Text("This recording is not in your folder.", color = Dim)
        else if (Store.data.value.tapesFolder == null) Text("Choose your folder in the Tapes tab to play this and read its manual page.", color = Dim)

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

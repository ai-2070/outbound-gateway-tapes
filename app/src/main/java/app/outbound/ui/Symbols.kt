package app.outbound.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import app.outbound.*

private fun times(n: Int) = if (n == 1) "once" else if (n == 2) "twice" else "$n times"
private fun where(s: SymbolStory) = listOf("in sessions" to s.sessions.size, "in dreams" to s.dreams.size, "in life" to s.life.size)
    .filter { it.second > 0 }.joinToString(", ") { (name, n) -> "${times(n)} $name" }.replaceFirstChar { it.uppercase() }

@Composable
fun SymbolsPage(data: Data, onBack: () -> Unit, open: (String) -> Unit) = Page("Your symbols", onBack) {
    Text("Words and images that came to you, and where they came back.")
    Spacer(Modifier.height(12.dp))
    remember(data.entries) { symbolStories(data.entries) }.forEach { s ->
        Link(s.name, listOfNotNull(where(s), data.meanings[s.key]?.takeIf { it.isNotBlank() }).joinToString(". ")) { open(s.key) }
    }
}

@Composable
fun SymbolPage(key: String, data: Data, onBack: () -> Unit, open: (String) -> Unit) {
    val s = remember(data.entries, key) { symbolStories(data.entries).find { it.key == key } }
    Page(s?.name ?: "Your symbols", onBack) {
        if (s == null) { Text("No entry uses this symbol any more."); return@Page }
        Text(where(s), color = Ember)
        s.order?.let { Text(it, Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(18.dp))
        var meaning by remember(key) { mutableStateOf(data.meanings[key].orEmpty()) }
        Field(meaning, { v -> meaning = v; Store.update { it.copy(meanings = it.meanings + (key to v)) } }, "What it means to you", lines = 3)
        Text("Your own words count for more than a book about symbols. It can change.", Modifier.padding(top = 6.dp), style = Small, color = Dim)

        if (s.came.isNotEmpty()) {
            Text("How it came", Modifier.padding(top = 26.dp, bottom = 4.dp), style = Title)
            Came.entries.forEach { c -> s.came[c]?.let { Text("${c.label}: ${times(it)}", Modifier.padding(top = 4.dp)) } }
        }
        Text("When", Modifier.padding(top = 26.dp), style = Title)
        s.seen.forEach { e ->
            val what = when { e.intent.isNotBlank() -> "“${e.intent}”"; e.kind == Kind.SESSION -> e.title; else -> e.title.ifBlank { e.text } }
            Link(what.ifBlank { e.kind.label }, listOfNotNull(if (e.kind == Kind.SYNC) "In life" else e.kind.label, day(e.time), if (e.remembered) "from memory" else null).joinToString(", ")) { open(e.id) }
        }
        Text("Once something matters to you, you notice it more often. It says more when it came in a session first, was written down at the time, and keeps returning.", Modifier.padding(top = 18.dp), style = Small, color = Dim)
    }
}

/** Adds symbols to an entry. Only sessions ask how they came. */
@Composable
fun SymbolPicker(e: Entry, known: List<SymbolStory>, open: (String) -> Unit) {
    var typed by remember(e.id) { mutableStateOf("") }
    fun set(change: (List<Symbol>) -> List<Symbol>) = Store.edit(e.id) { it.copy(symbols = change(it.symbols)) }
    fun add(name: String) { if (name.isNotBlank()) set { l -> if (l.any { it.key == symbolKey(name) }) l else l + Symbol(name.trim()) }; typed = "" }

    Text("Symbols", Modifier.padding(top = 20.dp), style = Title)
    Text("A word, an image or a being that stood out. Use the same word each time and the app shows where it comes back.", Modifier.padding(top = 2.dp), style = Small, color = Dim)
    e.symbols.forEach { s ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.name, Modifier.weight(1f).clickable { open(s.key) }.padding(vertical = 10.dp), color = Ember)
            Quiet("Remove", color = Dim) { set { l -> l.filter { it.key != s.key } } }
        }
        if (e.kind == Kind.SESSION) {
            Text("How did it come?", style = Small, color = Dim)
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Came.entries.forEach { c -> Choice(c.label, s.came == c) { set { l -> l.map { if (it.key == s.key) it.copy(came = if (it.came == c) null else c) else it } } } }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Field(typed, { typed = it.replace("\n", "") }, "Add a word")
    if (typed.isNotBlank()) Quiet("Add “${typed.trim()}”", Modifier.offset(x = (-12).dp), color = Ember) { add(typed) }
    val offer = known.filter { k -> e.symbols.none { it.key == k.key } && (typed.isBlank() || symbolKey(typed) in k.key) }.take(8)
    if (offer.isNotEmpty()) Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        offer.forEach { k -> Choice(k.name, false) { add(k.name) } }
    }
}

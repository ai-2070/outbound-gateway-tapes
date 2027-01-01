package app.outbound

import kotlinx.serialization.Serializable

/** How a word or image arrived in a session. Over time this shows whether the quick ones mean more. */
enum class Came(val label: String) { BEFORE("Before I finished asking"), QUICK("Right away"), SLOW("Slowly"), MADE_UP("Maybe I made it up") }

@Serializable data class Symbol(val name: String, val came: Came? = null) { val key get() = symbolKey(name) }

fun symbolKey(name: String) = name.trim().lowercase()

/** One symbol and every entry it appears in, oldest first. */
class SymbolStory(val key: String, val name: String, val seen: List<Entry>) {
    val sessions = seen.filter { it.kind == Kind.SESSION }
    val life = seen.filter { it.kind == Kind.SYNC }
    val dreams = seen.filter { it.kind == Kind.DREAM }
    val came = seen.flatMap { it.symbols }.filter { it.key == key }.mapNotNull { it.came }.groupingBy { it }.eachCount()

    /** Which was first matters: something seen the day before can easily come back in a session. */
    val order: String? get() {
        val inside = (sessions + dreams).minOfOrNull { it.time } ?: return null; val outside = life.minOfOrNull { it.time } ?: return null
        return if (inside < outside) "It came to you first, and turned up in life afterwards." else "You met it in life first, so it may have come back to you from there."
    }
}

/** Most frequent first, then the most recent. */
fun symbolStories(entries: List<Entry>): List<SymbolStory> = entries.sortedBy { it.time }
    .flatMap { e -> e.symbols.distinctBy { it.key }.map { it to e } }.groupBy { it.first.key }
    .map { (key, l) -> SymbolStory(key, l.last().first.name, l.map { it.second }) }
    .sortedWith(compareByDescending<SymbolStory> { it.seen.size }.thenByDescending { it.seen.last().time })

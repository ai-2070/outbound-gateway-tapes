package app.outbound

import org.junit.Assert.*
import org.junit.Test

class SymbolsTest {
    private fun e(kind: Kind, time: Long, vararg s: Symbol) = Entry(kind = kind, title = "t", time = time, symbols = s.toList())

    @Test fun sameWordIsOneSymbolHoweverItIsTyped() {
        val all = symbolStories(listOf(e(Kind.SYNC, 20, Symbol("seraphim")), e(Kind.SESSION, 10, Symbol("Seraphim ", Came.BEFORE), Symbol("door")), e(Kind.PREDICTION, 5)))
        assertEquals(listOf("seraphim", "door"), all.map { it.key })
        assertEquals(listOf(10L, 20L), all[0].seen.map { it.time }); assertEquals(mapOf(Came.BEFORE to 1), all[0].came)
        assertTrue(all[0].order!!.startsWith("It came to you first")); assertNull(all[1].order)
    }
    @Test fun lifeFirstIsSaidPlainly() =
        assertTrue(symbolStories(listOf(e(Kind.SYNC, 1, Symbol("owl")), e(Kind.DREAM, 2, Symbol("owl"))))[0].order!!.startsWith("You met it in life first"))

    @Test fun meaningsSurviveSavingAndRestoring() {
        val d = Data(listOf(e(Kind.SESSION, 1, Symbol("owl", Came.SLOW))), meanings = mapOf("owl" to "mine"))
        assertEquals(d, Store.json.decodeFromString(Data.serializer(), Store.json.encodeToString(Data.serializer(), d)))
        assertEquals(mapOf("owl" to "mine", "key" to "k"), Backup.merge(d, Data(meanings = mapOf("owl" to "old", "key" to "k"))).meanings)
    }
    @Test fun picturesAreDistinctAndEveryRoundIsFair() {
        val all = Pictures.groups.flatten(); assertEquals(48, all.map { it.id }.toSet().size); assertEquals(48, all.map { it.glyph }.toSet().size)
        val r = java.util.Random(1); val n = IntArray(4)
        repeat(4000) { val t = Pictures.newTrial(r); assertEquals(4, t.options.map { o -> Pictures.groups.indexOfFirst { g -> g.any { it.id == o } } }.toSet().size); n[t.options.indexOf(t.target)]++ }
        assertTrue(n.toList().toString(), n.all { it in 900..1100 })
    }
}

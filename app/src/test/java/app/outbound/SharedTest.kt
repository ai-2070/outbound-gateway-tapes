package app.outbound

import org.junit.Assert.*
import org.junit.Test

class SharedTest {
    private val mine = Program("my-id", "Night flight", stages = listOf(
        Stage("Down", 300, listOf(Layer(100f, 104f, .5f), Layer(200f, 210f, .3f)), .4f, 30, listOf(Cue(3, "Let go")), Noise.WAVES), Stage("Out", 600, listOf(Layer(150f, 151.5f)), sound = Noise.DEEP)), holdLast = true)

    @Test fun arrivesExactlyAsSent() {
        val got = Shared.read(Shared.write(mine))
        assertEquals(mine.copy(id = got.id), got); assertNotEquals("my-id", got.id); assertFalse("my-id" in Shared.write(mine))
        assertNotEquals(got.id, Shared.read(Shared.write(mine)).id)
    }
    @Test fun everyJourneyCopyCanBeShared() = Programs.all.forEach { assertEquals(it.id, it.stages, Shared.read(Shared.write(it)).stages) }

    @Test fun wildValuesAreHeldToTheLimits() {
        val got = Shared.read("""{"outbound":1,"extra":1,"signal":{"id":"../x","title":"a\u202Eb\nc","tape":"content://x","sealedTarget":true,"stages":[
            {"title":"","seconds":-5,"layers":[{"left":-1,"right":1e30,"gain":900}],"noise":99,"glide":99999,"cues":[{"at":-1,"text":"x"},{"at":2,"text":"ok"}]},{"title":"empty","seconds":60,"layers":[]}]}}""")
        val s = got.stages.single(); assertEquals(Layer(20f, 1200f, 1f), s.layers.single()); assertEquals(10, s.seconds); assertEquals(10, s.glide); assertEquals(1f, s.noise, 0f)
        assertEquals(listOf(Cue(2, "ok")), s.cues); assertNull(got.tape); assertFalse(got.sealedTarget); assertEquals("ab c", got.title); assertNotEquals("../x", got.id)
    }
    @Test fun otherFilesAreRefused() {
        val bad = listOf("", "hello", "{}", "[]", """{"entries":[]}""", """{"outbound":2,"signal":{"id":"a","title":"b","stages":[]}}""", """{"outbound":1,"signal":{"id":"a","title":"b","stages":[]}}""",
            """{"outbound":1,"signal":{"id":"a","title":"b","stages":[{"title":"","seconds":60,"layers":[{"left":NaN,"right":100}]}]}}""")
        bad.forEach { assertTrue(it, runCatching { Shared.read(it) }.isFailure) }
        assertTrue(runCatching { Shared.read(ByteArray(600_000) { 32 }.inputStream()) }.isFailure)
    }
    @Test fun fileNamesAreSafe() { assertEquals("a b.outbound.json", Shared.fileName(mine.copy(title = "../a/b?"))); assertEquals("Journey.outbound.json", Shared.fileName(mine.copy(title = "//"))) }
}

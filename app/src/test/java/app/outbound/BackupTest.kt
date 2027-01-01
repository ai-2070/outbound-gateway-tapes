package app.outbound

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun session(title: String, depth: Int? = null, spoken: Int = 0, sham: Boolean? = null) = Entry(
        kind = Kind.SESSION, title = title, seconds = 600, depth = depth, sham = sham,
        captures = List(spoken) { Capture("$title-$it.m4a", 5, "Receive", 3) },
    )
    private fun zip(vararg parts: Pair<String, String>) = ByteArrayOutputStream().also { o ->
        ZipOutputStream(o).use { z -> parts.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
    }.toByteArray()

    @Test fun roundTripKeepsEntriesRecordingsAndSignals() {
        val from = tmp.newFolder(); val to = tmp.newFolder()
        File(from, "a-0.m4a").writeBytes(ByteArray(200_000) { it.toByte() })
        val d = Data(listOf(session("a", 7, 1), Entry(kind = Kind.PREDICTION, title = "Rain — ☔", outcome = Outcome.HIT)), listOf(Programs.blank("mine")))
        val out = ByteArrayOutputStream(); Backup.write(d, from, out)
        val back = Backup.read(out.toByteArray().inputStream(), to)
        assertEquals(d.entries, back.entries); assertEquals(d.programs, back.programs)
        assertArrayEquals(File(from, "a-0.m4a").readBytes(), File(to, "a-0.m4a").readBytes())
        assertEquals(listOf("a-0.m4a"), to.list()!!.toList())
    }

    @Test fun anEntrySavedTheMomentItIsMadeKeepsItsTime() = repeat(2000) {
        val text = Store.json.encodeToString(Entry.serializer(), Entry(kind = Kind.DREAM, title = "t"))
        assertTrue(text, "\"time\":" in text)
    }

    @Test fun startingSoundAndSignalsSavedBeforeItChanged() {
        val d = Store.json.decodeFromString(Data.serializer(), "{}")
        assertEquals(listOf(35, 50, 35), listOf(d.tones, d.noise, d.voice)); assertEquals(Noise.WIND, d.sound)
        assertEquals(Noise.WIND, Programs.blank("new").stages.single().sound)
        val old = """{"id":"o","title":"Old","stages":[{"title":"s","seconds":60,"layers":[{"left":200.0,"right":204.0}]}]}"""
        assertEquals(Noise.PINK, Store.json.decodeFromString(Program.serializer(), old).stages.single().sound)
    }

    @Test fun mergeOnlyAddsAndThisPhoneWins() {
        val same = session("x"); val old = same.copy(text = "old"); val now = same.copy(text = "now")
        val mine = Data(listOf(now), sound = Noise.WIND, tapesFolder = "here")
        val m = Backup.merge(mine, Data(listOf(old, session("y")), sound = Noise.DEEP, tapesFolder = "there"))
        assertEquals(listOf("now", ""), m.entries.map { it.text }); assertEquals(Noise.WIND, m.sound); assertEquals("here", m.tapesFolder)
        assertEquals(m, Backup.merge(m, m))
    }

    @Test fun refusesOtherFilesAndNeverWritesOutsideItsFolder() {
        val dir = tmp.newFolder("in"); 
        for (bad in listOf(zip("photo.jpg" to "x"), "hello".toByteArray(), zip("store.json" to "{broken")))
            assertThrows(Exception::class.java) { Backup.read(bad.inputStream(), dir) }
        val entry = """{"id":"1","kind":"SESSION","time":1,"title":"t","captures":[{"file":"../evil.m4a","at":1,"stage":"s","seconds":1}]}"""
        val d = Backup.read(zip("store.json" to """{"entries":[$entry]}""", "captures/../evil.m4a" to "x", "../evil.m4a" to "x").inputStream(), dir)
        assertTrue(d.entries.single().captures.isEmpty())
        assertFalse(File(tmp.root, "evil.m4a").exists()); assertEquals(0, dir.list()!!.size)
    }

    @Test fun dropsWhatTheScreensCouldNotShow() {
        val broken = Entry(kind = Kind.SESSION, title = "t", trial = Trial("nope", listOf("nope")))
        val good = Entry(kind = Kind.SESSION, title = "t", trial = Pictures.newTrial())
        val out = ByteArrayOutputStream()
        Backup.write(Data(listOf(broken, good), listOf(Program("p", "p", stages = emptyList()))), tmp.newFolder(), out)
        val d = Backup.read(out.toByteArray().inputStream(), tmp.newFolder())
        assertEquals(listOf(good), d.entries); assertTrue(d.programs.isEmpty())
    }

    @Test fun journeysAreRankedByDepthOnceThereAreEnough() {
        val l = List(3) { session("Steady", 5, 2) } + session("Once", 10) + session("Unrated") + session("Steady", 9, sham = true) + session("Steady", sham = false)
        val s = journeyStats(l)
        assertEquals(listOf("Steady", "Once", "Unrated"), s.map { it.title })
        assertEquals(3, s[0].sessions); assertEquals(5.0, s[0].depth!!, 1e-9); assertEquals(2.0, s[0].spoken, 1e-9); assertNull(s[2].depth)
    }
}

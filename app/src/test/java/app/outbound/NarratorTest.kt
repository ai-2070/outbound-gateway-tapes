package app.outbound

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** If one of these fails after changing a line, run tools/voice.py. */
class NarratorTest {
    private val folder = File("src/main/assets/voice")
    private val programs = Programs.all + Programs.all.filter(Programs::canPrepare).map(Programs::prepared)

    /** Ogg keeps the number of samples so far in the header of its last page. */
    private fun seconds(text: String): Double {
        val b = File(folder, Narrator.file(text)).readBytes()
        val page = (b.size - 14 downTo 0).first { b[it] == 'O'.code.toByte() && String(b, it, 4, Charsets.ISO_8859_1) == "OggS" }
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).getLong(page + 6) / 24000.0
    }

    @Test fun everyLineHasARecordingAndNothingIsLeftOver() {
        val wanted = (programs.flatMap { it.stages }.flatMap { it.cues }.map { it.text } + Narrator.SAMPLE).associateBy { Narrator.file(it) }
        val have = folder.list()!!.toSet()
        assertEquals(emptyList<String>(), wanted.filterKeys { it !in have }.values.toList())
        assertEquals(emptySet<String>(), have - wanted.keys)
    }

    @Test fun everyLineEndsBeforeTheNextOneStarts() {
        for (p in programs) for (s in p.stages) s.cues.forEachIndexed { i, c ->
            val end = s.cues.getOrNull(i + 1)?.at ?: s.seconds
            val long = seconds(c.text)
            assertTrue("${p.id}/${s.title}: \"${c.text}\" takes $long s", long > 0.3 && c.at + long + 1 < end)
        }
    }
}

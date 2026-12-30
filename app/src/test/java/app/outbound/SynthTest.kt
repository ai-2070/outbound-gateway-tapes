package app.outbound

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class SynthTest {
    private val rate = 48000

    private fun render(s: Synth, seconds: Float): FloatArray {
        val n = (seconds * rate).toInt()
        return FloatArray(n * 2).also { s.render(it, n) }
    }

    /** Amplitude of one frequency in one ear over a window (Goertzel-style projection with a Hann window). */
    private fun amp(b: FloatArray, ch: Int, f: Double, from: Float, to: Float): Double {
        val a = (from * rate).toInt(); val n = ((to - from) * rate).toInt()
        var re = 0.0; var im = 0.0
        for (i in 0 until n) {
            val w = 1 - cos(2 * PI * i / n)
            val x = b[(a + i) * 2 + ch] * w
            re += x * cos(2 * PI * f * i / rate); im += x * sin(2 * PI * f * i / rate)
        }
        return 2 * hypot(re, im) / n
    }

    private fun stage(l: Float, r: Float, s: Int, glide: Int = 0) = Stage("s", s, listOf(Layer(l, r, 1f)), 0f, glide)
    private fun prog(vararg s: Stage, hold: Boolean = false) = Program("t", "t", stages = s.toList(), holdLast = hold)

    @Test fun eachEarGetsOnlyItsOwnFrequency() {
        val b = render(Synth(rate, prog(stage(200f, 204f, 60))), 14f)
        val l200 = amp(b, 0, 200.0, 4f, 14f); val l204 = amp(b, 0, 204.0, 4f, 14f)
        val r200 = amp(b, 1, 200.0, 4f, 14f); val r204 = amp(b, 1, 204.0, 4f, 14f)
        assertEquals(0.2, l200, 0.002); assertEquals(0.2, r204, 0.002)
        assertTrue("leak $l204 $r200", l204 < 0.0002 && r200 < 0.0002)
    }

    @Test fun shamPlaysTheSameToneInBothEars() {
        val b = render(Synth(rate, prog(stage(200f, 204f, 60)), sham = true), 8f)
        for (i in 0 until b.size / 2) assertEquals(b[i * 2], b[i * 2 + 1], 1e-6f)
    }

    @Test fun changesFrequencyOnSchedule() {
        val s = Synth(rate, prog(stage(200f, 210f, 10), stage(300f, 304f, 60, glide = 2)))
        val b = render(s, 20f)
        assertEquals(1, s.stageIndex)
        assertEquals(0.2, amp(b, 0, 200.0, 5f, 9.5f), 0.004)
        assertEquals(0.2, amp(b, 0, 300.0, 13f, 19f), 0.004)
        assertEquals(0.2, amp(b, 1, 304.0, 13f, 19f), 0.004)
        assertTrue(amp(b, 0, 200.0, 13f, 19f) < 0.001)
    }

    @Test fun neverClicksThroughGlideSkipPauseEditAndStop() {
        val s = Synth(rate, prog(stage(200f, 210f, 6, 0), stage(400f, 404f, 60, glide = 1), stage(100f, 107f, 60, 5)))
        val parts = mutableListOf(render(s, 8f))
        s.skipStage(); parts += render(s, 2f)
        s.paused = true; parts += render(s, 1f)
        s.paused = false; parts += render(s, 4f)
        s.edit(stage(500f, 520f, 1)); parts += render(s, 2f)
        s.stop(); parts += render(s, 2f)
        val b = parts.reduce { x, y -> x + y }
        val maxStep = 0.2 * 2 * PI * 520 / rate * 1.15 // steepest a clean 520 Hz sine can be
        for (i in 2 until b.size) assertTrue("jump at ${i / 2f / rate}s", abs(b[i] - b[i - 2]) <= maxStep)
        assertTrue(s.finished)
    }

    @Test fun endsOnTimeAndSilently() {
        val s = Synth(rate, prog(stage(200f, 204f, 10), stage(200f, 206f, 10)))
        val b = render(s, 19.9f); assertFalse(s.finished)
        assertTrue(abs(b.last()) < 0.02)
        render(s, 0.2f); assertTrue(s.finished)
    }

    @Test fun skippingDoesNotCountAsListening() {
        val s = Synth(rate, prog(stage(200f, 204f, 600), stage(200f, 206f, 60)))
        render(s, 2f); s.skipStage(); render(s, 2f)
        assertEquals(1, s.stageIndex); assertTrue(s.playedSeconds in 3..4)
    }

    @Test fun holdLastKeepsPlaying() {
        val s = Synth(rate, prog(stage(200f, 204f, 5), hold = true))
        val b = render(s, 20f)
        assertFalse(s.finished); assertEquals(0.2, amp(b, 0, 200.0, 12f, 20f), 0.003)
    }

    @Test fun pauseFreezesTheClockAndDelayIsSilent() {
        val s = Synth(rate, prog(stage(200f, 204f, 60)), delaySeconds = 5)
        assertTrue(render(s, 4.9f).all { it == 0f }); assertEquals(1, s.delaySeconds)
        render(s, 3f); s.paused = true; render(s, 1f)
        val t = s.stageSeconds; render(s, 10f); assertEquals(t, s.stageSeconds)
    }

    @Test fun builtInProgramsAreValidAndLeaveHeadroom() {
        for (p in Programs.all) {
            for (st in p.stages) {
                assertTrue(p.id, st.layers.size in 1..Synth.MAX_LAYERS)
                assertTrue("${p.id}/${st.title} cues", st.cues.all { it.at < st.seconds } && st.cues == st.cues.sortedBy { it.at })
            }
            val loudest = p.stages.maxBy { s -> s.noise + s.layers.sumOf { it.gain.toDouble() }.toFloat() }
            val peak = render(Synth(rate, Program("x", "x", stages = listOf(loudest.copy(seconds = 60)))), 8f).maxOf { abs(it) }
            assertTrue("${p.id} peak $peak", peak < 0.9f)
        }
    }

    @Test fun everyStageHasAFocusLevelAndNoLevelIsSkippedOnTheWayUp() {
        for (p in Programs.all) {
            var at = Focus.AWAKE
            for (s in p.stages) {
                val f = Programs.focus(s)
                assertNotNull("${p.id}/${s.title}", f)
                assertTrue("${p.id}/${s.title} jumps from $at to $f", f!!.ordinal <= at.ordinal + 1)
                at = f
            }
            assertEquals("${p.id} ends awake", Focus.AWAKE, at)
        }
    }

    @Test fun patternsComeUpOnTheirDateUntilAnswered() {
        val start = java.util.GregorianCalendar(2027, 0, 31, 12, 0).timeInMillis
        val due = monthsAfter(start, 1)
        assertEquals(java.util.GregorianCalendar(2027, 1, 28, 12, 0).timeInMillis, due)
        val e = Entry(kind = Kind.SESSION, title = "Pattern", due = due, outcome = Outcome.OPEN)
        assertFalse(e.ready(due - 1)); assertTrue(e.ready(due))
        assertFalse(e.copy(outcome = Outcome.HIT).ready(due)); assertFalse(e.copy(due = null).ready(due))
    }

    @Test fun chanceMathMatchesKnownValues() {
        assertEquals(1.0, chanceOfAtLeast(0, 10), 1e-9)
        assertEquals(0.25, chanceOfAtLeast(1, 1), 1e-9)
        assertEquals(0.0781, chanceOfAtLeast(5, 10), 0.0002)
        assertEquals(0.0409, chanceOfAtLeast(9, 20), 0.0002)
    }
}

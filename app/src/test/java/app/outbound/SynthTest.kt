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

    private fun noise(sound: Noise, tone: Float = 0f) =
        Program("n", "n", stages = listOf(Stage("n", 120, listOf(Layer(200f, 204f, tone)), 1f, 0, sound = sound)))
    private fun rms(b: FloatArray, from: Float, to: Float): Double {
        val a = (from * rate).toInt(); val z = (to * rate).toInt()
        var s = 0.0; for (i in a until z) s += b[i * 2].toDouble() * b[i * 2]
        return sqrt(s / (z - a))
    }

    @Test fun backgroundsAreTheSameInBothEarsAndAboutAsLoudAsPink() {
        val pink = rms(render(Synth(rate, noise(Noise.PINK)), 60f), 4f, 60f)
        for (n in Noise.entries) {
            val b = render(Synth(rate, noise(n)), 60f)
            for (i in 0 until b.size / 2) assertEquals(b[i * 2], b[i * 2 + 1], 0f)
            val db = 20 * log10(rms(b, 4f, 60f) / pink)
            println("$n $db dB against pink, peak ${b.maxOf { abs(it) }}")
            assertTrue("$n $db dB", abs(db) < 2.5)
        }
    }

    @Test fun backgroundsAddNoToneAndLeaveTheBeatAlone() {
        for (n in Noise.entries) {
            val b = render(Synth(rate, noise(n)), 44f)
            // Average many short windows: a real tone would stand far above its neighbours.
            val power = (60..1000 step 20).map { f -> (0 until 40).sumOf { k -> amp(b, 0, f.toDouble(), 4f + k, 4.2f + k).pow(2) } }
            for (i in 2 until power.size - 2) {
                val near = (power[i - 2] + power[i - 1] + power[i + 1] + power[i + 2]) / 4
                assertTrue("$n stands out at ${60 + i * 20} Hz: ${power[i] / near}", power[i] / near < 3)
            }
            val t = render(Synth(rate, noise(n, 1f)), 34f)
            assertEquals("$n left", 0.2, amp(t, 0, 200.0, 4f, 34f), 0.006); assertEquals("$n right", 0.2, amp(t, 1, 204.0, 4f, 34f), 0.006)
            assertTrue("$n leak", amp(t, 0, 204.0, 4f, 34f) < 0.006 && amp(t, 1, 200.0, 4f, 34f) < 0.006)
        }
    }

    @Test fun wavesSwellSlowlyAndChangingTheSoundFadesOver() {
        val b = render(Synth(rate, noise(Noise.WAVES)), 60f)
        val level = (4 until 60).map { 20 * log10(rms(b, it.toFloat(), it + 1f)) }
        println("waves dB per second: " + level.joinToString(" ") { it.roundToInt().toString() })
        assertTrue("range ${level.max() - level.min()}", level.max() - level.min() in 7.0..18.0)
        val s = Synth(rate, noise(Noise.DEEP)); val a = render(s, 5f)
        s.edit(noise(Noise.PINK).stages[0]); val c = render(s, 4f)
        val before = rms(a, 4.9f, 5f)
        assertTrue("no sudden jump", rms(c, 0f, 0.1f) in before / 2..before * 2)
        assertEquals(rms(render(Synth(rate, noise(Noise.PINK)), 9f), 7.5f, 9f), rms(c, 2.5f, 4f), 0.01)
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
            for (n in Noise.entries) {
                val peak = render(Synth(rate, Program("x", "x", stages = listOf(loudest.copy(seconds = 60, sound = n)))), 14f).maxOf { abs(it) }
                assertTrue("${p.id} $n peak $peak", peak < 0.9f)
            }
        }
    }

    @Test fun volumesChangeOnlyTheirOwnPart() {
        fun run(tones: Float, noise: Float) = render(Synth(rate, Program("t", "t", stages = listOf(Stage("s", 60, listOf(Layer(200f, 204f, 1f)), 0.3f, 0)))).also { it.mix(tones, noise) }, 14f)
        val full = amp(run(1f, 1f), 0, 200.0, 4f, 14f)
        assertEquals(full / 4, amp(run(0.25f, 1f), 0, 200.0, 4f, 14f), 0.004)
        assertEquals(full, amp(run(1f, 0f), 0, 200.0, 4f, 14f), 0.004)
        fun level(b: FloatArray) = kotlin.math.sqrt(b.drop(b.size / 2).sumOf { (it * it).toDouble() } / (b.size / 2))
        assertEquals(2.0, level(run(0f, 2f)) / level(run(0f, 1f)), 0.05)
        assertEquals(0.0, level(run(0f, 0f)), 1e-6)
    }
    @Test fun loudestMixNeverClips() {
        for (n in Noise.entries) for (level in listOf(0.35f, 1f)) {
            val s = Synth(rate, Program("t", "t", stages = listOf(Stage("s", 60, List(6) { Layer(200f + 90 * it, 204f + 90 * it, 1f) }, level, 0, sound = n))))
            s.mix(1f, Synth.MAX_NOISE)
            val peak = render(s, 30f).maxOf { abs(it) }
            assertTrue("$n $level peak $peak", peak < 0.95f)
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

    @Test fun everyStageIsExplainedForBeginners() {
        for (p in Programs.all) for (s in p.stages) assertNotNull("${p.id}/${s.title}", Notes.of(p, s))
    }

    @Test fun chanceMathMatchesKnownValues() {
        assertEquals(1.0, chanceOfAtLeast(0, 10), 1e-9)
        assertEquals(0.25, chanceOfAtLeast(1, 1), 1e-9)
        assertEquals(0.0781, chanceOfAtLeast(5, 10), 0.0002)
        assertEquals(0.0409, chanceOfAtLeast(9, 20), 0.0002)
    }

    @Test fun numbersFollowTheSuggestedOrderAndSamplesHoldTheChosenSound() {
        assertNull(Programs.number(Programs.first)); assertNull(Programs.number(Programs.walk))
        assertEquals(1, Programs.number(Programs.signal))
        assertEquals(300, Programs.first.seconds)
        for (p in Programs.journeys) Programs.sample(p, Noise.WIND).let { assertTrue(it.holdLast); assertEquals(Noise.WIND, it.stages.single().sound); assertEquals(Programs.deepest(p), Programs.deepest(it)) }
    }

    @Test fun balanceOnlyTurnsDownAndNeverClicks() {
        for (b in -BALANCE_MAX..BALANCE_MAX) { val (l, r) = earGains(b); assertEquals(1f, maxOf(l, r)); assertTrue(minOf(l, r) >= 0.099f) }
        assertTrue(earGains(5).first < 1f); assertTrue(earGains(-5).second < 1f)
        val ears = Ears(); val n = 2400
        fun ones() = FloatArray(2 * n) { if (it % 2 == 0) 1f else -1f }
        var last = ones().also { ears.apply(it, n, 0, false) }
        assertArrayEquals(ones(), last, 0f)
        for ((b, m) in listOf(BALANCE_MAX to false, -BALANCE_MAX to false, 0 to true, 0 to false)) {
            val x = ones().also { ears.apply(it, n, b, m) }
            for (ch in 0..1) {
                assertTrue(abs(x[ch] - last[2 * n - 2 + ch]) < 0.002f)
                for (i in 1 until n) assertTrue(abs(x[2 * i + ch] - x[2 * i - 2 + ch]) < 0.002f)
            }
            last = x
        }
    }

    @Test fun oneEarGetsBothTones() {
        val s = Synth(rate, prog(stage(200f, 210f, 60))); val x = render(s, 6f); Ears().apply(x, x.size / 2, 0, true)
        for (ch in 0..1) { val a = amp(x, ch, 200.0, 4f, 6f); val b = amp(x, ch, 210.0, 4f, 6f); assertTrue(a > 0.05); assertEquals(a, b, a * 0.05) }
        assertTrue(x.all { abs(it) < 1f })
    }
}

package app.outbound

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders a program to interleaved stereo floats. Pure Kotlin with no Android types, so it is unit-tested.
 *
 * Oscillators keep their phase through every change, so stage changes, skips and live edits never click.
 */
class Synth(
    private val rate: Int,
    private val program: Program,
    /** Plays the left tone in both ears: same sound, no beat. Used for blind sessions. */
    private val sham: Boolean = false,
    delaySeconds: Int = 0,
) {
    private class Voice {
        var phaseL = 0.0; var phaseR = 0.0
        var l = 0f; var r = 0f; var g = 0f
        var fromL = 0f; var fromR = 0f; var fromG = 0f
    }

    private class Pink(seed: Int) {
        private val rnd = Random(seed)
        private var b0 = 0f; private var b1 = 0f; private var b2 = 0f
        fun next(): Float { // Paul Kellet's economy filter
            val w = rnd.nextFloat() * 2 - 1
            b0 = 0.99765f * b0 + w * 0.0990460f
            b1 = 0.96300f * b1 + w * 0.2965164f
            b2 = 0.57000f * b2 + w * 1.0526913f
            return (b0 + b1 + b2 + w * 0.1848f) * 0.16f
        }
    }

    /**
     * Pink noise shaped into each [Noise]. Everything moves far slower than the slowest beat, filters are too wide
     * to ring like a tone, and both ears get the same signal, so the only difference between them is the tones.
     */
    private inner class Background {
        private val pink = Pink(1)
        private val rnd = Random(7)
        private val weight = FloatArray(Noise.entries.size)
        private var started = false
        private val low = FloatArray(Noise.entries.size)
        private val gain = FloatArray(Noise.entries.size)
        private var breath = 0.0
        private var waveAt = 0f; private var waveLength = 11f; private var wavePeak = 1f
        private var gustAt = 0f; private var gustLength = 4f; private var gustFrom = 0.4f; private var gustTo = 0.6f

        private fun ease(x: Float) = x * x * (3 - 2 * x)

        fun fill(buf: FloatArray, n: Int, sound: Noise) {
            val dt = n.toFloat() / rate
            breath += 2 * PI * 0.07 * dt
            // A wave builds slowly, breaks, and drains fast. Lengths follow the openings of the Wave III tapes.
            waveAt += dt
            if (waveAt >= waveLength) { waveAt = 0f; waveLength = 8f + rnd.nextFloat() * 8f; wavePeak = 0.75f + rnd.nextFloat() * 0.25f }
            val top = waveLength - 2.5f
            val wave = wavePeak * if (waveAt < top) ease(waveAt / top) else ease(1 - (waveAt - top) / 2.5f)
            gustAt += dt
            if (gustAt >= gustLength) { gustAt = 0f; gustLength = 3f + rnd.nextFloat() * 5f; gustFrom = gustTo; gustTo = rnd.nextFloat() }
            val gust = gustFrom + (gustTo - gustFrom) * ease(gustAt / gustLength)

            buf.fill(0f, 0, n)
            for (i in 0 until n) dry[i] = pink.next()
            for (s in Noise.entries) {
                val k = s.ordinal
                val w0 = weight[k]
                val goal = if (s == sound) 1f else 0f
                weight[k] = if (!started) goal else if (goal > w0) min(goal, w0 + dt / 2) else max(goal, w0 - dt / 2)
                val cutoff = when (s) { Noise.PINK -> 0f; Noise.WAVES -> 500f + 5500f * wave; Noise.WIND -> 250f + 750f * gust; Noise.DEEP -> 180f }
                val g = weight[k] * when (s) {
                    Noise.PINK -> 0.8f + 0.2f * sin(breath).toFloat()
                    Noise.WAVES -> 0.45f + 1.0f * wave
                    Noise.WIND -> 0.6f + 1.1f * gust
                    Noise.DEEP -> 1.5f
                }
                val g0 = if (started) gain[k] else g
                gain[k] = g
                if (g0 == 0f && g == 0f) { low[k] = 0f; continue }
                val c = if (s == Noise.PINK) 1f else 1f - kotlin.math.exp(-2 * PI.toFloat() * cutoff / rate)
                var y = low[k]
                for (i in 0 until n) { y += c * (dry[i] - y); buf[i] += y * (g0 + (g - g0) * i / n) }
                low[k] = y
            }
            started = true
        }
        private val dry = FloatArray(BLOCK)
    }

    private val voices = Array(MAX_LAYERS) { Voice() }
    private val background = Background(); private val hiss = FloatArray(BLOCK)
    private var noise = 0f; private var fromNoise = 0f
    private var master = 0f
    private var glideFrames = 1L
    private var stageFrame = 0L
    private var played = 0L
    private var delayFrames = delaySeconds.toLong() * rate
    private val fadeOutSeconds = min(12f, program.seconds / 6f)

    @Volatile var stageIndex = 0; private set
    @Volatile var finished = false; private set
    @Volatile var paused = false
    @Volatile private var stopping = false
    /** The user's own mix, 1 being as designed. Changes are smoothed, so sliders can move while it plays. */
    @Volatile private var toneGoal = 1f
    @Volatile private var noiseGoal = 1f
    private var toneMix = 1f; private var noiseMix = 1f
    @Volatile private var skip = false
    /** When set, replaces the current stage's sound. Used by the Lab to edit while listening. */
    @Volatile private var live: Stage? = null
    private var liveApplied: Stage? = null

    val stageSeconds get() = (stageFrame / rate).toInt()
    /** Time actually heard, whatever was skipped. */
    val playedSeconds get() = (played / rate).toInt()
    val delaySeconds get() = ((delayFrames + rate - 1) / rate).toInt()

    init { beginStage(program.stages[0], 0f) }

    fun stop() { stopping = true }
    fun skipStage() { skip = true }
    fun edit(stage: Stage) { live = stage }
    fun mix(tones: Float, noise: Float) {
        toneGoal = tones.coerceIn(0f, 1f); noiseGoal = noise.coerceIn(0f, MAX_NOISE)
        if (played == 0L) { toneMix = toneGoal; noiseMix = noiseGoal }
    }

    private fun current() = liveApplied ?: program.stages[stageIndex]

    private fun beginStage(s: Stage, glideSeconds: Float) {
        voices.forEachIndexed { i, v ->
            s.layers.getOrNull(i)?.let { t ->
                if (v.g < 0.001f) { v.l = t.left; v.r = if (sham) t.left else t.right }
            }
            v.fromL = v.l; v.fromR = v.r; v.fromG = v.g
        }
        fromNoise = noise
        glideFrames = max(1L, (glideSeconds * rate).toLong())
        stageFrame = 0
    }

    fun render(out: FloatArray, frames: Int) {
        var done = 0
        while (done < frames) {
            val n = min(BLOCK, frames - done)
            block(out, done * 2, n)
            done += n
        }
    }

    private fun block(out: FloatArray, offset: Int, n: Int) {
        if (stopping && (delayFrames > 0 || master <= 0f)) finished = true
        if (skip && delayFrames > 0) { delayFrames = 0; skip = false }
        if (finished || (paused && master <= 0f)) { out.fill(0f, offset, offset + n * 2); return }
        if (delayFrames > 0) {
            out.fill(0f, offset, offset + n * 2)
            delayFrames = max(0, delayFrames - n)
            return
        }

        live?.let { if (it !== liveApplied) { liveApplied = it; beginStage(it, 0.12f) } }

        val lastStage = stageIndex == program.stages.lastIndex
        val length = program.stages[stageIndex].seconds.toLong() * rate
        val holding = liveApplied != null || (lastStage && program.holdLast)
        if (skip) {
            skip = false
            if (lastStage) stopping = true else { stageIndex++; beginStage(program.stages[stageIndex], 3f) }
        } else if (!holding && stageFrame >= length) {
            if (lastStage) { finished = true; out.fill(0f, offset, offset + n * 2); return }
            stageIndex++
            val next = program.stages[stageIndex]
            beginStage(next, min(next.glide, next.seconds).toFloat())
        }

        val s = current()
        val p = min(1f, (stageFrame + n).toFloat() / glideFrames)

        // Master envelope: quick for pause and stop, slow at the natural start and end.
        val endLeft = (program.stages[stageIndex].seconds - stageFrame.toFloat() / rate) / max(0.1f, fadeOutSeconds)
        val ceiling = if (lastStage && !holding) endLeft.coerceIn(0f, 1f) else 1f
        val masterFrom = master
        master = when {
            stopping -> max(0f, master - n / (1.5f * rate))
            paused -> max(0f, master - n / (0.3f * rate))
            else -> min(ceiling, master + n / (2.5f * rate))
        }

        val noiseFrom = noise
        noise = fromNoise + (s.noise - fromNoise) * p
        background.fill(hiss, n, s.sound)
        val step = min(1f, n / (0.05f * rate))
        // Many loud layers are scaled down together so the mix keeps its balance and never clips.
        val room = min(1f, MAX_GAIN / max(0.01f, s.layers.sumOf { it.gain.toDouble() }.toFloat()))
        // When the noise is turned up so far that both would not fit, both go down together and keep the chosen mix.
        val loudest = voices.sumOf { it.g.toDouble() }.toFloat() * TONE_SCALE * toneGoal + noise * NOISE_SCALE * noiseGoal * NOISE_PEAK
        val fit = min(1f, 0.9f / max(0.01f, loudest))
        val toneFrom = toneMix; toneMix += (toneGoal * fit - toneMix) * step
        val hissFrom = noiseMix; noiseMix += (noiseGoal * fit - noiseMix) * step

        for (i in 0 until n) {
            val m = masterFrom + (master - masterFrom) * i / n
            val ng = (noiseFrom + (noise - noiseFrom) * i / n) * (hissFrom + (noiseMix - hissFrom) * i / n) * NOISE_SCALE * m
            out[offset + i * 2] = hiss[i] * ng
            out[offset + i * 2 + 1] = hiss[i] * ng
        }
        voices.forEachIndexed { k, v ->
            val t = s.layers.getOrNull(k)
            if (t != null) {
                v.l = v.fromL + (t.left - v.fromL) * p
                v.r = v.fromR + ((if (sham) t.left else t.right) - v.fromR) * p
            }
            val g0 = v.g
            v.g = v.fromG + ((t?.gain ?: 0f) * room - v.fromG) * p
            if (g0 <= 0f && v.g <= 0f) return@forEachIndexed
            val dl = 2 * PI * v.l / rate
            val dr = 2 * PI * v.r / rate
            for (i in 0 until n) {
                val f = i.toFloat() / n
                val a = (g0 + (v.g - g0) * f) * (masterFrom + (master - masterFrom) * f) * (toneFrom + (toneMix - toneFrom) * f) * TONE_SCALE
                out[offset + i * 2] += (sin(v.phaseL) * a).toFloat()
                out[offset + i * 2 + 1] += (sin(v.phaseR) * a).toFloat()
                v.phaseL += dl; v.phaseR += dr
            }
            v.phaseL %= 2 * PI; v.phaseR %= 2 * PI
        }
        for (i in offset until offset + n * 2) out[i] = out[i].coerceIn(-0.95f, 0.95f)
        stageFrame += n
        played += n
    }

    companion object {
        const val MAX_LAYERS = 6
        const val BLOCK = 64
        const val MAX_GAIN = 2.6f
        const val TONE_SCALE = 0.2f
        const val NOISE_SCALE = 0.35f
        const val MAX_NOISE = 4f
        /** The highest sample any [Noise] reaches before scaling, measured over five minutes of each. */
        private const val NOISE_PEAK = 2f

        /** Slider positions to gains. Squared, because that is closer to how loudness is heard. */
        fun toneGain(percent: Int) = (percent / 100f).let { it * it }
        fun noiseGain(percent: Int) = (percent / 50f).let { it * it }
    }
}

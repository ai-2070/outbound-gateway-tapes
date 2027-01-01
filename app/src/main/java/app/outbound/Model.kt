package app.outbound

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

/** One tone pair: [left] Hz goes only to the left ear, [right] Hz only to the right. */
@Serializable
data class Layer(val left: Float, val right: Float, val gain: Float = 0.6f) {
    val beat get() = abs(right - left)
}

/** Every distinct beat in the mix, slowest first, such as "1.5 + 4 + 10". */
fun beats(layers: List<Layer>): String = layers.map { (it.beat * 2).roundToInt() / 2f }.distinct().sorted()
    .joinToString(" + ") { if (it % 1f == 0f) "%.0f".format(it) else "%.1f".format(it) }

/** A line spoken [at] seconds into a stage, if [Narrator] has a recording of it. Otherwise a note shown on the screen. */
@Serializable
data class Cue(val at: Int, val text: String)

/** The sound behind the tones. All of them are made from the same pink noise, with no recordings. */
enum class Noise(val label: String) { PINK("Pink"), WAVES("Waves"), WIND("Wind"), DEEP("Deep") }

@Serializable
data class Stage(
    val title: String,
    val seconds: Int,
    val layers: List<Layer>,
    /** Background noise level, 0..1. */
    val noise: Float = 0.25f,
    /** Seconds spent sliding from the previous stage's sound to this one's. */
    val glide: Int = 20,
    val cues: List<Cue> = emptyList(),
    /** Stays pink: saved Lab journeys leave the default out, so changing it would change them. New ones start with wind. */
    val sound: Noise = Noise.PINK,
)

@Serializable
data class Program(
    val id: String,
    val title: String,
    val summary: String = "",
    val stages: List<Stage>,
    /** Keep playing the last stage until the user stops it. */
    val holdLast: Boolean = false,
    /** Asks for a question or target before starting. Null means nothing to ask. */
    val ask: String? = null,
    val brief: String = "",
    /** A program whose session ends in a sealed-picture trial. */
    val sealedTarget: Boolean = false,
    /** Rated 0..10 before starting and again afterwards. Null means no rating. */
    val rate: String? = null,
    /** The answer to [ask] is a pattern: it is required, and checked against real life on a chosen date. */
    val pattern: Boolean = false,
    /** Uri of a recording to play instead of generated tones. Such a program has one stage without layers. */
    val tape: String? = null,
) {
    val seconds get() = stages.sumOf { it.seconds }
}

/** Monroe's Focus levels, in the order you pass through them. */
enum class Focus(val label: String, val meaning: String, val signs: String) {
    AWAKE("Awake", "Ordinary waking", "Monroe called this C-1."),
    F10("Focus 10", "Mind awake, body asleep", "The body feels heavy, numb or far away, and you are still alert."),
    F12("Focus 12", "Expanded awareness", "You feel bigger than your body, or the dark behind your eyes gains depth."),
    F15("Focus 15", "No time", "Very still. You could not say how long you have been there."),
    F21("Focus 21", "The bridge to elsewhere", "The edge of the physical. Images and presences may come on their own."),
}

fun band(beat: Float) = when {
    beat < 0.05f -> "no beat"
    beat < 4f -> "delta"
    beat < 8f -> "theta"
    beat < 13f -> "alpha"
    beat < 30f -> "beta"
    else -> "gamma"
}

fun hz(v: Float) = if (v >= 100) "%.1f".format(v) else "%.2f".format(v)

fun clock(s: Int): String =
    if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)

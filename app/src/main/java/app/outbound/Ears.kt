package app.outbound

import kotlin.math.abs
import kotlin.math.pow

/** Largest step of the balance setting, either way. Each step is 2 dB. */
const val BALANCE_MAX = 10

/** Left and right volume for a balance. One ear is turned down and the other never up, so nothing can get too loud. */
fun earGains(balance: Int): Pair<Float, Float> {
    val quieter = 10f.pow(-abs(balance.coerceIn(-BALANCE_MAX, BALANCE_MAX)) * 2 / 20f)
    return if (balance > 0) quieter to 1f else 1f to quieter
}

/** Fits finished stereo sound to the listener's hearing. Changes slide over one buffer, so moving the setting never clicks. */
class Ears {
    private var left = Float.NaN
    private var right = Float.NaN
    private var mix = 0f

    /** [mono] sends both tones to both ears, for people who hear with one. */
    fun apply(buffer: FloatArray, frames: Int, balance: Int, mono: Boolean) {
        val (l, r) = earGains(balance)
        val m = if (mono) 0.5f else 0f
        if (left.isNaN()) { left = l; right = r; mix = m }
        val dl = (l - left) / frames; val dr = (r - right) / frames; val dm = (m - mix) / frames
        for (i in 0 until frames) {
            left += dl; right += dr; mix += dm
            val a = buffer[2 * i]; val b = buffer[2 * i + 1]
            buffer[2 * i] = (a + (b - a) * mix) * left
            buffer[2 * i + 1] = (b + (a - b) * mix) * right
        }
        left = l; right = r; mix = m
    }
}

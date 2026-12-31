package app.outbound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import kotlin.concurrent.thread

/** Streams a [Synth] to the headphones on its own thread. [tick] runs on that thread every 50 ms. [mixed] follows the user's volumes. */
class Player(val synth: Synth, private val mixed: Boolean = true, private val tick: () -> Unit = {}, private val done: () -> Unit = {}) {
    @Volatile private var alive = true

    init {
        thread(name = "outbound-audio") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val format = AudioFormat.Builder().setSampleRate(RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
            val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
            val track = AudioTrack.Builder().setAudioFormat(format).setAudioAttributes(ATTRIBUTES)
                .setBufferSizeInBytes(maxOf(min * 2, RATE / 5 * 8)).build()
            val buffer = FloatArray(FRAMES * 2)
            val ears = Ears()
            try {
                track.play()
                while (alive && !synth.finished) {
                    val data = Store.data.value
                    if (mixed) synth.mix(Synth.toneGain(data.tones), Synth.noiseGain(data.noise))
                    synth.render(buffer, FRAMES)
                    ears.apply(buffer, FRAMES, data.balance, data.mono)
                    if (track.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING) < 0) break
                    tick()
                }
                track.stop()
            } finally {
                track.release()
                done()
            }
        }
    }

    fun kill() { alive = false }

    companion object {
        const val RATE = 48000
        private const val FRAMES = RATE / 20
        val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    }
}

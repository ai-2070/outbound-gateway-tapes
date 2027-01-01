package app.outbound

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import java.security.MessageDigest

/**
 * The voice. Every line is a recording in assets/voice, named after its text and made by tools/voice.py.
 * Text without a recording, such as a note typed in the Lab, is never spoken. Main thread only.
 */
class Narrator(private val context: Context) {
    private val waiting = ArrayDeque<String>()
    private var player: MediaPlayer? = null
    private var paused = false

    fun say(text: String) {
        if (!recorded(context, text)) return
        waiting += text
        if (player == null) next()
    }

    private fun next() {
        player?.release(); player = null
        val text = waiting.removeFirstOrNull() ?: return
        val p = MediaPlayer()
        try {
            p.setAudioAttributes(Player.ATTRIBUTES)
            context.assets.openFd("$FOLDER/${file(text)}").use { p.setDataSource(it) }
            p.setOnCompletionListener { next() }
            p.setOnErrorListener { _, what, extra -> Log.w("Outbound", "Voice error $what $extra"); next(); true }
            p.prepare()
        } catch (e: Exception) {
            Log.w("Outbound", "Could not play a line", e); p.release(); next(); return
        }
        player = p
        level()
        if (!paused) p.start()
    }

    /** Applies the chosen volume, also to the line being spoken. */
    fun level() { (Store.data.value.voice / 100f).let { player?.setVolume(it, it) } }

    fun pause(value: Boolean) {
        paused = value
        player?.let { if (value) it.pause() else it.start() }
    }

    fun stop() { waiting.clear(); player?.release(); player = null }

    /** So a new volume can be heard at once, since the next line may be minutes away. */
    fun sample() { if (player == null && !paused) say(SAMPLE) }

    companion object {
        const val FOLDER = "voice"
        const val SAMPLE = "Like this."
        @Volatile private var files: Set<String>? = null

        fun file(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
            .take(8).joinToString("") { "%02x".format(it) } + ".ogg"

        fun recorded(context: Context, text: String): Boolean {
            val all = files ?: context.assets.list(FOLDER).orEmpty().toSet().also { files = it }
            return file(text) in all
        }
        fun speaks(context: Context, p: Program) = p.stages.any { s -> s.cues.any { recorded(context, it.text) } }
        /** Text typed in the Lab. It is shown, not spoken. */
        fun note(context: Context, s: Stage) = s.cues.firstOrNull { !recorded(context, it.text) }
    }
}

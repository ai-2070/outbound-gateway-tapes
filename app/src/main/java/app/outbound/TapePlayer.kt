package app.outbound

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/** Plays one recording after an optional silent delay. Lives on the main thread. The service holds the wake lock. */
class TapePlayer(context: Context, uri: Uri, delaySeconds: Int, from: Int, private val tick: (TapePlayer) -> Unit, private val done: (failed: Boolean) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val media = MediaPlayer()
    private var delayMs = delaySeconds * 1000L
    private var heardMs = 0L
    private var last = SystemClock.elapsedRealtime()
    private var ready = false
    private var over = false

    var paused = false
        set(value) { field = value; if (ready && !over) { if (value) { if (media.isPlaying) media.pause() } else if (delayMs <= 0) media.start() } }
    val delay get() = ((delayMs + 999) / 1000).toInt()
    val heard get() = (heardMs / 1000).toInt()
    val position get() = if (ready && !over) media.currentPosition / 1000 else 0
    val length get() = if (ready && !over) media.duration / 1000 else 0

    private val loop = object : Runnable {
        override fun run() {
            if (over) return
            val now = SystemClock.elapsedRealtime(); val passed = now - last; last = now
            if (!paused) {
                if (delayMs > 0) { delayMs = maxOf(0, delayMs - passed); if (delayMs == 0L) media.start() } else heardMs += passed
            }
            balance()
            tick(this@TapePlayer)
            main.postDelayed(this, 250)
        }
    }

    init {
        media.setAudioAttributes(Player.ATTRIBUTES)
        media.setOnPreparedListener { ready = true; balance(); if (from > 0) media.seekTo(from * 1000L, MediaPlayer.SEEK_CLOSEST); last = SystemClock.elapsedRealtime(); if (delayMs <= 0 && !paused) media.start(); loop.run() }
        media.setOnCompletionListener { end(false) }
        media.setOnErrorListener { _, what, extra -> Log.e("TapePlayer", "error $what $extra"); end(true); true }
        try { media.setDataSource(context, uri); media.prepareAsync() }
        catch (e: Exception) { Log.e("TapePlayer", "Cannot open", e); main.post { end(true) } }
    }

    private fun balance() { val (l, r) = earGains(Store.data.value.balance); media.setVolume(l, r) }

    fun startNow() { if (ready && delayMs > 0) { delayMs = 0; if (!paused) media.start() } }
    fun jump(seconds: Int) = seek(position + seconds)
    fun seek(to: Int) { if (ready && !over && delayMs <= 0) media.seekTo((to * 1000L).coerceIn(0, maxOf(0L, media.duration - 1000L)), MediaPlayer.SEEK_CLOSEST) }
    fun stop() = end(false)

    private fun end(failed: Boolean) {
        if (over) return
        tick(this)
        release()
        done(failed)
    }

    fun release() { if (!over) { over = true; main.removeCallbacks(loop); media.release() } }
}

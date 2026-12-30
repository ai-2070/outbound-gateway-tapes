package app.outbound

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.util.UUID

/** Records what the user says mid-session and files it under the moment it was said. */
class Recorder(private val context: Context) {
    private var active: MediaRecorder? = null
    private var file: File? = null
    private var started = 0L
    private var from: Running? = null

    fun start(session: Running): Boolean {
        if (active != null) return true
        val f = File(Store.captures, "${UUID.randomUUID()}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(96000)
            r.setOutputFile(f.path)
            r.prepare(); r.start()
            active = r; file = f; from = session; started = SystemClock.elapsedRealtime()
            true
        } catch (e: Exception) {
            Log.e("Recorder", "Could not record", e); r.release(); f.delete(); false
        }
    }

    fun stop() {
        val r = active ?: return
        active = null
        val f = file!!; val s = from!!
        val seconds = ((SystemClock.elapsedRealtime() - started) / 1000).toInt()
        try {
            r.stop()
            Store.edit(s.entryId) { it.copy(captures = it.captures + Capture(f.name, if (s.program.tape != null) s.stageSeconds else s.elapsed, s.program.stages[s.stage].title, maxOf(1, seconds))) }
        } catch (e: RuntimeException) { f.delete() } // stopped before any audio arrived
        finally { r.release() }
    }
}

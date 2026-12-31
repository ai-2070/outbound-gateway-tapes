package app.outbound

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.speech.tts.TextToSpeech
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

/** What the screens need to know about the running session. */
data class Running(
    val entryId: String,
    val program: Program,
    val stage: Int = 0,
    val stageSeconds: Int = 0,
    val delay: Int = 0,
    val paused: Boolean = false,
    /** Seconds actually heard so far. */
    val elapsed: Int = 0,
)

/** The only door between the UI and the playback service. */
object Session {
    internal val state = MutableStateFlow<Running?>(null)
    val running = state.asStateFlow()
    /** Id of the session that just ended and still needs its debrief. */
    val ended = MutableStateFlow<String?>(null)

    internal class Request(val program: Program, val entry: Entry, val delay: Int)
    internal var request: Request? = null
    internal var service: SessionService? = null

    fun start(context: Context, program: Program, intent: String, delaySeconds: Int, blind: Boolean, before: Int?, months: Int? = null) {
        if (state.value != null) return
        val time = System.currentTimeMillis() + delaySeconds * 1000L
        val entry = Entry(
            kind = Kind.SESSION, title = program.title, intent = intent.trim(),
            time = time,
            due = months?.let { monthsAfter(time, it) }, outcome = if (months != null) Outcome.OPEN else null,
            sham = if (blind) java.security.SecureRandom().nextBoolean() else null,
            rate = program.rate, before = before,
            trial = if (program.sealedTarget) Pictures.newTrial() else null,
        )
        Store.add(entry)
        request = Request(program, entry, delaySeconds)
        state.value = Running(entry.id, program, delay = delaySeconds)
        context.startForegroundService(Intent(context, SessionService::class.java))
    }

    fun togglePause() { service?.togglePause() }
    fun skip() { service?.skip() }
    /** Tapes only. */
    fun jump(seconds: Int) { service?.tape?.jump(seconds) }
    fun stop() { service?.finish() }
    /** Lets the user hear the voice at the volume just chosen, since the next prompt may be minutes away. */
    fun tryVoice() { service?.tryVoice() }
}

class SessionService : Service(), TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private var player: Player? = null
    internal val synth get() = player?.synth
    internal var tape: TapePlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingCue: String? = null
    private var wake: PowerManager.WakeLock? = null
    private var intentText = ""
    private var cueStage = -1
    private var cueNext = 0

    private val focus by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(Player.ATTRIBUTES)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener({ change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) setPaused(true)
            }, main).build()
    }
    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = setPaused(true)
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PAUSE -> togglePause()
            STOP -> finish()
            else -> begin()
        }
        return START_NOT_STICKY
    }

    private fun begin() {
        channel()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, notification(), type) else startForeground(1, notification())
        val req = Session.request
        Session.request = null
        if (req == null) { if (player == null && tape == null) stopSelf(); return }
        Session.service = this
        intentText = req.entry.intent

        if (Build.VERSION.SDK_INT >= 33) registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), RECEIVER_NOT_EXPORTED)
        else registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        wake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "outbound:session").apply { acquire(24 * 3600_000L) }
        audio.requestAudioFocus(focus)
        if (req.program.tape != null) {
            tape = TapePlayer(this, Uri.parse(req.program.tape), req.delay, { p ->
                Session.state.update { r ->
                    r?.copy(program = r.program.copy(stages = listOf(r.program.stages[0].copy(seconds = p.length))),
                        stageSeconds = p.position, delay = p.delay, paused = p.paused, elapsed = p.heard)
                }
            }) { failed ->
                if (failed) Toast.makeText(this, "This recording could not be played.", Toast.LENGTH_LONG).show()
                ended(req.entry.id)
            }
            return
        }
        if (Store.data.value.speech && req.program.stages.any { it.cues.isNotEmpty() }) tts = TextToSpeech(this, this)

        val synth = Synth(Player.RATE, req.program, req.entry.sham == true, req.delay)
        player = Player(synth, tick = { tick(synth, req.program) }, done = { main.post { ended(req.entry.id) } })
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        main.post {
            tts?.apply {
                if (isLanguageAvailable(Locale.getDefault()) < 0 || Locale.getDefault().language != "en") language = Locale.US
                setSpeechRate(0.82f); setPitch(0.88f)
                setAudioAttributes(Player.ATTRIBUTES)
                ttsReady = true
                pendingCue?.let { say(it) }; pendingCue = null
            }
        }
    }

    private fun say(text: String) {
        val spoken = text.replace("{intent}", intentText).trim()
        val level = Store.data.value.voice
        if (spoken.isEmpty() || level == 0) return
        val volume = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, level / 100f) }
        tts?.speak(spoken, TextToSpeech.QUEUE_ADD, volume, "cue")
    }

    fun tryVoice() { if (ttsReady && tts?.isSpeaking == false && synth?.paused == false) say("Like this.") }

    /** Audio thread. */
    private fun tick(s: Synth, p: Program) {
        val stage = s.stageIndex; val sec = s.stageSeconds; val delay = s.delaySeconds
        Session.state.update { r ->
            if (r == null) null else r.copy(stage = stage, stageSeconds = sec, delay = delay, paused = s.paused, elapsed = s.playedSeconds)
        }
        if (delay > 0 || s.paused) return
        if (stage != cueStage) {
            if (cueStage >= 0) main.post { tts?.stop() }
            cueStage = stage; cueNext = 0
        }
        val cue = p.stages[stage].cues.getOrNull(cueNext) ?: return
        if (sec >= cue.at) {
            cueNext++
            main.post { if (ttsReady) say(cue.text) else pendingCue = cue.text }
        }
    }

    fun togglePause() { (tape?.paused ?: synth?.paused)?.let { setPaused(!it) } }
    fun skip() { tape?.startNow() ?: synth?.skipStage() }

    private fun setPaused(value: Boolean) {
        val t = tape; val s = synth
        if ((t?.paused ?: s?.paused ?: return) == value) return
        if (t != null) t.paused = value else s?.paused = value
        if (value) tts?.stop() else audio.requestAudioFocus(focus)
        Session.state.update { it?.copy(paused = value) }
        getSystemService(NotificationManager::class.java).notify(1, notification())
    }

    fun finish() { tape?.stop(); tts?.stop(); synth?.let { it.paused = false; it.stop() } }

    private fun ended(id: String) {
        val r = Session.state.value
        val heard = if (r == null || r.delay > 0) 0 else r.elapsed
        val entry = Store.entry(id)
        if (entry != null) {
            // Something stopped within the first minute with nothing said was a false start, not a session.
            if (heard < 60 && entry.captures.isEmpty()) Store.delete(id)
            else { Store.edit(id) { it.copy(seconds = heard) }; Session.ended.value = id }
        }
        Session.state.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (player != null || tape != null) {
            player?.kill(); tape?.release()
            unregisterReceiver(unplugged)
            audio.abandonAudioFocusRequest(focus)
        }
        wake?.let { if (it.isHeld) it.release() }
        tts?.shutdown()
        if (Session.service === this) Session.service = null
        super.onDestroy()
    }

    private fun channel() = getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel("session", "Running session", NotificationManager.IMPORTANCE_LOW))

    private fun notification(): Notification {
        fun action(name: String) = PendingIntent.getService(this, name.hashCode(), Intent(this, SessionService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE)
        val r = Session.state.value
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "session").setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(r?.program?.title ?: "Outbound")
            .setContentText(if (r?.paused == true) "Paused" else "Session running")
            .setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null, if (r?.paused == true) "Resume" else "Pause", action(PAUSE)).build())
            .addAction(Notification.Action.Builder(null, "End", action(STOP)).build())
            .build()
    }

    private companion object { const val PAUSE = "pause"; const val STOP = "stop" }
}

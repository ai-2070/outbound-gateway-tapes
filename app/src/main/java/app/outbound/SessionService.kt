package app.outbound

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.*
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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

    internal class Request(val program: Program, val entry: Entry, val delay: Int, val from: Int)
    internal var request: Request? = null
    internal var service: SessionService? = null

    fun start(context: Context, program: Program, intent: String, delaySeconds: Int, blind: Boolean, before: Int?, months: Int? = null, from: Int = 0) {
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
        request = Request(program, entry, delaySeconds, from)
        state.value = Running(entry.id, program, delay = delaySeconds)
        context.startForegroundService(Intent(context, SessionService::class.java))
    }

    fun togglePause() { service?.togglePause() }
    fun skip() { service?.skip() }
    /** Tapes only. */
    fun jump(seconds: Int) { service?.move { it.jump(seconds) } }
    /** Tapes only. */
    fun seek(to: Int) { service?.move { it.seek(to) } }
    fun stop() { service?.finish() }
    fun voiceLevel() { service?.guide?.level() }
    fun tryVoice() { service?.guide?.sample() }
}

class SessionService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private var player: Player? = null
    internal val synth get() = player?.synth
    internal var tape: TapePlayer? = null
    internal var guide: Narrator? = null
    /** Tapes only: the lock screen player, and the buttons on headphones. */
    private var media: MediaSession? = null
    private var shown: Any? = null
    private var saved = 0
    private var moved = false
    private var wake: PowerManager.WakeLock? = null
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

        if (Build.VERSION.SDK_INT >= 33) registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), RECEIVER_NOT_EXPORTED)
        else registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        wake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "outbound:session").apply { acquire(24 * 3600_000L) }
        audio.requestAudioFocus(focus)
        if (req.program.tape != null) {
            media = controls(req.program.title)
            saved = req.from
            tape = TapePlayer(this, Uri.parse(req.program.tape), req.delay, req.from, { p ->
                Session.state.update { r ->
                    r?.copy(program = r.program.copy(stages = listOf(r.program.stages[0].copy(seconds = p.length))),
                        stageSeconds = p.position, delay = p.delay, paused = p.paused, elapsed = p.heard)
                }
                // So the place is not lost if the phone dies.
                if (kotlin.math.abs(p.position - saved) >= 60) keep(p)
                publish(p)
            }) { failed ->
                if (failed) Toast.makeText(this, "This recording could not be played.", Toast.LENGTH_LONG).show()
                ended(req.entry.id)
            }
            return
        }
        if (Store.data.value.speech) guide = Narrator(this)

        val synth = Synth(Player.RATE, req.program, req.entry.sham == true, req.delay)
        player = Player(synth, tick = { tick(synth, req.program) }, done = { main.post { ended(req.entry.id) } })
    }

    /** Audio thread. */
    private fun tick(s: Synth, p: Program) {
        val stage = s.stageIndex; val sec = s.stageSeconds; val delay = s.delaySeconds
        Session.state.update { r ->
            if (r == null) null else r.copy(stage = stage, stageSeconds = sec, delay = delay, paused = s.paused, elapsed = s.playedSeconds)
        }
        if (delay > 0 || s.paused) return
        if (stage != cueStage) {
            if (cueStage >= 0) main.post { guide?.stop() }
            cueStage = stage; cueNext = 0
        }
        val cue = p.stages[stage].cues.getOrNull(cueNext) ?: return
        if (sec >= cue.at) {
            cueNext++
            main.post { guide?.say(cue.text) }
        }
    }

    fun togglePause() { (tape?.paused ?: synth?.paused)?.let { setPaused(!it) } }
    fun skip() { tape?.startNow() ?: synth?.skipStage() }

    private fun setPaused(value: Boolean) {
        val t = tape; val s = synth
        if ((t?.paused ?: s?.paused ?: return) == value) return
        if (t != null) { t.paused = value; if (value) keep(t) } else s?.paused = value
        guide?.pause(value)
        if (!value) audio.requestAudioFocus(focus)
        Session.state.update { it?.copy(paused = value) }
        t?.let(::publish)
        getSystemService(NotificationManager::class.java).notify(1, notification())
    }

    fun move(change: (TapePlayer) -> Unit) { tape?.let { change(it); moved = true; shown = null; publish(it) } }

    private fun keep(p: TapePlayer) {
        val key = Session.state.value?.program?.id ?: return
        if (!Marks.counts(p.heard, moved, p.position, p.length)) return
        saved = p.position
        Store.mark(key) { Marks.playing(it, saved, p.length, System.currentTimeMillis()) }
    }

    private fun controls(title: String) = MediaSession(this, "outbound").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = setPaused(false)
            override fun onPause() = setPaused(true)
            override fun onStop() = finish()
            override fun onSeekTo(pos: Long) = move { it.seek((pos / 1000).toInt()) }
            override fun onRewind() = move { it.jump(-30) }
            override fun onFastForward() = move { it.jump(30) }
        })
        setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).build())
        isActive = true
    }

    /** Tells the lock screen where the tape is. It counts on by itself, so this is only needed when something changes. */
    private fun publish(p: TapePlayer) {
        val m = media ?: return
        val now = listOf(p.paused, p.length, p.delay > 0)
        if (now == shown) return
        shown = now
        m.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, Session.state.value?.program?.title)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, p.length * 1000L).build())
        val still = p.paused || p.delay > 0
        m.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_REWIND or PlaybackState.ACTION_FAST_FORWARD or PlaybackState.ACTION_STOP)
            .setState(if (still) PlaybackState.STATE_PAUSED else PlaybackState.STATE_PLAYING, p.position * 1000L, if (still) 0f else 1f).build())
        getSystemService(NotificationManager::class.java).notify(1, notification())
    }

    fun finish() { tape?.stop(); guide?.stop(); guide = null; synth?.let { it.paused = false; it.stop() } }

    private fun ended(id: String) {
        val r = Session.state.value
        val heard = if (r == null || r.delay > 0) 0 else r.elapsed
        if (r?.program?.tape != null && r.delay == 0) {
            val at = r.stageSeconds; val length = r.program.stages[0].seconds
            if (Marks.counts(heard, moved, at, length)) Store.mark(r.program.id) { Marks.stopped(it, at, length, System.currentTimeMillis()) }
        }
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
            player?.kill(); tape?.release(); media?.release()
            unregisterReceiver(unplugged)
            audio.abandonAudioFocusRequest(focus)
        }
        wake?.let { if (it.isHeld) it.release() }
        guide?.stop()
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
            .addAction(Notification.Action.Builder(icon(if (r?.paused == true) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause), if (r?.paused == true) "Resume" else "Pause", action(PAUSE)).build())
            .addAction(Notification.Action.Builder(icon(android.R.drawable.ic_menu_close_clear_cancel), "End", action(STOP)).build())
            .apply { media?.let { setStyle(Notification.MediaStyle().setMediaSession(it.sessionToken).setShowActionsInCompactView(0, 1)) } }
            .build()
    }

    private fun icon(id: Int) = android.graphics.drawable.Icon.createWithResource(this, id)

    private companion object { const val PAUSE = "pause"; const val STOP = "stop" }
}

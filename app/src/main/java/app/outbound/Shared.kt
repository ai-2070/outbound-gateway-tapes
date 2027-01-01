package app.outbound

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.util.UUID

/** A Lab journey as a small file that anyone with the app can open. It holds the journey, its names and its notes, and nothing else. */
object Shared {
    private const val VERSION = 1
    private const val LIMIT = 512 * 1024
    private const val STAGES = 100
    private const val CUES = 60
    const val LOW = 20f
    const val HIGH = 1200f

    // The field keeps its first name, or files shared earlier could not be opened.
    @Serializable private class Packet(val outbound: Int, val signal: Program)
    // Everything is written out, so a default that changes later does not change journeys already shared.
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** A file another app asked us to open. */
    val incoming = MutableStateFlow<Uri?>(null)

    fun write(p: Program): String = json.encodeToString(Packet.serializer(), Packet(VERSION, p.copy(id = "shared", tape = null)))

    /** Throws if this is not a journey. The result always has a new id, so it can never replace one of the user's own. */
    fun read(text: String): Program {
        val packet = json.decodeFromString(Packet.serializer(), text)
        require(packet.outbound in 1..VERSION) { "Made by a newer version" }
        return clean(packet.signal)
    }

    fun read(input: InputStream): Program {
        val buffer = ByteArray(LIMIT + 1); var n = 0
        while (n < buffer.size) { val r = input.read(buffer, n, buffer.size - n); if (r < 0) break; n += r }
        require(n <= LIMIT) { "Too large for a journey" }
        return read(buffer.decodeToString(0, n))
    }

    /** The file comes from a stranger: every value is held to what the Lab itself allows. */
    private fun clean(p: Program): Program {
        val stages = p.stages.take(STAGES).mapNotNull { s ->
            val layers = s.layers.take(Synth.MAX_LAYERS).map { Layer(it.left.coerceIn(LOW, HIGH), it.right.coerceIn(LOW, HIGH), it.gain.coerceIn(0f, 1f)) }
            if (layers.isEmpty()) return@mapNotNull null
            val seconds = s.seconds.coerceIn(10, 8 * 3600)
            s.copy(title = line(s.title, 60), seconds = seconds, layers = layers, noise = s.noise.coerceIn(0f, 1f), glide = s.glide.coerceIn(0, seconds),
                cues = s.cues.filter { it.at in 0 until seconds }.sortedBy { it.at }.take(CUES).map { Cue(it.at, tidy(it.text, 600)) }.filter { it.text.isNotBlank() })
        }
        require(stages.isNotEmpty()) { "No sound in it" }
        return Program(UUID.randomUUID().toString(), line(p.title, 80).ifBlank { "Shared journey" }, line(p.summary, 300), stages, p.holdLast, p.ask?.let { line(it, 200) }, tidy(p.brief, 2000), rate = p.rate?.let { line(it, 200) }, pattern = p.pattern && p.ask != null)
    }

    /** Without characters that could hide or reorder text. */
    private fun tidy(s: String, max: Int) = s.filter { it == '\n' || !(it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt()) }.take(max).trim()
    private fun line(s: String, max: Int) = tidy(s.replace('\n', ' '), max)

    fun fileName(p: Program) = p.title.map { if (it.isLetterOrDigit() || it == '-') it else ' ' }.joinToString("").trim().replace(Regex(" +"), " ").take(50).trim().ifBlank { "Journey" } + ".outbound.json"

    fun send(context: Context, p: Program): Intent {
        val folder = File(context.cacheDir, "signals").apply { deleteRecursively(); mkdirs() }
        val file = File(folder, fileName(p)).apply { writeText(write(p)) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.signals", file)
        return Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, p.title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share journey")
    }

    /** What another app handed over, if it can be a journey. Only content links: a file link could point at anything. */
    fun from(intent: Intent?): Uri? = when (intent?.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> @Suppress("DEPRECATION") (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        else -> null
    }?.takeIf { it.scheme == "content" }
}

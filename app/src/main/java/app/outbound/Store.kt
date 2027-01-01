package app.outbound

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

enum class Kind(val label: String) { SESSION("Session"), SYNC("Synchronicity"), DREAM("Dream"), PREDICTION("Prediction") }
enum class Outcome { OPEN, HIT, MISS }

@Serializable data class Capture(val file: String, val at: Int, val stage: String, val seconds: Int)
@Serializable data class Trial(val target: String, val options: List<String>, val locked: Boolean = false, val pick: String? = null) {
    val hit get() = pick == target
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Entry(
    @EncodeDefault val id: String = UUID.randomUUID().toString(),
    val kind: Kind,
    /** Always written: left out as a default, it would come back as the time of reading. */
    @EncodeDefault val time: Long = System.currentTimeMillis(),
    val title: String,
    val text: String = "",
    val intent: String = "",
    val seconds: Int = 0,
    val captures: List<Capture> = emptyList(),
    /** 0..10, how far from ordinary the session felt. */
    val depth: Int? = null,
    /** Null for a normal session; otherwise a blind session, true when there was no beat. */
    val sham: Boolean? = null,
    val trial: Trial? = null,
    val outcome: Outcome? = null,
    /** What was rated before and after, such as "How much does it bother you?" */
    val rate: String? = null,
    val before: Int? = null,
    val after: Int? = null,
    /** When a pattern should be checked against what really happened. */
    val due: Long? = null,
    val symbols: List<Symbol> = emptyList(),
    /** Written down later, with a date the user picked. */
    val remembered: Boolean = false,
) {
    fun ready(now: Long) = due != null && due <= now && outcome == Outcome.OPEN
}

fun monthsAfter(time: Long, months: Int): Long =
    java.util.Calendar.getInstance().apply { timeInMillis = time; add(java.util.Calendar.MONTH, months) }.timeInMillis

@Serializable
data class Data(
    val entries: List<Entry> = emptyList(),
    val programs: List<Program> = emptyList(),
    val speech: Boolean = true,
    val introSeen: Boolean = false,
    /** Folder the user chose for their own recordings and manuals. */
    val tapesFolder: String? = null,
    /** How far the user is with each recording. See [Marks]. */
    val marks: Map<String, Mark> = emptyMap(),
    /** Background for the built-in journeys. Lab journeys set their own, stage by stage. */
    val sound: Noise = Noise.WIND,
    /** Show what each stage asks for on a journey's start page. */
    /** What each symbol means to the user, by [Symbol.key]. */
    val meanings: Map<String, String> = emptyMap(),
    /** Whether journeys start with the box, the hum, the reason and the count. */
    val prepare: Boolean = true,
    val explain: Boolean = true,
    /** Hearing balance, -[BALANCE_MAX]..[BALANCE_MAX]. Above zero turns the left ear down, below zero the right. */
    val balance: Int = 0,
    /** Play both tones in both ears, for hearing with one ear. */
    val mono: Boolean = false,
    /** Volumes the user sets while listening, 0..100. The stages are written for tones at 100 and noise at 50;
     *  the starting levels were picked by ear. */
    val tones: Int = 35,
    val noise: Int = 50,
    val voice: Int = 35,
)

object Store {
    internal val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val state = MutableStateFlow(Data())
    val data = state.asStateFlow()
    private var file: AtomicFile? = null
    lateinit var captures: File private set

    @Synchronized
    fun init(context: Context) {
        if (file != null) return
        val dir = context.applicationContext.filesDir
        captures = File(dir, "captures").apply { mkdirs() }
        val f = File(dir, "store.json")
        val atomic = AtomicFile(f)
        try {
            if (f.exists() || File(dir, "store.json.bak").exists())
                state.value = json.decodeFromString(atomic.readFully().decodeToString())
        } catch (e: Exception) {
            // Never overwrite a journal we could not read.
            Log.e("Store", "Unreadable journal, setting it aside", e)
            f.copyTo(File(dir, "store-unreadable-${System.currentTimeMillis()}.json"))
        }
        file = atomic
    }

    @Synchronized
    fun update(change: (Data) -> Data) {
        val next = change(state.value)
        if (next == state.value) return
        val f = checkNotNull(file)
        val out = f.startWrite()
        try {
            out.write(json.encodeToString(Data.serializer(), next).encodeToByteArray())
            f.finishWrite(out)
        } catch (e: Exception) { f.failWrite(out); throw e }
        state.value = next
    }

    fun entry(id: String) = state.value.entries.find { it.id == id }
    fun add(e: Entry) = update { it.copy(entries = listOf(e) + it.entries) }
    fun edit(id: String, change: (Entry) -> Entry) =
        update { d -> d.copy(entries = d.entries.map { if (it.id == id) change(it) else it }) }

    fun delete(id: String) {
        entry(id)?.captures?.forEach { File(captures, it.file).delete() }
        update { d -> d.copy(entries = d.entries.filterNot { it.id == id }) }
    }

    fun mark(key: String, change: (Mark?) -> Mark) = update { it.copy(marks = it.marks + (key to change(it.marks[key]))) }

    fun save(p: Program) = update { d ->
        d.copy(programs = if (d.programs.any { it.id == p.id }) d.programs.map { if (it.id == p.id) p else it } else d.programs + p)
    }
    fun deleteProgram(id: String) = update { d -> d.copy(programs = d.programs.filterNot { it.id == id }) }
}

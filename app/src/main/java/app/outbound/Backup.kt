package app.outbound

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** One zip: store.json first, then every voice recording under captures/. */
object Backup {
    private const val JOURNAL = "store.json"
    private const val FOLDER = "captures/"
    // A backup is a file from outside. Only names this app makes itself may touch the disk.
    private val safe = Regex("[A-Za-z0-9-]{1,64}\\.m4a")

    fun write(d: Data, captures: File, out: OutputStream) = ZipOutputStream(out).use { zip ->
        zip.putNextEntry(ZipEntry(JOURNAL))
        zip.write(Store.json.encodeToString(Data.serializer(), d).encodeToByteArray())
        zip.closeEntry()
        d.entries.flatMap { it.captures }.map { File(captures, it.file) }.distinct().filter { it.exists() }.forEach { f ->
            zip.putNextEntry(ZipEntry(FOLDER + f.name))
            f.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }

    /** Copies missing recordings into [captures] and returns the journal. Throws if this is not a backup. */
    fun read(input: InputStream, captures: File): Data = ZipInputStream(input).use { zip ->
        require(zip.nextEntry?.name == JOURNAL) { "Not an Outbound backup" }
        val d = clean(Store.json.decodeFromString(Data.serializer(), zip.readBytes().decodeToString()))
        val wanted = d.entries.flatMap { it.captures }.map { it.file }.toSet()
        while (true) {
            val name = (zip.nextEntry ?: break).name.removePrefix(FOLDER)
            val target = File(captures, name)
            if (name !in wanted || target.exists()) continue
            // Written aside first, so a backup that breaks off never leaves half a recording in place.
            val part = File(captures, "$name.part")
            try {
                part.outputStream().use { zip.copyTo(it) }
                check(part.renameTo(target)) { "Could not save $name" }
            } finally { part.delete() }
        }
        d
    }

    /** Drops anything the screens could not show. */
    private fun clean(d: Data) = d.copy(
        entries = d.entries.filter { e -> e.trial == null || (e.trial.options + e.trial.target + listOfNotNull(e.trial.pick)).all(Pictures::has) }
            .map { e -> e.copy(captures = e.captures.filter { safe.matches(it.file) }) },
        programs = d.programs.filter { p -> p.tape == null && p.stages.isNotEmpty() && p.stages.all { it.layers.size in 1..Synth.MAX_LAYERS && it.seconds > 0 } },
    )

    /** Adds what is missing. Where both have the same item, the one on this phone wins. Settings stay as they are. */
    fun merge(mine: Data, other: Data): Data {
        val entries = mine.entries.map { it.id }.toSet()
        val programs = mine.programs.map { it.id }.toSet()
        return mine.copy(
            marks = (mine.marks.keys + other.marks.keys).associateWith { k -> listOfNotNull(mine.marks[k], other.marks[k]).maxBy { it.last } },
            meanings = other.meanings + mine.meanings.filterValues { it.isNotBlank() },
            entries = mine.entries + other.entries.distinctBy { it.id }.filter { it.id !in entries },
            programs = mine.programs + other.programs.distinctBy { it.id }.filter { it.id !in programs },
        )
    }
}

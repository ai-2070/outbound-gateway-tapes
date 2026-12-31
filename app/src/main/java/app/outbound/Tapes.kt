package app.outbound

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * One Gateway exercise. [about] is this app's own summary. [halves] are the booklet pages describing it in the
 * scanned manual: PDF page * 2, plus 1 for the right-hand side. For [Tapes.wholePages] they are plain PDF pages. [names] are how files tend to be called.
 */
class Tape(val wave: Int, val number: Int, val title: String, val level: String?, val halves: List<Int>, val about: String, vararg names: String) {
    val id = "$wave-$number"
    val names = (names.toList() + title).map(::plain)
}

/** Lower case, with everything but letters and digits turned into single spaces. */
fun plain(s: String) = " " + s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() + " "

object Tapes {
    val waves = listOf("Discovery", "Threshold", "Freedom", "Adventure", "Exploring", "Odyssey", "Voyager", "Union")
    val roman = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")
    /** PDF pages in each scanned manual. A manual with another count is a different scan, so [Tape.halves] would be wrong. */
    val manualPages = listOf(16, 10, 11, 8, 9, 11, 12, 12)
    /** Waves whose manual has one booklet page per PDF page, not two. */
    val wholePages = setOf(7, 8)

    val all = listOf(
        Tape(1, 1, "Orientation", "Focus 3", listOf(9, 10, 11), "The toolkit: a mental box for your worries, a statement of intent, and humming to build energy."),
        Tape(1, 2, "Introduction to Focus 10", "Focus 10", listOf(11, 12), "Release the body part by part until it sleeps and you do not.", "Intro to Focus 10"),
        Tape(1, 3, "Advanced Focus 10", "Focus 10", listOf(12), "Build an energy balloon around yourself, and learn to switch it on in daily life."),
        Tape(1, 4, "Release and Recharge", "Focus 10", listOf(13, 14), "Take out a fear, then the emotion under it, and recover what was there before both.", "Release Recharge"),
        Tape(1, 5, "Exploration, Sleep", "Focus 10", listOf(15), "Go into sleep on purpose and remember it. The signal fades out and leaves you asleep."),
        Tape(1, 6, "Free Flow 10", "Focus 10", listOf(16, 17), "No script. Bring one purpose, written down beforehand, and be your own guide."),

        Tape(2, 1, "Introduction to Focus 12", "Focus 12", listOf(9, 10), "The first move past the body. Notice what is different from 10, without effort.", "Intro to Focus 12"),
        Tape(2, 2, "Problem Solving", "Focus 12", listOf(10, 11), "Hold a question, send it outward, let it go, and wait. Answers may come later, in ordinary life."),
        Tape(2, 3, "One-Month Patterning", "Focus 12", listOf(11, 12, 13), "Set a specific pattern for your life in the present tense, then release it.", "1 Month Patterning"),
        Tape(2, 4, "Color Breathing", "Focus 12", listOf(13), "Work with energy as colour: green to calm, red for strength, purple to restore.", "Colour Breathing"),
        Tape(2, 5, "Energy Bar Tool", "Focus 12", listOf(14, 15), "Make a personal tool of energy that you can shape, charge and point."),
        Tape(2, 6, "Living Body Map", "Focus 12", listOf(15, 16), "Scan the body as a coloured outline, one system at a time, and send purple where it is needed."),

        Tape(3, 1, "Lift Off", "Focus 10", listOf(12), "Settle into the part of you that is not the body, and let it rise.", "Liftoff"),
        Tape(3, 2, "Remote Viewing", "Focus 10", listOf(12, 13), "Three experiments with a partner who hides things for you to perceive. Read the page first: it needs setting up."),
        Tape(3, 3, "Vectors", "Focus 12", listOf(13, 14), "Imagine a clock face around the body and learn to move your perception in each direction."),
        Tape(3, 4, "Five Questions", "Focus 12", listOf(15), "Who you are, who you were before this life, your purpose, how to serve it, and the most important message for you now."),
        Tape(3, 5, "Energy Food", "Focus 12", listOf(16), "Learn a method for restoring energy, to use later while wide awake."),
        Tape(3, 6, "First Stage Separation", "Focus 12", listOf(16, 17, 18), "Five ways to leave the body: roll, pivot, back away, flow out, float."),

        Tape(4, 1, "One Year Patterning", "Focus 12", listOf(9), "Patterning again, for who you want to be a year from now. Think it through first.", "1 Year Patterning"),
        Tape(4, 2, "Five Messages", "Focus 12", listOf(10), "Stay open and receive five messages. Leave the analysing until afterwards."),
        Tape(4, 3, "Free Flow 12", "Focus 12", listOf(10), "Set a beacon to find your way back, choose a purpose, and go where you like."),
        Tape(4, 4, "NVC I", "Focus 12", listOf(11), "Communication without words: learn what light, movement and emotion mean to you.", "NVC 1", "Nonverbal Communication I", "Non Verbal Communication I"),
        Tape(4, 5, "NVC II", "Focus 12", listOf(11), "Send your intent without words, then listen for a reply.", "NVC 2", "Nonverbal Communication II", "Non Verbal Communication II"),
        Tape(4, 6, "Compoint 12", "Focus 12", listOf(11, 12), "Build a meeting place you can return to, and see who comes.", "Compoint"),

        Tape(5, 1, "Advanced Focus 12", "Focus 12", listOf(13), "A free return to 12 to perceive, set patterns, or reopen contact."),
        Tape(5, 2, "Discovering Intuition", "Focus 12", listOf(13), "Find your own marker: the feeling that tells you something is a true knowing."),
        Tape(5, 3, "Exploring Intuition", "Focus 12", listOf(14), "Meet the source of your intuition, ask what beliefs block it, and release them."),
        Tape(5, 4, "Intro to Focus 15", "Focus 15", listOf(14), "Out of time, back to 12, and out of time again, until the way is familiar.", "Introduction to Focus 15"),
        Tape(5, 5, "Mission 15: Creation and Manifestation", "Focus 15", listOf(15), "Use the stillness of 15 to put an intention into motion.", "Mission 15", "Creation and Manifestation"),
        Tape(5, 6, "Exploring Focus 15", "Focus 15", listOf(15), "Free time in no time."),

        Tape(6, 1, "Sensing Locale 1", "Focus 12", listOf(17), "Find the second body around the physical one, and learn to control it."),
        Tape(6, 2, "Expansion in Locale 1", "Focus 12", listOf(17), "Speed it up, swell it outward like a bubble, and move to its edge."),
        Tape(6, 3, "Point of Departure", "Focus 12", listOf(17, 18), "Turn the second body half way round and go out of phase with the physical."),
        Tape(6, 4, "Nonphysical Friends", "Focus 12", listOf(18, 19), "Ask for help and see who answers.", "Non Physical Friends"),
        Tape(6, 5, "Movement to Locale 2: Intro to Focus 21", "Focus 21", listOf(19, 20), "The first trip to the bridge between this reality and others.", "Movement to Locale 2", "Intro to Focus 21", "Intro Focus 21", "Introduction to Focus 21"),
        Tape(6, 6, "Free Flow Journey in Focus 21", "Focus 21", listOf(20), "Go straight from 12 to 21 and explore. Ask for guidance there.", "Free Flow 21", "Free Flow Focus 21"),

        Tape(7, 1, "Explore Total Self", "Focus 21", listOf(5), "Meet the part of you that knows you best, and ask why you are here.", "Voyager 1"),
        Tape(7, 2, "Intro to Focus 23", "Focus 23", listOf(5, 6), "A first look at where the recently dead are said to get stuck. You only watch.", "Introduction to Focus 23", "Intro Focus 23", "Voyager 2"),
        Tape(7, 3, "Intro to Focus 25", "Focus 25", listOf(6, 7), "Visit the places built out of shared beliefs, without joining in.", "Introduction to Focus 25", "Intro Focus 25", "Voyager 3"),
        Tape(7, 4, "Intro to Focus 27", "Focus 27", listOf(7, 8), "See the place of rest between lives, and make a spot of your own there.", "Introduction to Focus 27", "Intro Focus 27", "Voyager 4"),
        Tape(7, 5, "Retrieval", "Focus 27", listOf(8, 9), "Take a helper to 23, find someone who is stuck, and bring them to 27.", "Voyager 5"),
        Tape(7, 6, "Messages From Beyond", "Focus 27", listOf(10), "Meet someone you love, and give and receive messages. Few instructions.", "Messages Beyond", "Voyager 6"),

        Tape(8, 1, "Special Tour", "Focus 27", listOf(5), "Return to your own place in 27, then see the other areas from above."),
        Tape(8, 2, "Meeting with the Entry Director", "Focus 27", listOf(5), "Ask how you came into this life, and who helped prepare it.", "Entry Director"),
        Tape(8, 3, "Educational Opportunities", "Focus 27", listOf(6), "Visit the place of learning and ask to be shown how it works.", "Educational Center"),
        Tape(8, 4, "Healing and Regeneration Center", "Focus 27", listOf(6), "Ask for whatever healing or balance you need most.", "Healing Regeneration", "Healing and Regeneration"),
        Tape(8, 5, "Planning Center", "Focus 27", listOf(6, 7), "Watch how new ideas enter the world, then follow one on its way in.", "Planning Centre"),
        Tape(8, 6, "Coordination Area", "Focus 27", listOf(7), "Meet those who look after 27, and ask what lies past it.", "Coordination"),
        Tape(8, 7, "Inner Earth", "Focus 12", listOf(7, 8), "Start from 12 and travel through the kingdoms of nature to the core of the Earth."),
        Tape(8, 8, "The Absolute", null, listOf(8), "Put down everything that makes up this life, and step through the last door.", "Absolute"),
    )
    operator fun get(id: String) = all.find { it.id == id }

    /** Longest name first, so "NVC II" is never taken for "NVC I". */
    private val names = all.flatMap { t -> t.names.map { it to t } }.sortedByDescending { it.first.length }

    /** Which exercise a file is, going by its name only: folders like "Exploring Focus 15" are also exercise names. */
    fun match(fileName: String): Tape? {
        val name = plain(fileName.substringBeforeLast('.'))
        return names.firstOrNull { it.first in name }?.second
    }

    /** Wave number 1..8 from a path, or null. */
    fun wave(path: String): Int? = Regex(" wave (viii|vii|vi|iv|v|iii|ii|i|[1-8]) ").findAll(plain(path)).lastOrNull()?.groupValues?.get(1)
        ?.let { it.toIntOrNull() ?: (roman.indexOf(it.uppercase()) + 1) }
}

data class Recording(val name: String, val uri: String)
data class Shelf(val tapes: Map<String, Recording>, val others: List<Recording>, val manuals: Map<Int, String>, val documents: List<Recording> = emptyList(), val problem: String? = null)

/** What was found in the folder the user chose. Files are read where they are, never copied. */
object Shelves {
    val state = MutableStateFlow<Shelf?>(null)
    private val audio = setOf("flac", "mp3", "m4a", "wav", "ogg", "opus", "aac")

    suspend fun scan(context: Context, folder: String) = withContext(Dispatchers.IO) {
        val tree = Uri.parse(folder)
        val files = mutableListOf<Pair<String, String>>() // path to uri
        fun walk(id: String, path: String, depth: Int) {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id)
            val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE)
            val folders = mutableListOf<Pair<String, String>>()
            context.contentResolver.query(children, columns, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val child = c.getString(0); val name = c.getString(1) ?: continue
                    if (c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) folders += child to "$path/$name"
                    else files += "$path/$name" to DocumentsContract.buildDocumentUriUsingTree(tree, child).toString()
                }
            }
            if (depth < 5) folders.forEach { walk(it.first, it.second, depth + 1) }
        }
        state.value = try {
            walk(DocumentsContract.getTreeDocumentId(tree), "", 0)
            sort(files)
        } catch (e: Exception) {
            android.util.Log.e("Tapes", "Could not read folder", e)
            Shelf(emptyMap(), emptyList(), emptyMap(), problem = "That folder can no longer be opened. Choose it again.")
        }
    }

    fun sort(files: List<Pair<String, String>>): Shelf {
        val tapes = mutableMapOf<String, Recording>(); val others = mutableListOf<Recording>(); val manuals = mutableMapOf<Int, String>(); val documents = mutableListOf<Recording>()
        for ((path, uri) in files.sortedBy { it.first.lowercase() }) {
            val name = path.substringAfterLast('/')
            when (name.substringAfterLast('.', "").lowercase()) {
                in audio -> {
                    val t = Tapes.match(name)
                    if (t == null) others += Recording(name.substringBeforeLast('.'), uri) else tapes.getOrPut(t.id) { Recording(name, uri) }
                }
                "pdf" -> {
                    val wave = Tapes.wave(path.removeSuffix(".pdf").removeSuffix(".PDF"))
                    // A second PDF for the same Wave is still worth reading, so it is listed and not dropped.
                    if (wave != null && wave !in manuals) manuals[wave] = uri else documents += Recording(name.substringBeforeLast('.'), uri)
                }
            }
        }
        return Shelf(tapes, others, manuals, documents)
    }
}

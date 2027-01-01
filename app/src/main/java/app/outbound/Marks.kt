package app.outbound

import kotlinx.serialization.Serializable

/** How far the user is with one recording: where they stopped, and how often they reached the end. */
@Serializable data class Mark(val at: Int = 0, val length: Int = 0, val times: Int = 0, val last: Long = 0) {
    /** Where to go on, or null if there is nothing worth going back to. */
    val resume get() = at.takeIf { it >= 20 && !Marks.over(it, length) }
}

/** Kept by tape id, or by uri for recordings that are not one of the exercises. */
object Marks {
    /** The last minutes are often silence, so the very end does not have to be reached. */
    fun over(at: Int, length: Int) = length > 0 && at >= length * 0.95

    /** Playback stopped here for good, which may count as having heard it. */
    fun stopped(m: Mark?, at: Int, length: Int, now: Long): Mark = (m ?: Mark()).let {
        if (over(at, length)) Mark(0, length, it.times + 1, now) else it.copy(at = at, length = length, last = now)
    }

    fun heard(marks: Map<String, Mark>) = Tapes.all.count { (marks[it.id]?.times ?: 0) > 0 }

    /** The tape left half way, if nothing else was played since. */
    fun unfinished(marks: Map<String, Mark>, have: Set<String>): Tape? =
        Tapes.all.filter { it.id in marks }.maxByOrNull { marks.getValue(it.id).last }?.takeIf { it.id in have && marks.getValue(it.id).resume != null }

    /** The next one not heard yet, going on from the one finished last. So someone who starts at Wave III is not sent back to Wave I. */
    fun next(marks: Map<String, Mark>, have: Set<String>): Tape? {
        fun fresh(t: Tape) = t.id in have && (marks[t.id]?.times ?: 0) == 0
        val last = Tapes.all.filter { (marks[it.id]?.times ?: 0) > 0 }.maxByOrNull { marks.getValue(it.id).last }
        return Tapes.all.drop(Tapes.all.indexOf(last) + 1).firstOrNull(::fresh) ?: Tapes.all.firstOrNull(::fresh)
    }
}

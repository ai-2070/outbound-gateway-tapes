package app.outbound

import kotlinx.serialization.Serializable

/** How far the user is with one recording: where they stopped, and how often they heard it. [counted] means this time through is already in [times]. */
@Serializable data class Mark(val at: Int = 0, val length: Int = 0, val times: Int = 0, val last: Long = 0, val counted: Boolean = false) {
    /** Where to go on, or null if there is nothing worth going back to. */
    val resume get() = at.takeIf { it >= 20 && !Marks.over(it, length) }
}

/** Kept by tape id, or by uri for recordings that are not one of the exercises. */
object Marks {
    /** From here on there is nothing left to go back to. */
    fun over(at: Int, length: Int) = length > 0 && at >= length * 0.95

    /** Enough of it to count as heard. The place is still kept, for the rest. */
    fun enough(at: Int, length: Int) = length > 0 && at >= length * 0.8

    /** Still playing, or paused. */
    fun playing(m: Mark?, at: Int, length: Int, now: Long): Mark = (m ?: Mark()).let { it.copy(at = at, length = length, last = now, counted = it.counted && enough(at, length)) }

    /** Playback stopped here for good, which may count as having heard it. */
    fun stopped(m: Mark?, at: Int, length: Int, now: Long): Mark = (m ?: Mark()).let {
        val times = it.times + if (enough(at, length) && !it.counted) 1 else 0
        if (over(at, length)) Mark(0, length, times, now) else Mark(at, length, times, now, counted = enough(at, length))
    }

    /** An accidental start must not replace the place kept earlier. Going to a spot on purpose, or reaching the end, always counts. */
    fun counts(heard: Int, moved: Boolean, at: Int, length: Int) = length > 0 && (heard >= 60 || moved || over(at, length))

    fun heard(marks: Map<String, Mark>) = Tapes.all.count { (marks[it.id]?.times ?: 0) > 0 }

    /** The tape left half way, if nothing else was played since. */
    fun unfinished(marks: Map<String, Mark>, have: Set<String>): Tape? =
        Tapes.all.filter { it.id in marks }.maxByOrNull { marks.getValue(it.id).last }?.takeIf { it.id in have && marks.getValue(it.id).let { m -> m.resume != null && !m.counted } }

    /** The next one not heard yet, going on from the one finished last. So someone who starts at Wave III is not sent back to Wave I. */
    fun next(marks: Map<String, Mark>, have: Set<String>): Tape? {
        fun fresh(t: Tape) = t.id in have && (marks[t.id]?.times ?: 0) == 0
        val last = Tapes.all.filter { (marks[it.id]?.times ?: 0) > 0 }.maxByOrNull { marks.getValue(it.id).last }
        return Tapes.all.drop(Tapes.all.indexOf(last) + 1).firstOrNull(::fresh) ?: Tapes.all.firstOrNull(::fresh)
    }
}

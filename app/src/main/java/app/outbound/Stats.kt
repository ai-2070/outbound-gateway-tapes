package app.outbound

/** What one journey has given so far. Averages are null when nothing was rated. */
data class JourneyStat(val title: String, val sessions: Int, val depth: Double?, val spoken: Double, val before: Double?, val after: Double?)

/** Deepest first, and journeys with fewer than [ENOUGH] sessions last, because one good night proves little. */
fun journeyStats(entries: List<Entry>): List<JourneyStat> = entries
    // Sessions without a beat say nothing about the journey, and a sealed picture has its own score.
    .filter { it.kind == Kind.SESSION && it.trial == null && it.sham != true && it.seconds > 0 }
    // A blind session may not be counted until it is revealed, or the numbers would give it away.
    .filter { it.sham == null || it.depth != null }
    .groupBy { it.title }
    .map { (title, l) ->
        val rated = l.filter { it.before != null && it.after != null }
        JourneyStat(
            title, l.size, l.mapNotNull { it.depth }.averageOrNull(), l.map { it.captures.size }.average(),
            rated.map { it.before!! }.averageOrNull(), rated.map { it.after!! }.averageOrNull(),
        )
    }
    .sortedWith(compareByDescending<JourneyStat> { it.sessions >= ENOUGH }.thenByDescending { it.depth ?: -1.0 }.thenByDescending { it.sessions })

const val ENOUGH = 3

private fun List<Int>.averageOrNull() = if (isEmpty()) null else average()

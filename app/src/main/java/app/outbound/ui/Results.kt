package app.outbound.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.outbound.*
import kotlin.math.roundToInt

@Composable
fun Results(data: Data, onBack: () -> Unit, play: () -> Unit) = Page("What holds up", onBack) {
    Text("If something gets through, it should show up here. These are the checks that can surprise you either way.", color = Dim)

    Spacer(Modifier.height(24.dp))
    Text("Sealed picture", style = Title)
    SealedScore(data)
    Quiet("Play a round", Modifier.offset(x = (-12).dp), color = Ember, onClick = play)

    HorizontalDivider(Modifier.padding(vertical = 22.dp), color = Line)
    Text("Beat or no beat", style = Title)
    val blind = data.entries.filter { it.sham != null && it.depth != null }
    val real = blind.filter { it.sham == false }; val sham = blind.filter { it.sham == true }
    if (blind.isEmpty()) Text("Turn on “Blind signal” before a journey. You rate how far you went without knowing if the beat was real, and the averages build up here.", Modifier.padding(top = 4.dp))
    else {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("With beat, ${real.size}", avg(real)); Stat("Without, ${sham.size}", avg(sham))
        }
        if (minOf(real.size, sham.size) < 10) Text("Average depth out of 10. Wait for at least 10 of each before comparing.", Modifier.padding(top = 8.dp), color = Dim)
    }

    HorizontalDivider(Modifier.padding(vertical = 22.dp), color = Line)
    Text("Predictions", style = Title)
    val p = data.entries.filter { it.kind == Kind.PREDICTION }
    if (p.isEmpty()) Text("When you get a feeling about something ahead, log it here in the Journal before it happens. The wording locks, so you can score it fairly later.", Modifier.padding(top = 4.dp))
    else Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Stat("Came true", "${p.count { it.outcome == Outcome.HIT }}"); Stat("Did not", "${p.count { it.outcome == Outcome.MISS }}"); Stat("Waiting", "${p.count { it.outcome == Outcome.OPEN }}")
    }
    val done = p.count { it.outcome != Outcome.OPEN }
    if (done in 1..19) Text("Wait for about 20 answered ones before you read much into it, and log the misses too.", Modifier.padding(top = 8.dp), color = Dim)
    else if (done >= 20) Text("${(p.count { it.outcome == Outcome.HIT } * 100f / done).roundToInt()}% came true. How good that is depends on how likely they were anyway.", Modifier.padding(top = 8.dp), color = Dim)
    val patterns = data.entries.filter { it.due != null }
    if (patterns.isNotEmpty()) Text("Patterns: ${patterns.count { it.outcome == Outcome.HIT }} came true, ${patterns.count { it.outcome == Outcome.MISS }} did not, ${patterns.count { it.outcome == Outcome.OPEN }} waiting.", Modifier.padding(top = 8.dp))

    HorizontalDivider(Modifier.padding(vertical = 22.dp), color = Line)
    Text("Your journeys", style = Title)
    val stats = remember(data.entries) { journeyStats(data.entries) }
    if (stats.isEmpty()) Text("After a few sessions, this shows which journeys take you furthest.", Modifier.padding(top = 4.dp))
    else Text("Deepest first. Journeys with fewer than $ENOUGH sessions come last, because one good night proves little.", Modifier.padding(top = 4.dp), style = Small, color = Dim)
    stats.forEach { s ->
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Column(Modifier.weight(1f).padding(end = 14.dp)) {
                Text(s.title)
                Text("${s.sessions} ${if (s.sessions == 1) "session" else "sessions"}, spoke ${"%.1f".format(s.spoken)} times on average", style = Small, color = Dim)
                if (s.before != null && s.after != null) Text("Rating ${"%.1f".format(s.before)} before, ${"%.1f".format(s.after)} after", style = Small, color = Dim)
            }
            Text(s.depth?.let { "%.1f of 10".format(it) } ?: "not rated", color = if (s.depth != null) Ember else Dim)
        }
    }
}

private fun avg(l: List<Entry>) = if (l.isEmpty()) "none yet" else "%.1f".format(l.mapNotNull { it.depth }.average())

@Composable
private fun Stat(name: String, value: String) = Column { Text(name, style = Small, color = Dim); Text(value, style = Number) }

@Composable
private fun SealedScore(data: Data) {
    val scored = data.entries.filter { it.trial?.pick != null }
    val hits = scored.count { it.trial!!.hit }
    if (scored.isEmpty()) Text("No finished rounds yet. Guessing gets one in four.", Modifier.padding(top = 4.dp))
    if (scored.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Hits", "$hits of ${scored.size}"); Stat("Your rate", "${(hits * 100f / scored.size).roundToInt()}%"); Stat("Guessing", "25%")
        }
        val c = chanceOfAtLeast(hits, scored.size)
        Text(when {
            scored.size < 20 -> "Too few rounds to mean anything yet. Decide on a number in advance, such as 40, and judge it then."
            c < 0.01 -> "Luck alone would do this well about 1 time in ${(1 / c).roundToInt()}. That is unusual. Have someone else run the test on you next."
            c < 0.05 -> "Luck alone would do this well about 1 time in ${(1 / c).roundToInt()}. Interesting, not conclusive. Keep going."
            else -> "This is within what luck produces: it would do this well ${(c * 100).roundToInt()}% of the time."
        }, Modifier.padding(top = 10.dp), color = Dim)
    }
}

/** Under the Begin button of the sealed picture. */
@Composable
fun SealedGame(data: Data, quick: () -> Unit, open: (String) -> Unit) {
    Quiet("Quick round, no sound", Modifier.fillMaxWidth(), onClick = quick)
    val running = Session.running.collectAsState().value?.entryId
    data.entries.filter { it.trial != null && it.trial.pick == null && it.id != running }.forEach { e ->
        Quiet("Finish the round from ${date(e.time)}", Modifier.offset(x = (-12).dp), color = Ember) { open(e.id) }
    }
    Text("Your score", Modifier.padding(top = 26.dp, bottom = 4.dp), style = Title)
    SealedScore(data)
}

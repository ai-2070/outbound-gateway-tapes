package app.outbound.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.outbound.*

private const val LAST = 8

/** Shown once at first launch, and again from Settings. Skip leads to the last page, because of the warning on it. Facts about Monroe are the ones checked for [Story]. */
@Composable
fun Intro(go: (String?) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(step > 0) { step-- }
    fun done(to: String?) { go(to); Store.update { it.copy(introSeen = true) } }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 22.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clearAndSetSemantics { contentDescription = "Page ${step + 1} of ${LAST + 1}" }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(LAST + 1) {
                    val long by animateDpAsState(if (it == step) 18.dp else 6.dp, settle(), label = "dot"); val color by animateColorAsState(if (it == step) Ember else if (it < step) Dim else Line, tween(220), label = "dot colour")
                    Box(Modifier.size(long, 6.dp).clip(CircleShape).background(color))
                }
            }
            if (step < LAST) Quiet("Skip", color = Dim) { step = LAST }
        }
        AnimatedContent(step, Modifier.weight(1f), { slide(targetState > initialState) }, label = "step") { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp)) { Step(s) }
        }
        HorizontalLine()
        Column(Modifier.padding(horizontal = 22.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step == LAST) Primary("Start with First look, 5 min", Modifier.fillMaxWidth()) { done("prep:first") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) Outlined("Back", Modifier.weight(1f)) { step-- }
                if (step < LAST) Primary("Continue", Modifier.weight(if (step > 0) 2f else 1f)) { step++ }
                else Outlined("Look around first", Modifier.weight(2f)) { done(null) }
            }
        }
    }
}

@Composable private fun HorizontalLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
@Composable private fun Heading(text: String) = Text(text, Modifier.padding(top = 18.dp, bottom = 12.dp), style = Display)
@Composable private fun Say(text: String) = Text(text, Modifier.padding(bottom = 12.dp))

/** A number, year or step, and what it stands for. */
@Composable
private fun Fact(mark: String, title: String, text: String) = Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
    Text(mark, Modifier.width(74.dp), style = Title, color = Ember)
    Column(Modifier.weight(1f)) { Text(title); Text(text, style = Small, color = Dim) }
}

@Composable
private fun Step(step: Int) {
    when (step) {
        0 -> {
            Rings(Layer(196f, 204f), Modifier.fillMaxWidth().height(230.dp), opens = true)
            Heading("Are you more than your body?")
            Say("Many people have felt that they are. They left their body for a moment, knew something before it happened, or got an answer that did not feel like their own.")
            Say("Outbound helps you look for yourself. You lie down with headphones, sound helps you into an unusual state, and a voice gives you something to do there.")
            Text("It is for exploring. You do not have to believe anything, and you do not have to empty your mind.", color = Dim)
        }
        1 -> {
            Drawing(Figure.FLOAT)
            Heading("It began with one man")
            Say("Robert Monroe was an American radio executive. In 1958, by his own account, he began leaving his body without meaning to.")
            Say("At first he feared something was wrong with him. When it kept happening, he started to explore it and write down what he found.")
        }
        2 -> {
            Drawing(Figure.TAPE)
            Heading("He tried to teach it with sound")
            Say("Monroe knew sound from his work in radio. He and a small team tested which tones helped people reach the same states, then built a course around them. He called it Gateway.")
            Fact("1971", "His first book", "Journeys Out of the Body")
            Fact("1970s", "The Gateway course", "First in Virginia, later as tapes people could use at home")
            Fact("1983", "The US Army takes a look", "An officer took the course and wrote a report on how it might work")
            Fact("2003", "The report becomes public", "The CIA released it, and people have been curious ever since")
            Text("The full story is under Read the basics.", Modifier.padding(top = 18.dp), style = Small, color = Dim)
        }
        3 -> {
            Drawing(Figure.EARS)
            Heading("How the sound works")
            Say("Each ear hears its own steady tone. They are almost the same, but not quite.")
            Fact("200", "Left ear", "200 waves a second")
            Fact("204", "Right ear", "204 waves a second")
            Fact("4", "The beat between them", "A slow pulse, 4 times a second. It is not in either ear. Your brain makes it.")
            Text("Slow pulses like this are close to the rhythms of a brain that is drifting towards sleep. The idea is that your brain leans towards the beat while you stay awake. Studies disagree on how well that works, so see what it does for you.", Modifier.padding(top = 18.dp))
            Text("This is why you need headphones. Through a speaker, the two tones mix before they reach you.", Modifier.padding(top = 12.dp), color = Ember)
        }
        4 -> {
            Drawing(Figure.LEVELS)
            Heading("A map of states")
            Say("Monroe gave each state a number and called them Focus levels. A higher number means further from ordinary waking.")
            Fact("10", "Mind awake, body asleep", "The doorway. Everything starts here.")
            Fact("12", "Wider than your body", "Where answers, images and ideas come. Most journeys happen here.")
            Fact("15", "No time", "Past and future feel as close as now.")
            Fact("21", "The edge", "As far as this world goes, and who you may meet there.")
        }
        5 -> {
            Heading("The two you learn first")
            Drawing(Figure.TEN)
            Text("Focus 10", Modifier.padding(top = 10.dp), style = Title, color = Ember)
            Say("Like the moment before you fall asleep, only you stay in it. Your body may feel heavy, numb, or not there at all.")
            Drawing(Figure.TWELVE)
            Text("Focus 12", Modifier.padding(top = 10.dp), style = Title, color = Ember)
            Say("You stop feeling where your body ends. It can be like floating in a big, dark, open space.")
            Text("You do not have to know how. Learn Focus 10 and Learn Focus 12 take you there step by step. It is normal to need a few tries.", color = Dim)
        }
        6 -> {
            Drawing(Figure.TRIP)
            Heading("What a session is like")
            Fact("1", "Prepare", "You put your worries away, hum, and say why you are going.")
            Fact("2", "Go in", "Your body goes to sleep while the voice counts. You stay awake.")
            Fact("3", "Explore", "You ask a question, look around, heal, or try to leave your body.")
            Fact("4", "Come back", "The voice counts you back, and you write down what came.")
            Text("You can stop whenever you like. Open your eyes and move, and you are back.", Modifier.padding(top = 18.dp))
        }
        7 -> {
            Drawing(Figure.ANSWERS)
            Heading("What may come")
            Say("A word, a picture, a feeling, or suddenly just knowing. It is often faint and quick, and can feel as if you made it up.")
            Say("Say it out loud anyway. The app records you, and the Journal keeps it.")
            Say("Is it your own mind, or something beyond it? Nobody can tell you for certain. So the Journal also helps you check: which symbols return, which predictions come true, and what was only chance.")
        }
        else -> {
            Heading("Before you start")
            Fact("1", "Put on headphones", "Left on the left ear, right on the right.")
            Fact("2", "Lie down or lean back", "Choose a time when nobody needs you.")
            Fact("3", "Turn it down low", "The tones should be quiet, not in your face.")
            Text(SAFETY, Modifier.padding(top = 22.dp))
            Text("Your journal is private. The app cannot go online, and nothing you write or record is sent to us or analysed.", Modifier.padding(top = 16.dp), color = Dim)
        }
    }
}

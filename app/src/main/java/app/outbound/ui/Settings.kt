package app.outbound.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.outbound.*
import kotlin.math.abs
import kotlin.math.roundToInt

const val SAFETY = "Use headphones at a low volume. Never while driving. Skip this if you have epilepsy or have had psychosis or mania, unless a doctor says otherwise. If it starts costing you sleep or leaves you frightened or unlike yourself, stop and talk to someone."

@Composable
fun Settings(data: Data, onBack: () -> Unit, backup: () -> Unit) = Page("Settings and about", onBack) {
    Toggle("Spoken guidance", "A voice gives the prompts during a journey", data.speech) { v -> Store.update { it.copy(speech = v) } }

    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Line)
    Hearing(data)

    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Line)
    Text("Your journal", style = Title)
    Text("It is kept on this phone, and uninstalling the app erases it.", Modifier.padding(top = 4.dp), color = Dim)
    Quiet("Back up or restore", Modifier.offset(x = (-12).dp), color = Ember, onClick = backup)

    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Line)
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    Text("About Outbound", style = Title)
    Text("Version $version", Modifier.padding(top = 2.dp), style = Small, color = Dim)
    Notes.about.forEach { (title, text) ->
        Text(title, Modifier.padding(top = 16.dp, bottom = 2.dp), color = Ember); Text(text)
    }
    Text("Safety", Modifier.padding(top = 16.dp, bottom = 2.dp), color = Ember); Text(SAFETY)
    Quiet("Show the introduction again", Modifier.offset(x = (-12).dp).padding(top = 8.dp), color = Ember) { Store.update { it.copy(introSeen = false) } }
}

@Composable
private fun Hearing(data: Data) {
    var tone by remember { mutableStateOf<Player?>(null) }
    fun hush() { tone?.synth?.stop(); tone = null }
    DisposableEffect(Unit) { onDispose { tone?.synth?.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hush() }

    Text("Your hearing", style = Title)
    Text("If one ear hears better, turn that side down until both sound equally loud. The beat is clearest that way.", Modifier.padding(top = 4.dp))
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Left", color = Ember); Text(balanceText(data.balance), style = Small, color = Dim); Text("Right")
    }
    Slider(data.balance.toFloat(), { v -> val b = v.roundToInt(); if (b != data.balance) Store.update { it.copy(balance = b) } },
        Modifier.semantics { contentDescription = "Balance between the ears"; stateDescription = balanceText(data.balance) },
        valueRange = -BALANCE_MAX.toFloat()..BALANCE_MAX.toFloat(), steps = 2 * BALANCE_MAX - 1,
        colors = SliderDefaults.colors(activeTrackColor = Line, inactiveTrackColor = Line, activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent))
    if (Session.running.collectAsState().value == null)
        Quiet(if (tone == null) "Play a test tone" else "Stop the test tone", Modifier.offset(x = (-12).dp), color = Ember) {
            // The same tone in both ears: heard in the middle of the head when both ears are equally loud.
            // Its level is fixed, so it can be heard with the tones turned off, and about as loud as a journey.
            if (tone == null) tone = Player(Synth(Player.RATE, Program("ears", "Ears", stages = listOf(Stage("Ears", 60, listOf(Layer(300f, 300f, 0.15f)), 0f, 0)), holdLast = true)), mixed = false) else hush()
        }
    Text("With headphones on, move the slider until the tone sits in the middle of your head. Used for journeys, including your own, and for tapes. The voice is not changed.", style = Small, color = Dim)
    Spacer(Modifier.height(8.dp))
    Toggle("I hear with one ear", "Plays both tones in both ears, so you hear the beat in the sound itself. Also works without headphones. Does not change tapes.", data.mono) { v -> Store.update { it.copy(mono = v) } }
}

private fun balanceText(b: Int) = when { b == 0 -> "Equal"; b > 0 -> "Left ${2 * abs(b)} dB quieter"; else -> "Right ${2 * abs(b)} dB quieter" }

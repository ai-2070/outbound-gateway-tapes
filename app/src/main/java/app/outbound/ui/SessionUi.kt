package app.outbound.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.outbound.*
import kotlin.math.roundToInt

@Composable
fun SessionScreen(r: Running, live: Boolean, onHide: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val recorder = remember { Recorder(context.applicationContext) }
    var recording by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val now by rememberUpdatedState(r)
    val stage = r.program.stages[r.stage]
    val tape = r.program.tape != null
    val intent = remember(r.entryId) { Store.entry(r.entryId)?.intent }
    val main = stage.layers.firstOrNull() ?: Layer(196f, 204f)

    fun record() {
        recording = recorder.start(now)
        problem = if (recording) null else "The microphone is busy. Try again."
        if (recording) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) record() else problem = "Allow the microphone in system settings to record what you receive."
    }
    fun speak() {
        if (recording) { recorder.stop(); recording = false; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        else if (now.delay > 0) problem = "Recording opens when the session starts."
        else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) record()
        else ask.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(Unit) { onDispose { recorder.stop() } }
    // The screen stays a moment longer than the session, to fade out. The microphone does not.
    LaunchedEffect(live) { if (!live) { recorder.stop(); recording = false } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { recorder.stop(); recording = false }
    DisposableEffect(dark) {
        val window = (context as Activity).window
        val bars = androidx.core.view.WindowCompat.getInsetsController(window, view)
        if (dark) {
            view.keepScreenOn = true
            window.attributes = window.attributes.apply { screenBrightness = 0.01f }
            bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            view.keepScreenOn = false
            window.attributes = window.attributes.apply { screenBrightness = -1f }
            bars.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }
    BackHandler { if (dark) dark = false else onHide() }

    if (dark) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .semantics { contentDescription = "Dark screen. Tap to start or stop recording, hold to exit."; onClick { speak(); true }; onLongClick { dark = false; true } }
                .pointerInput(Unit) { detectTapGestures(onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); dark = false }, onTap = { speak() }) },
            contentAlignment = Alignment.Center,
        ) {
            var hint by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(6000); hint = false }
            if (hint) Text("Tap anywhere to speak, tap again to stop.\nHold to bring the screen back.", textAlign = TextAlign.Center, color = Dim)
            else if (recording) Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(Ember.copy(alpha = 0.6f)))
            else problem?.let { Text(it, color = Dim, textAlign = TextAlign.Center, modifier = Modifier.padding(40.dp)) }
        }
        return
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            Quiet("Hide", color = Dim, onClick = onHide); Spacer(Modifier.weight(1f)); Quiet("Go dark") { dark = true }
        }
        // The rings glide to the next stage's tones, as the sound does.
        val left by animateFloatAsState(main.left, tween(2400), label = "left"); val right by animateFloatAsState(main.right, tween(2400), label = "right")
        Rings(main.copy(left = left, right = right), Modifier.fillMaxWidth().weight(1f), moving = !r.paused && r.delay == 0, opens = true)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (r.delay > 0) {
                Text("Begins in ${clock(r.delay)}", style = Display.copy(fontFeatureSettings = "tnum"))
                Text("Silent until then. You can turn the screen off.", color = Dim, textAlign = TextAlign.Center)
            } else {
                if (!tape && r.program.stages.size > 1) Progress(r)
                AnimatedContent(r.stage, transitionSpec = { (fadeIn(tween(600, 200)) + slideInVertically(settle(800)) { it / 4 }) togetherWith fadeOut(tween(250)) }, label = "stage") { n ->
                    r.program.stages.getOrNull(n)?.let { s ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Programs.focus(s)?.let { Text("${it.label}: ${it.meaning.lowercase()}", color = Ember, textAlign = TextAlign.Center) }
                            Text(s.title, style = Display, textAlign = TextAlign.Center)
                        }
                    }
                }
                val left = stage.seconds - r.stageSeconds
                val open = r.program.holdLast && r.stage == r.program.stages.lastIndex
                Text(if (r.paused) "Paused" else if (tape) "${clock((stage.seconds - r.stageSeconds).coerceAtLeast(0))} left" else if (open) "${clock(r.stageSeconds)} in, holding" else "${clock(left.coerceAtLeast(0))} left, stage ${r.stage + 1} of ${r.program.stages.size}",
                    style = Body.copy(fontFeatureSettings = "tnum"), color = Dim)
                // The voice never reads what was typed, so it stays in view here.
                val typed = if (tape) null else Narrator.note(context, stage)?.text ?: intent
                if (!typed.isNullOrBlank()) Text(typed, Modifier.padding(top = 6.dp), textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (tape) { if (r.delay == 0 && stage.seconds > 0) Seek(r.stageSeconds, stage.seconds); Spacer(Modifier.height(14.dp)) }
            else Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Ear("Left", "${hz(main.left)} Hz", Ember, Alignment.Start)
                Ear("Beats", "${beats(stage.layers)} Hz", Dim, Alignment.CenterHorizontally)
                Ear("Right", "${hz(main.right)} Hz", Bone, Alignment.End)
            }
            if (!tape) { Mix(Narrator.speaks(context, r.program)); Spacer(Modifier.height(10.dp)) }
            problem?.let { Text(it, style = Small, color = Ember, textAlign = TextAlign.Center) }
            val hot by animateFloatAsState(if (recording) 1f else 0f, tween(220), label = "recording")
            val press = remember { MutableInteractionSource() }
            Button({ speak() }, Modifier.give(press).fillMaxWidth().height(76.dp), interactionSource = press, shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = lerp(Raised, Ember, hot), contentColor = lerp(Bone, Night, hot))) {
                Text(if (recording) "Listening. Tap to stop" else "Speak what you receive", style = Title)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Quiet(if (r.paused) "Resume" else "Pause") { Session.togglePause() }
                if (tape && r.delay == 0) { Quiet("−30 s") { Session.jump(-30) }; Quiet("+30 s") { Session.jump(30) } }
                else Quiet(if (r.delay > 0) "Start now" else "Next stage") { Session.skip() }
                Quiet("End", color = Ember) { Session.stop() }
            }
        }
    }
}

/** Where the tape is. Drag to go somewhere else in it. */
@Composable
private fun Seek(at: Int, length: Int) {
    var drag by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Slider(drag ?: at.coerceIn(0, length).toFloat(), { drag = it }, Modifier.semantics { contentDescription = "Place in the tape"; stateDescription = clock((drag ?: at.toFloat()).roundToInt()) },
            valueRange = 0f..length.toFloat(), onValueChangeFinished = { drag?.let { Session.seek(it.roundToInt()) }; drag = null },
            colors = SliderDefaults.colors(thumbColor = Ember, activeTrackColor = Ember, inactiveTrackColor = Line))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val small = Small.copy(fontFeatureSettings = "tnum")
            Text(clock((drag ?: at.toFloat()).roundToInt()), style = small, color = if (drag != null) Ember else Dim); Text(clock(length), style = small, color = Dim)
        }
    }
}

/** One line for each stage, as long as the stage is. */
@Composable
private fun Progress(r: Running) {
    val done by animateFloatAsState(r.stageSeconds / r.program.stages[r.stage].seconds.coerceAtLeast(1).toFloat(), tween(1000, easing = LinearEasing), label = "stage time")
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        r.program.stages.forEachIndexed { i, s ->
            Canvas(Modifier.weight(s.seconds.coerceAtLeast(30).toFloat()).height(3.dp)) {
                val round = CornerRadius(size.height); drawRoundRect(Line, cornerRadius = round)
                val f = if (i < r.stage) 1f else if (i == r.stage) done.coerceIn(0f, 1f) else 0f
                if (f > 0) drawRoundRect(if (i == r.stage) Ember else Dim, size = Size(size.width * f, size.height), cornerRadius = round)
            }
        }
    }
}

/** The user's own volumes. They are kept for every later session. */
@Composable
fun Mix(voice: Boolean) {
    val data by Store.data.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        Volume("Tones", data.tones) { v -> Store.update { it.copy(tones = v) } }
        Volume("Noise", data.noise) { v -> Store.update { it.copy(noise = v) } }
        if (voice && data.speech) Volume("Guidance", data.voice, { Session.tryVoice() }) { v -> Store.update { it.copy(voice = v) }; Session.voiceLevel() }
    }
}

@Composable
private fun Volume(name: String, value: Int, released: () -> Unit = {}, set: (Int) -> Unit) = Row(Modifier.height(42.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(name, Modifier.width(78.dp), style = Small, color = Dim)
    Slider(value.toFloat(), { v -> (v / 5).roundToInt().times(5).let { if (it != value) set(it) } },
        Modifier.weight(1f).semantics { contentDescription = "$name volume" }, valueRange = 0f..100f, onValueChangeFinished = released,
        colors = SliderDefaults.colors(thumbColor = Bone, activeTrackColor = Dim, inactiveTrackColor = Line))
    Text(if (value == 0) "Off" else "$value%", Modifier.width(48.dp), style = Small, color = Dim, textAlign = TextAlign.End)
}

@Composable
private fun Ear(name: String, value: String, color: Color, align: Alignment.Horizontal) = Column(horizontalAlignment = align) {
    Text(name, style = Small, color = Dim); Text(value, style = Title.copy(fontFeatureSettings = "tnum"), color = color)
}

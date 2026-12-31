package app.outbound.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.outbound.Layer
import kotlin.math.hypot
import kotlin.math.roundToInt

val Night = Color(0xFF0B0908)
val Raised = Color(0xFF191513)
val Line = Color(0xFF3A322D)
val Bone = Color(0xFFEADFCF)
val Dim = Color(0xFFA89A8B)
/** Left ear. Also the action colour. */
val Ember = Color(0xFFFF6A3D)

private val scheme = darkColorScheme(
    primary = Ember, onPrimary = Night, secondary = Bone, onSecondary = Night,
    background = Night, onBackground = Bone, surface = Night, onSurface = Bone,
    surfaceVariant = Raised, onSurfaceVariant = Dim, outline = Line, outlineVariant = Line,
    surfaceContainerHigh = Raised, surfaceContainerHighest = Raised, secondaryContainer = Line, onSecondaryContainer = Bone,
)

val Display = TextStyle(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp)
val Title = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
val Body = TextStyle(fontSize = 16.sp, lineHeight = 23.sp)
val Small = TextStyle(fontSize = 14.sp, lineHeight = 19.sp)
val Number = TextStyle(fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Light, fontFeatureSettings = "tnum")

@Composable
fun OutboundTheme(content: @Composable () -> Unit) = MaterialTheme(scheme) {
    Surface(color = Night, contentColor = Bone, modifier = Modifier.fillMaxSize()) {
        ProvideTextStyle(Body, content)
    }
}

/**
 * Two ring sources, one per ear, spaced by each ear's frequency. Where they cross, they interfere,
 * which is what the brain does with the two tones.
 */
@Composable
fun Rings(layer: Layer, modifier: Modifier = Modifier, moving: Boolean = true, alpha: Float = 1f) {
    val time by produceState(0f, moving) {
        if (!moving) return@produceState
        val base = value
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { value = base + (it - t0) / 1e9f }
    }
    Canvas(modifier.clipToBounds()) {
        val gap = 11.dp.toPx() * (1.25f - (layer.left / 1200f).coerceIn(0f, 0.6f))
        // Exaggerates the difference between the ears so a few Hz is visible.
        val gapR = gap * (1f + (layer.right - layer.left).coerceIn(-40f, 40f) / 90f)
        val sep = size.width * 0.13f
        val reach = hypot(size.width, size.height) / 2 + sep
        fun source(x: Float, g: Float, c: Color) {
            var r = (time * 0.35f % 1f) * g
            while (r < reach) {
                if (r > 1f) drawCircle(c.copy(alpha = alpha * 0.75f * (1 - r / reach)), r, Offset(x, size.height / 2), style = Stroke(1.2.dp.toPx()))
                r += g
            }
        }
        source(size.width / 2 - sep, gap, Ember)
        source(size.width / 2 + sep, gapR, Bone)
    }
}

@Composable
fun Primary(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.heightIn(min = 54.dp), enabled, RoundedCornerShape(12.dp)) { Text(text, style = Body, fontWeight = FontWeight.Medium) }

/** A button that is plainly a button, without competing with [Primary]. */
@Composable
fun Outlined(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    OutlinedButton(onClick, modifier.heightIn(min = 50.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Dim),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Raised, contentColor = Bone), contentPadding = PaddingValues(horizontal = 8.dp)) { Text(text, style = Body, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Bone, onClick: () -> Unit) =
    TextButton(onClick, modifier.heightIn(min = 48.dp), enabled, RoundedCornerShape(12.dp), ButtonDefaults.textButtonColors(contentColor = color), contentPadding = PaddingValues(horizontal = 12.dp)) { Text(text, style = Body) }

@Composable
fun Choice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
        .background(if (selected) Bone else Color.Transparent)
        .border(1.dp, if (selected) Bone else Line, RoundedCornerShape(10.dp))
        .clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
) { Text(text, style = Small, color = if (selected) Night else Bone) }

@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, lines: Int = 1, enabled: Boolean = true) =
    OutlinedTextField(value, onChange, modifier.fillMaxWidth(), enabled = enabled, label = { Text(label) }, minLines = lines, textStyle = Body, shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Bone, disabledBorderColor = Line, disabledLabelColor = Dim))

@Composable
fun Toggle(title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!on) }.padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f).padding(end = 16.dp)) { Text(title); Text(detail, style = Small, color = Dim) }
    Switch(on, null)
}

/** A 0..10 rating. [save] runs when the finger lifts. */
@Composable
fun Rating(question: String, value: Int, onChange: (Int) -> Unit, save: () -> Unit = {}) = Column {
    Row { Text(question, Modifier.weight(1f).padding(end = 12.dp)); Text("$value") }
    Slider(value.toFloat(), { onChange(it.roundToInt()) }, Modifier.semantics { contentDescription = question }, valueRange = 0f..10f, steps = 9, onValueChangeFinished = save,
        colors = SliderDefaults.colors(inactiveTrackColor = Line, activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent))
}

/** Scrolling page with the standard margins. */
@Composable
fun Page(title: String?, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 22.dp).padding(bottom = 32.dp),
) {
    if (onBack != null) Quiet("Back", Modifier.offset(x = (-12).dp).padding(top = 4.dp), color = Dim, onClick = onBack) else Spacer(Modifier.height(24.dp))
    if (title != null) { Text(title, style = Display); Spacer(Modifier.height(14.dp)) }
    content()
}

@Composable
fun Confirm(title: String, body: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) = AlertDialog(
    onNo, { Quiet(yes, color = Ember) { onYes() } }, dismissButton = { Quiet("Keep") { onNo() } },
    title = { Text(title, style = Title) }, text = { Text(body) }, containerColor = Raised,
)

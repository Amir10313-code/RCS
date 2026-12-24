package ir.mashhad.rescue

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import dev.chrisbanes.haze.*

val Red = Color(0xFFC80D18)
private val LocalHaze = staticCompositionLocalOf { HazeState() }

@Composable fun RescueTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Color(0xFFFF5A62), onPrimary = Color.Black,
        background = Color(0xFF05080B), surface = Color(0xFF11171D))
    else lightColorScheme(primary = Red, onPrimary = Color.White,
        background = Color(0xFFEDF0F4), surface = Color.White)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
@Composable fun GlassBackground(content: @Composable () -> Unit) {
    val haze = remember { HazeState() }
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(c.background)) {
        Box(Modifier.fillMaxSize().hazeSource(haze), Alignment.Center) {
            Image(painterResource(R.drawable.wallpaper), null, Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth, alpha = 0.10f)
        }
        CompositionLocalProvider(LocalHaze provides haze, LocalContentColor provides c.onBackground, content = content)
    }
}
@Composable fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    val style = HazeStyle(backgroundColor = c.background, tint = HazeTint(c.surface.copy(alpha = 0.6f)),
        blurRadius = 20.dp, fallbackTint = HazeTint(c.surface.copy(alpha = 0.86f)))
    Column(modifier.clip(shape).hazeEffect(LocalHaze.current, style)
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(0.8f), c.onSurface.copy(0.12f))), shape)
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}
@Composable fun Field(label: String, value: String, number: Boolean = false, lines: Int = 1, change: (String) -> Unit) =
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, minLines = lines,
        singleLine = lines == 1,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))

@Composable fun <T> Choices(items: List<T>, selected: T, label: (T) -> String, pick: (T) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { FilterChip(it == selected, { pick(it) }, { Text(label(it)) }) }
    }
@Composable fun Confirm(text: String, dismiss: () -> Unit, yes: () -> Unit) = AlertDialog(
    onDismissRequest = dismiss, title = { Text("تأیید حذف") }, text = { Text(text) },
    confirmButton = { TextButton({ yes(); dismiss() }) { Text("حذف") } },
    dismissButton = { TextButton(dismiss) { Text("انصراف") } })

package ir.mashhad.rescue

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val Red = Color(0xFFD90A1C)
val Green = Color(0xFF087A3E)
private val Shape = RoundedCornerShape(20.dp)
private const val SCALE = 0.82f
/** ۴۸dp واقعی، در مقیاس فشرده. */
val MinTouch = 48.dp / SCALE

/** کل رابط حدود ۲۰٪ جمع‌تر؛ فونت فقط ۱۰٪ کوچک می‌شود. مقدار مطلق است و دوبار اعمال نمی‌شود. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Compact(content: @Composable () -> Unit) {
    val base = LocalContext.current.resources.displayMetrics.density
    val font = LocalConfiguration.current.fontScale
    CompositionLocalProvider(LocalDensity provides Density(base * SCALE, font * 1.1f),
        LocalMinimumInteractiveComponentSize provides MinTouch, content = content)
}

private val RedFill = Brush.verticalGradient(listOf(Color(0xFFEC0A22), Color(0xFFA8000F)))
private val DarkFill = Brush.linearGradient(listOf(Color(0xB81C2868), Color(0x9E080E36), Color(0xAD121A50)))
private val LightFill = Brush.linearGradient(listOf(Color(0xD1FFFFFF), Color(0xB3E6E9FA), Color(0xC2F4F5FF)))
/** بازتاب ظریف لبه بالا */
private val Shine = Brush.verticalGradient(0f to Color(0x2EFFFFFF), 0.18f to Color(0x0DFFFFFF), 0.45f to Color.Transparent)
private val Edge = Brush.linearGradient(listOf(Color(0xCCFF7A9C), Color(0x99A9B4FF), Color(0x555563C8), Color(0xCCFF5A7E)))
private val RedEdge = SolidColor(Color(0xFFFF7A86))

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable fun RescueTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Red, onPrimary = Color.White,
        background = Color(0xFF000323), surface = Color(0xFF111A52), onSurfaceVariant = Color(0xFFB7BDE6),
        outline = Color(0xFF5560B8))
    else lightColorScheme(primary = Color(0xFFC80A19), onPrimary = Color.White,
        background = Color(0xFFEDEFF8), surface = Color.White, onSurfaceVariant = Color(0xFF444B78),
        outline = Color(0xFF8D93C4))
    val assets = LocalContext.current.assets
    val type = remember {
        val family = if (assets.list("fonts")?.contains("Vazirmatn.ttf") == true)
            FontFamily(Font("fonts/Vazirmatn.ttf", assets)) else FontFamily.Default
        val t = Typography()
        Typography(headlineSmall = t.headlineSmall.copy(fontFamily = family),
            titleLarge = t.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
            titleMedium = t.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
            bodyLarge = t.bodyLarge.copy(fontFamily = family), bodyMedium = t.bodyMedium.copy(fontFamily = family),
            bodySmall = t.bodySmall.copy(fontFamily = family), labelLarge = t.labelLarge.copy(fontFamily = family))
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, typography = type) { Compact(content) }
    }
}

@Composable private fun isDark() = MaterialTheme.colorScheme.background.red < 0.5f

/** یک تصویر مات و آماده؛ بدون لایه‌های روی‌هم. */
@Composable fun AppBackground(content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(c.background)) {
        Image(painterResource(if (isDark()) R.drawable.bg_dark else R.drawable.bg_light), null, Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        CompositionLocalProvider(LocalContentColor provides c.onBackground, content = content)
    }
}

/** کارت سبک: گرادیان و حاشیه، بدون سایه و blur. */
@Composable fun Modifier.glass(selected: Boolean = false, onClick: (() -> Unit)? = null): Modifier =
    clip(Shape).background(if (selected) RedFill else if (isDark()) DarkFill else LightFill)
        .background(Shine).border(1.dp, if (selected) RedEdge else Edge, Shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

@Composable fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.glass(onClick = onClick).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, content)

/** کادر داخلی کارت‌ها با متن وسط‌چین. */
@Composable fun Panel(modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.onSurface.copy(0.07f))
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), RoundedCornerShape(14.dp)).padding(10.dp),
        Arrangement.Center, Alignment.CenterHorizontally, content)

@Composable fun Choice(text: String, icon: ImageVector?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Row(modifier.heightIn(min = MinTouch).glass(selected, onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.Center, Alignment.CenterVertically) {
        val color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        if (icon != null) { Icon(icon, null, tint = color); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
@Composable fun <T> Choices(items: List<T>, selected: T, label: (T) -> String, icon: (T) -> ImageVector? = { null }, pick: (T) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        items.forEach { Choice(label(it), icon(it), it == selected, Modifier.weight(1f)) { pick(it) } }
    }
@Composable fun Tag(text: String, color: Color = Red, modifier: Modifier = Modifier) =
    Text(text, modifier.clip(RoundedCornerShape(12.dp)).background(color).padding(horizontal = 12.dp, vertical = 6.dp),
        color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)

@Composable fun Field(label: String, value: String, number: Boolean = false, lines: Int = 1, icon: ImageVector? = null, change: (String) -> Unit) =
    OutlinedTextField(value, change, Modifier.fillMaxWidth().heightIn(min = MinTouch),
        label = { Text(label) }, minLines = lines, singleLine = lines == 1, shape = Shape,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
        leadingIcon = icon?.let { { Icon(it, null) } },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(0.68f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(0.68f)),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))

@Composable fun Logo(size: Dp) = Image(painterResource(R.drawable.logo), "آرم برنامه",
    Modifier.size(size).clip(RoundedCornerShape(size / 5)))

/** دکمه بازگشت و عنوان در راست، نام و آیکون برنامه در چپ. */
@Composable fun Header(title: String?, onBack: () -> Unit, onProfile: () -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (title != null) Choice(title, Icons.Filled.ChevronRight, false, onClick = onBack)
            else Choice("خوش آمدید", Icons.Filled.Person, false, onClick = onProfile)
        }
        Text("همراه سازمانی\nامداد و نجات مشهد", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        Logo(52.dp)
    }

@Composable fun Confirm(text: String, dismiss: () -> Unit, yes: () -> Unit) = AlertDialog(
    onDismissRequest = dismiss, title = { Text("تأیید حذف") }, text = { Text(text) },
    confirmButton = { TextButton({ yes(); dismiss() }) { Text("حذف") } },
    dismissButton = { TextButton(dismiss) { Text("انصراف") } })

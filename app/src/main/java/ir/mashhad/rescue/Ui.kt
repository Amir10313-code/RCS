package ir.mashhad.rescue

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider

val Red = Color(0xFFE0102A)
val Green = Color(0xFF0C9A4A)
private val Shape = RoundedCornerShape(20.dp)
private const val SCALE = 0.82f
/** ۴۸dp واقعی، در مقیاس فشرده. */
val MinTouch = 48.dp / SCALE

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Compact(content: @Composable () -> Unit) {
    val base = LocalContext.current.resources.displayMetrics.density
    val font = LocalConfiguration.current.fontScale
    CompositionLocalProvider(LocalDensity provides Density(base * SCALE, font * 1.1f),
        LocalMinimumInteractiveComponentSize provides MinTouch, content = content)
}

/** تصویر ازپیش‌مات‌شده و اندازه صفحه؛ هر جزء بخش پشت خودش را می‌کشد. */
private class Backdrop(val blur: ImageBitmap, val size: () -> IntSize)
private val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

private val Top = Brush.verticalGradient(0f to Color(0x47FFFFFF), 0.12f to Color(0x17FFFFFF), 0.45f to Color.Transparent)
private val Side = Brush.horizontalGradient(0f to Color(0x24FFFFFF), 0.3f to Color.Transparent)
private val Edge = Brush.linearGradient(listOf(Color(0xF2FFFFFF), Color(0x66B9C4FF), Color(0x26FFFFFF), Color(0xB3FF6B8B)))
// شب: شیشه تیره سرمه‌ای، بنفش و زرشکی با حاشیه کم‌نور
private val NightFill = Brush.linearGradient(listOf(Color(0x8C0E1440), Color(0x801F0F38), Color(0x8A360C28)))
private val DayFill = Brush.linearGradient(listOf(Color(0xA8FFFFFF), Color(0x99F4F6FF), Color(0xA8FFF0F6)))
private val NightTop = Brush.verticalGradient(0f to Color(0x1AFFFFFF), 0.12f to Color(0x08FFFFFF), 0.45f to Color.Transparent)
private val NightSide = Brush.horizontalGradient(0f to Color(0x0DFFFFFF), 0.3f to Color.Transparent)
private val NightEdge = Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x338A7BD0), Color(0x1AFFFFFF), Color(0x55B04A6E)))
private val RedEdge = Brush.linearGradient(listOf(Color(0xFFFFD0D6), Color(0x80FF6B7E), Color(0xE6FF8A98)))

@Composable fun isDark() = MaterialTheme.colorScheme.background.red < 0.5f

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable fun RescueTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Color(0xFFFF6674), onPrimary = Color.White,
        background = Color(0xFF070A30), surface = Color(0xFF111A52), surfaceContainer = Color(0xF2111A52),
        onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = Color(0xFFE1E4FF),
        outline = Color(0xFFAAB4FF))
    else lightColorScheme(primary = Color(0xFFB80818), onPrimary = Color.White,
        background = Color(0xFFF0F1FC), surface = Color.White, surfaceContainer = Color(0xF7FFFFFF),
        onBackground = Color(0xFF11142E), onSurface = Color(0xFF11142E), onSurfaceVariant = Color(0xFF2D3260),
        outline = Color(0xFF6F78B8))
    val assets = LocalContext.current.assets
    val type = remember(dark) {
        // فایل‌ها هنگام ساخت در GitHub دریافت می‌شوند
        val present = assets.list("fonts").orEmpty().toSet()
        val weights = listOf("Medium" to FontWeight.Medium, "Bold" to FontWeight.Bold, "ExtraBold" to FontWeight.ExtraBold)
        val family = if (weights.all { "Vazirmatn-${it.first}.ttf" in present })
            FontFamily(weights.map { Font("fonts/Vazirmatn-${it.first}.ttf", assets, it.second) })
        else FontFamily.Default
        val shadow = Shadow(if (dark) Color(0x99000014) else Color(0x66FFFFFF), Offset(0f, 2f), 5f)
        fun TextStyleOf(s: androidx.compose.ui.text.TextStyle, w: FontWeight) =
            s.copy(fontFamily = family, fontWeight = w, shadow = shadow)
        val t = Typography()
        Typography(headlineSmall = TextStyleOf(t.headlineSmall, FontWeight.ExtraBold),
            titleLarge = TextStyleOf(t.titleLarge, FontWeight.ExtraBold),
            titleMedium = TextStyleOf(t.titleMedium, FontWeight.Bold),
            bodyLarge = TextStyleOf(t.bodyLarge, FontWeight.Medium),
            bodyMedium = TextStyleOf(t.bodyMedium, FontWeight.Medium),
            bodySmall = TextStyleOf(t.bodySmall, FontWeight.Medium),
            labelLarge = TextStyleOf(t.labelLarge, FontWeight.Bold))
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, typography = type) { Compact(content) }
    }
}

@Composable fun AppBackground(content: @Composable () -> Unit) {
    val dark = isDark()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val blur = ImageBitmap.imageResource(if (dark) R.drawable.blur_dark else R.drawable.blur_light)
    val backdrop = remember(blur) { Backdrop(blur) { size } }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).onSizeChanged { size = it }) {
        Image(painterResource(if (dark) R.drawable.bg_dark else R.drawable.bg_light), null, Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        CompositionLocalProvider(LocalBackdrop provides backdrop,
            LocalContentColor provides MaterialTheme.colorScheme.onBackground, content = content)
    }
}

private fun DrawScope.backdrop(b: Backdrop, pos: Offset) {
    val root = b.size()
    if (root == IntSize.Zero) return
    val scale = maxOf(root.width / b.blur.width.toFloat(), root.height / b.blur.height.toFloat())
    val w = (b.blur.width * scale).toInt()
    val h = (b.blur.height * scale).toInt()
    translate((root.width - w) / 2f - pos.x, (root.height - h) - pos.y) {
        drawImage(b.blur, dstSize = IntSize(w, h))
    }
}

/** شیشه: سایه نرم، پس‌زمینه مات، لایه کم‌غلظت، بازتاب و حاشیه. */
@Composable fun Modifier.glass(selected: Boolean = false, onClick: (() -> Unit)? = null, fill: Color? = null): Modifier {
    val back = LocalBackdrop.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    val dark = isDark()
    val tint: Brush = fill?.let { SolidColor(it) }
        ?: if (selected) SolidColor(Color(0xCCE0102A)) else if (dark) NightFill else DayFill
    return onGloballyPositioned { pos = it.positionInRoot() }
        .drawBehind {
            val radius = CornerRadius(20.dp.toPx())
            for (i in 1..3) drawRoundRect(Color(0x14000010), Offset(-i.dp.toPx() / 2, i * 1.5.dp.toPx()),
                androidx.compose.ui.geometry.Size(size.width + i.dp.toPx(), size.height), radius)
        }
        .clip(Shape)
        .drawBehind {
            if (back != null) backdrop(back, pos)
            drawRect(tint); drawRect(if (dark) NightTop else Top); drawRect(if (dark) NightSide else Side)
        }
        .border(1.dp, if (selected) RedEdge else if (dark) NightEdge else Edge, Shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
}

@Composable fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.glass(onClick = onClick).padding(10.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally, content)

/** لایه داخلی، روشن‌تر از کارت مادر. */
@Composable fun Panel(modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(if (isDark()) 0.06f else 0.45f))
        .background(if (isDark()) NightTop else Top).border(1.dp, if (isDark()) NightEdge else Edge, RoundedCornerShape(14.dp)).padding(9.dp),
        Arrangement.Center, Alignment.CenterHorizontally, content)

@Composable fun Choice(text: String, icon: ImageVector?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Row(modifier.heightIn(min = MinTouch).glass(selected, onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.Center, Alignment.CenterVertically) {
        val color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        if (icon != null) { Icon(icon, null, tint = color); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
@Composable fun <T> Choices(items: List<T>, selected: T, label: (T) -> String, icon: (T) -> ImageVector? = { null }, pick: (T) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        items.forEach { Choice(label(it), icon(it), it == selected, Modifier.weight(1f)) { pick(it) } }
    }
@Composable fun Tag(text: String, color: Color = Red, modifier: Modifier = Modifier) =
    Text(text, modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.85f)).background(Top)
        .border(1.dp, Color.White.copy(0.45f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        color = Color.White, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))

@Composable fun Field(label: String, value: String, number: Boolean = false, lines: Int = 1, icon: ImageVector? = null, change: (String) -> Unit) =
    TextField(value, change, Modifier.fillMaxWidth().heightIn(min = MinTouch).glass(),
        label = { Text(label) }, minLines = lines, singleLine = lines == 1,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
        leadingIcon = icon?.let { { Icon(it, null) } },
        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))

@Composable fun Logo(size: Dp) = Image(painterResource(R.drawable.logo), "آرم برنامه",
    Modifier.size(size).clip(RoundedCornerShape(size / 5)))

@Composable fun Header(title: String?, onBack: () -> Unit, onProfile: () -> Unit) =
    Row(Modifier.fillMaxWidth().glass().padding(6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (title != null) Choice(title, Icons.Filled.ChevronRight, false, onClick = onBack)
            else Choice("خوش آمدید", Icons.Filled.Person, false, onClick = onProfile)
        }
        Text("همراه سازمانی\nامداد و نجات مشهد", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        Logo(50.dp)
    }

/** blur زنده پشت پنجره در اندروید ۱۲ به بعد؛ در قدیمی‌ترها همان شیشه مات دیده می‌شود. */
@Composable fun BlurBehind() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        if (Build.VERSION.SDK_INT >= 31 && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 80 }
            window.setDimAmount(0.3f)
        }
    }
}

@Composable fun GlassDialog(onDismissRequest: () -> Unit, title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit, text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null) = Dialog(onDismissRequest) {
    BlurBehind()
    Compact {
        val colors = MaterialTheme.colorScheme
        MaterialTheme(colorScheme = colors.copy(primary = colors.onSurface), typography = MaterialTheme.typography) {
            Glass(Modifier.fillMaxWidth()) {
                ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
                text?.invoke()
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    Box(Modifier.glass()) { confirmButton() }
                    if (dismissButton != null) Box(Modifier.glass()) { dismissButton() }
                }
            }
        }
    }
}

@Composable fun Confirm(text: String, dismiss: () -> Unit, yes: () -> Unit) = GlassDialog(
    onDismissRequest = dismiss, title = { Text("تأیید حذف") }, text = { Text(text) },
    confirmButton = { TextButton({ yes(); dismiss() }) { Text("حذف") } },
    dismissButton = { TextButton(dismiss) { Text("انصراف") } })

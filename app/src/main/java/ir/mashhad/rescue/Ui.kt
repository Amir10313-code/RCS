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

// شب: شیشه تیره سرمه‌ای، بنفش و زرشکی با حاشیه کم‌نور
private val NightFill = Brush.linearGradient(listOf(Color(0x8C0E1440), Color(0x801F0F38), Color(0x8A360C28)))
private val NightTop = Brush.verticalGradient(0f to Color(0x1AFFFFFF), 0.12f to Color(0x08FFFFFF), 0.45f to Color.Transparent)
private val NightSide = Brush.horizontalGradient(0f to Color(0x0DFFFFFF), 0.3f to Color.Transparent)
private val NightEdge = Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x338A7BD0), Color(0x1AFFFFFF), Color(0x55B04A6E)))
private val RedEdge = Brush.linearGradient(listOf(Color(0xFFFFD0D6), Color(0x80FF6B7E), Color(0xE6FF8A98)))


@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable fun RescueTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(primary = Color(0xFFFF6674), onPrimary = Color.White,
        background = Color(0xFF070A30), surface = Color(0xFF111A52), surfaceContainer = Color(0xF2111A52),
        onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = Color(0xFFE1E4FF),
        outline = Color(0xFFAAB4FF))
    val assets = LocalContext.current.assets
    val type = remember {
        // فایل‌ها هنگام ساخت در GitHub دریافت می‌شوند
        val present = assets.list("fonts").orEmpty().toSet()
        val weights = listOf("Medium" to FontWeight.Medium, "Bold" to FontWeight.Bold, "ExtraBold" to FontWeight.ExtraBold)
        val family = if (weights.all { "Vazirmatn-${it.first}.ttf" in present })
            FontFamily(weights.map { Font("fonts/Vazirmatn-${it.first}.ttf", assets, it.second) })
        else FontFamily.Default
        val shadow = Shadow(Color(0x99000014), Offset(0f, 2f), 5f)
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
    var size by remember { mutableStateOf(IntSize.Zero) }
    val blur = ImageBitmap.imageResource(R.drawable.blur_dark)
    val backdrop = remember(blur) { Backdrop(blur) { size } }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).onSizeChanged { size = it }) {
        Image(painterResource(R.drawable.bg_dark), null, Modifier.fillMaxSize(),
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
    val tint: Brush = fill?.let { SolidColor(it) }
        ?: if (selected) SolidColor(Color(0xCCE0102A)) else NightFill
    return onGloballyPositioned { pos = it.positionInRoot() }
        .drawBehind {
            val radius = CornerRadius(20.dp.toPx())
            for (i in 1..3) drawRoundRect(Color(0x14000010), Offset(-i.dp.toPx() / 2, i * 1.5.dp.toPx()),
                androidx.compose.ui.geometry.Size(size.width + i.dp.toPx(), size.height), radius)
        }
        .clip(Shape)
        .drawBehind {
            if (back != null) backdrop(back, pos)
            drawRect(tint); drawRect(NightTop); drawRect(NightSide)
        }
        .border(1.dp, if (selected) RedEdge else NightEdge, Shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
}

@Composable fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.glass(onClick = onClick).padding(10.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally, content)

/** لایه داخلی، روشن‌تر از کارت مادر. */
@Composable fun Panel(modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(0.06f))
        .background(NightTop).border(1.dp, NightEdge, RoundedCornerShape(14.dp)).padding(9.dp),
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
    Text(text, modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.85f)).background(NightTop)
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

/** دکمه شیشه‌ای رنگی */
@Composable fun ColorButton(text: String, icon: ImageVector, fill: Color, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Row(modifier.heightIn(min = MinTouch).glass(onClick = onClick, fill = fill)
        .border(1.dp, fill.copy(alpha = 0.9f), Shape).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.Center, Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }

@Composable fun DangerButton(text: String, onClick: () -> Unit) =
    ColorButton(text, Icons.Filled.Delete, Color(0x66E0102A), Modifier.widthIn(min = 150.dp), onClick)

/** هاله نرم دور جزء، بدون blur زنده */
fun Modifier.halo(color: Color) = drawBehind {
    for (i in 1..4) {
        val g = i * 1.6.dp.toPx()
        drawRoundRect(color.copy(alpha = 0.08f), Offset(-g, -g),
            androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(18.dp.toPx() + g))
    }
}

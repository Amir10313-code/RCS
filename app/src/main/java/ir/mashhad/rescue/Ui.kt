package ir.mashhad.rescue

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

val Red = Color(0xFFE30A1C)
val Glow = Color(0xFFFF3048)
val Green = Color(0xFF087A3E)
private val Pill = RoundedCornerShape(22.dp)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable fun RescueTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Red, onPrimary = Color.White,
        background = Color(0xFF080C24), surface = Color(0xFF151B3D), onSurfaceVariant = Color(0xFFAEB4DA),
        outline = Color(0xFF6C74A8))
    else lightColorScheme(primary = Color(0xFFC80A19), onPrimary = Color.White,
        background = Color(0xFFEDEFF8), surface = Color.White, onSurfaceVariant = Color(0xFF4B5175),
        outline = Color(0xFF8D93BA))
    val assets = LocalContext.current.assets
    val family = remember {
        if (assets.list("fonts")?.contains("Vazirmatn.ttf") == true)
            FontFamily(Font("fonts/Vazirmatn.ttf", assets)) else FontFamily.Default
    }
    val t = Typography()
    val type = Typography(headlineSmall = t.headlineSmall.copy(fontFamily = family),
        titleLarge = t.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        bodyLarge = t.bodyLarge.copy(fontFamily = family), bodyMedium = t.bodyMedium.copy(fontFamily = family),
        bodySmall = t.bodySmall.copy(fontFamily = family), labelLarge = t.labelLarge.copy(fontFamily = family))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, typography = type, content = content)
    }
}

@Composable fun AppBackground(content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val alpha = if (c.background.red < 0.5f) 1f else 0.2f
    Box(Modifier.fillMaxSize().background(c.background)) {
        Box(Modifier.align(Alignment.TopCenter)) {
            Image(painterResource(R.drawable.art_top), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth, alpha = alpha)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to c.background)))
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            Image(painterResource(R.drawable.art_bottom), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth, alpha = alpha)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to c.background, 0.35f to Color.Transparent)))
        }
        CompositionLocalProvider(LocalContentColor provides c.onBackground, content = content)
    }
}

/** سطح شیشه‌ای: گرادیان نیمه‌شفاف، حاشیه روشن و درخشش قرمز. */
@Composable fun Modifier.glass(selected: Boolean = false, onClick: (() -> Unit)? = null): Modifier {
    val c = MaterialTheme.colorScheme
    val fill = if (selected) listOf(Color(0xFFFF1F30), Color(0xFFA80012))
        else listOf(c.surface.copy(alpha = 0.92f), c.background.copy(alpha = 0.85f))
    return this.shadow(10.dp, Pill, ambientColor = Glow, spotColor = Glow).clip(Pill)
        .background(Brush.linearGradient(fill))
        .border(1.5.dp, Brush.linearGradient(listOf(Glow, c.outline.copy(0.7f), c.outline.copy(0.4f), Glow)), Pill)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
}
@Composable fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.glass(onClick = onClick).padding(14.dp), Arrangement.spacedBy(8.dp), content = content)

@Composable fun Choice(text: String, icon: ImageVector?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Row(modifier.heightIn(min = 52.dp).glass(selected, onClick).padding(12.dp), Arrangement.Center, Alignment.CenterVertically) {
        val color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        if (icon != null) { Icon(icon, null, tint = color); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, style = MaterialTheme.typography.titleMedium)
    }
@Composable fun <T> Choices(items: List<T>, selected: T, label: (T) -> String, icon: (T) -> ImageVector? = { null }, pick: (T) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        items.forEach { Choice(label(it), icon(it), it == selected, Modifier.weight(1f)) { pick(it) } }
    }
@Composable fun Tag(text: String, color: Color = Red, modifier: Modifier = Modifier) =
    Text(text, modifier.clip(RoundedCornerShape(10.dp)).background(color).padding(horizontal = 12.dp, vertical = 6.dp),
        color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        style = MaterialTheme.typography.titleMedium)

@Composable fun Field(label: String, value: String, number: Boolean = false, lines: Int = 1, icon: ImageVector? = null, change: (String) -> Unit) =
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, minLines = lines,
        singleLine = lines == 1, shape = Pill,
        leadingIcon = icon?.let { { Icon(it, null) } },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (number) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Text))

@Composable fun Logo(size: Dp) = Image(painterResource(R.drawable.logo), "آرم برنامه", Modifier.size(size).clip(RoundedCornerShape(size / 5)))

@Composable fun Header(title: String?, onBack: () -> Unit, onProfile: () -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (title != null) Choice(title, Icons.Filled.ChevronRight, false, onClick = onBack)
        else Choice("خوش آمدید", Icons.Filled.Person, false, onClick = onProfile)
        Spacer(Modifier.weight(1f))
        Text("همراه سازمانی\nامداد و نجات مشهد", style = MaterialTheme.typography.bodySmall)
        Logo(52.dp)
    }

@Composable fun Confirm(text: String, dismiss: () -> Unit, yes: () -> Unit) = AlertDialog(
    onDismissRequest = dismiss, title = { Text("تأیید حذف") }, text = { Text(text) },
    confirmButton = { TextButton({ yes(); dismiss() }) { Text("حذف") } },
    dismissButton = { TextButton(dismiss) { Text("انصراف") } })

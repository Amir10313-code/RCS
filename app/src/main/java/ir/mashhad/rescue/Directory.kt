package ir.mashhad.rescue

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

object Directory {
    val ids = """700 سامانه پاسخگویی اضطراری
701 رئیس
702 معاون و مسئول امداد و نجات
703 مسئول عملیات
704 مسئول لجستیک
705 پایگاه ملک‌آباد (شهید جعفری)
706 پایگاه امام رضا (ع) (آبروان)
707 پایگاه شهید رئیسی
708 خودروی پیشرو کمکدار
709 آمبولانس
710 منطقه یک
711 مسئول امداد منطقه یک
720 منطقه دو
721 مسئول امداد منطقه دو
730 منطقه سه
731 مسئول امداد منطقه سه
740 منطقه چهار
741 مسئول امداد منطقه چهار
750 منطقه ثامن
751 مسئول امداد منطقه ثامن
800 EOC مرکز کنترل عملیات و پاسخگویی اضطراری خراسان رضوی""".lines()
        .map { it.substringBefore(' ').toInt() to it.substringAfter(' ') }
    val phones = mapOf(
        700 to listOf("05133434777"), 705 to listOf("09157378381", "09369872841"), 706 to listOf("09393280052"),
        710 to listOf("05137638185"), 730 to listOf("05133434777"), 750 to listOf("05138593321"), 720 to listOf("05136634557"), 740 to listOf("05138652067"))
    private fun norm(s: String) = latin(s).replace('ي', 'ی').replace('ك', 'ک').replace("\u200C", "").replace(" ", "").lowercase()
    fun matches(q: String, id: Int, name: String, radio: Boolean = true) = norm(q).let {
        it in norm(name) || it in id.toString() || (radio && id == 700 && it.length >= 3 && it in "51100")
    }
}

private data class Base(val id: Int, val address: String, val units: List<String>, val fixed: Boolean)
private val bases = listOf(
    Base(705, "کیلومتر 40 مشهد به نیشابور", listOf("امداد 31", "نجات 31"), true),
    Base(706, "کیلومتر 35 مشهد به سرخس", listOf("امداد 32", "نجات 32"), true),
    Base(707, "فداییان 12", listOf("امداد 33", "نجات 33"), false))

@Composable private fun Listing(tabs: List<String>, icons: List<ImageVector>, content: LazyListScope.(Int, String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var q by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
        Field("جستجو با نام یا کد", q, icon = Icons.Filled.Search) { q = it }
        Choices(listOf(0, 1), tab, { tabs[it] }, { icons[it] }) { tab = it }
        val list = remember(tab) { LazyListState() }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp)) { content(tab, q) }
    }
}

@Composable private fun Entry(id: Int, name: String, radio: Boolean, extra: @Composable ColumnScope.() -> Unit = {}) =
    Glass(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(fa(id), Red, Modifier.width(84.dp))
            Text(name, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            if (radio && id == 700) Tag(fa(51100), Green, Modifier.width(84.dp))
        }
        extra()
    }

private val centers = listOf("۱" to "05137638185", "۲" to "05136634557", "۳" to "05133434777",
    "۴" to "05138652067", "ثامن" to "05138593321").map { "مرکز پیام منطقه ${it.first}" to it.second }

private fun dial(context: Context, number: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
        .onFailure { Toast.makeText(context, "برنامه تماس پیدا نشد", Toast.LENGTH_SHORT).show() }
}
private fun eitaa(context: Context) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://eitaa.com/EOC112_KHR"))) }
        .onFailure { Toast.makeText(context, "برنامه‌ای برای باز کردن لینک ایتا پیدا نشد", Toast.LENGTH_LONG).show() }
}
@Composable private fun CallButton(number: String) {
    val context = LocalContext.current
    Choice(fa(number), Icons.Filled.Call, true, Modifier.fillMaxWidth()) { dial(context, number) }
}

@Composable private fun DutyOfficer() {
    val context = LocalContext.current
    val number = "09155199343"
    Glass(Modifier.fillMaxWidth()) {
        Panel { Text("مدیر کشیک EOC", style = MaterialTheme.typography.titleLarge) }
        Text(fa(number), style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            ColorButton("تماس", Icons.Filled.Call, Color(0xCCE0102A), Modifier.weight(1f)) { dial(context, number) }
            ColorButton("ایتا", Icons.Filled.Chat, Color(0xCCF07C00), Modifier.weight(1f)) { eitaa(context) }
        }
    }
}

@Composable fun ContactsScreen() = Listing(listOf("تلفن", "بی‌سیم"), listOf(Icons.Filled.Call, Icons.Filled.Radio)) { tab, q ->
    if (tab == 0) item(key = "duty") { DutyOfficer() }
    items(Directory.ids.filter { (id, name) -> (tab == 1 || id in Directory.phones) && Directory.matches(q, id, name) },
        key = { it.first }) { (id, name) ->
        Entry(id, name, true) { if (tab == 0) Directory.phones[id].orEmpty().forEach { CallButton(it) } }
    }
}

@Composable private fun GlowBadge(text: String, icon: ImageVector, color: Color, modifier: Modifier) =
    Row(modifier.halo(color).clip(RoundedCornerShape(16.dp))
        .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.55f))))
        .border(1.5.dp, Brush.verticalGradient(listOf(Color.White.copy(0.8f), color)), RoundedCornerShape(16.dp))
        .padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.Center, Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }

/** کادر شیشه‌ای با حاشیه نورانی */
@Composable private fun Lit(color: Color, modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.halo(color).glass()
        .border(1.5.dp, Brush.linearGradient(listOf(Color.White.copy(0.7f), color, color.copy(0.3f), color)), RoundedCornerShape(20.dp))
        .background(Brush.radialGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)))
        .padding(9.dp), Arrangement.Center, Alignment.CenterHorizontally, content)

@Composable private fun Vehicle(unit: String, image: Int, color: Color, modifier: Modifier) =
    Lit(color, modifier) {
        Image(painterResource(image), null, Modifier.fillMaxWidth().height(84.dp), contentScale = ContentScale.Fit)
        Text(fa(unit), style = MaterialTheme.typography.titleMedium)
    }

@Composable private fun BaseCard(b: Base) =
    Glass(Modifier.fillMaxWidth()) {
        Lit(Color(0xFF7C8CFF)) {
            Text(Directory.ids.first { it.first == b.id }.second, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            GlowBadge(fa(b.id), Icons.Filled.LocationOn, Color(0xFFE0102A), Modifier.weight(1f))
            if (b.fixed) GlowBadge("ثابت", Icons.Filled.PushPin, Color(0xFF2F62E8), Modifier.weight(1f))
            else GlowBadge("موقت", Icons.Filled.Schedule, Color(0xFF0C9A4A), Modifier.weight(1f))
        }
        Lit(Color(0xFF9B6CFF)) { Text(fa(b.address), textAlign = TextAlign.Center) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Vehicle(b.units[0], R.drawable.veh_ambulance, Color(0xFF4FA8FF), Modifier.weight(1f))
            Vehicle(b.units[1], R.drawable.veh_rescue, Color(0xFFFF5563), Modifier.weight(1f))
        }
        Directory.phones[b.id].orEmpty().forEach { CallButton(it) }
        if (b.id !in Directory.phones) Text("بدون تلفن")
    }

@Composable fun BasesScreen() = Listing(listOf("پایگاه‌ها", "شناسه‌ها"), listOf(Icons.Filled.AccountBalance, Icons.Filled.Badge)) { tab, q ->
    val found = Directory.ids.filter { (id, name) -> Directory.matches(q, id, name, radio = false) }
    if (tab == 1) items(found, key = { it.first }) { (id, name) -> Entry(id, name, false) }
    else {
        items(bases.filter { b -> found.any { it.first == b.id } }, key = { it.id }) { BaseCard(it) }
        items(centers.filter { Directory.matches(q, 0, it.first, radio = false) || latin(q) in it.second },
            key = { it.first }) { (name, number) ->
            Glass(Modifier.fillMaxWidth()) {
                Panel { Text(name, style = MaterialTheme.typography.titleMedium) }
                CallButton(number)
            }
        }
    }
}

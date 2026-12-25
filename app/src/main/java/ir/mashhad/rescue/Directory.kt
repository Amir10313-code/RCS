package ir.mashhad.rescue

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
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
    fun matches(q: String, id: Int, name: String) = norm(q).let { it in norm(name) || it in id.toString() }
}

private data class Base(val id: Int, val address: String, val units: List<String>, val fixed: Boolean)
private val bases = listOf(
    Base(705, "کیلومتر 40 مشهد به نیشابور", listOf("امداد 31", "نجات 31"), true),
    Base(706, "کیلومتر 35 مشهد به سرخس", listOf("امداد 32", "نجات 32"), true),
    Base(707, "فداییان 12", listOf("امداد 33", "نجات 33"), false))

@Composable private fun Listing(tabs: List<String>, content: LazyListScope.(Int, String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var q by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(4.dp), Arrangement.spacedBy(12.dp)) {
        Field("جستجو با نام یا کد", q, icon = Icons.Filled.Search) { q = it }
        Choices(listOf(0, 1), tab, { tabs[it] }) { tab = it }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
            content(tab, q)
        }
    }
}
@Composable private fun Entry(id: Int, name: String, extra: @Composable ColumnScope.() -> Unit) =
    Glass(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(fa(id))
            Text(if (id == 700) "$name | بی‌سیم: ${fa(51100)}" else name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        }
        extra()
    }
@Composable private fun Phones(id: Int) {
    val context = LocalContext.current
    Directory.phones[id].orEmpty().forEach { number ->
        Choice(fa(number), Icons.Filled.Call, false, Modifier.fillMaxWidth()) { dial(context, number) }
    }
}

private val centers = listOf("۱" to "05137638185", "۲" to "05136634557", "۳" to "05133434777",
    "۴" to "05138652067", "ثامن" to "05138593321").map { "مرکز پیام منطقه ${it.first}" to it.second }

private fun dial(context: Context, number: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
        .onFailure { Toast.makeText(context, "برنامه تماس پیدا نشد", Toast.LENGTH_SHORT).show() }
}
private fun eitaa(context: Context, number: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("phone", number))
    val intent = context.packageManager.getLaunchIntentForPackage("ir.eitaa.messenger")
    val text = if (intent == null) "شماره کپی شد؛ برنامه ایتا نصب نیست" else "شماره کپی شد"
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    intent?.let { runCatching { context.startActivity(it) } }
}
@Composable private fun DutyOfficer() {
    val context = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    val number = "09155199343"
    Choice("مدیر کشیک EOC\n${fa(number)}", Icons.Filled.Star, true, Modifier.fillMaxWidth()) { ask = true }
    if (ask) AlertDialog(onDismissRequest = { ask = false }, title = { Text("مدیر کشیک EOC") },
        confirmButton = { TextButton({ ask = false; dial(context, number) }) { Text("تماس") } },
        dismissButton = { TextButton({ ask = false; eitaa(context, number) }) { Text("پیام در ایتا") } })
}

@Composable fun ContactsScreen() = Listing(listOf("تلفن", "بی‌سیم")) { tab, q ->
    item { DutyOfficer() }
    items(Directory.ids.filter { (id, name) -> (tab == 1 || id in Directory.phones) && Directory.matches(q, id, name) }) { (id, name) ->
        Entry(id, name) { if (tab == 0) Phones(id) }
    }
}

@Composable fun BasesScreen() = Listing(listOf("پایگاه‌ها", "شناسه‌ها")) { tab, q ->
    val found = Directory.ids.filter { (id, name) -> Directory.matches(q, id, name) }
    if (tab == 1) items(found) { (id, name) -> Entry(id, name) {} }
    else {
        items(bases.filter { b -> found.any { it.first == b.id } }) { b ->
            Entry(b.id, Directory.ids.first { it.first == b.id }.second) {
                Tag(if (b.fixed) "ثابت" else "موقت", if (b.fixed) Red else Color(0xFF087A3E))
                Text(fa(b.address))
                b.units.forEachIndexed { i, unit ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(painterResource(if (i == 0) R.drawable.ic_ambulance else R.drawable.ic_rescue), null, Modifier.size(48.dp, 34.dp))
                        Text(fa(unit))
                    }
                }
                if (b.id in Directory.phones) Phones(b.id) else Text("بدون تلفن")
            }
        }
        items(centers.filter { Directory.matches(q, 0, it.first) || latin(q) in it.second }) { (name, number) ->
            val context = LocalContext.current
            Glass(Modifier.fillMaxWidth()) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Choice(fa(number), Icons.Filled.Call, false, Modifier.fillMaxWidth()) { dial(context, number) }
            }
        }
    }
}

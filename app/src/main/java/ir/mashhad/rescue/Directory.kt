package ir.mashhad.rescue

import android.content.Intent
import android.net.Uri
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
        710 to listOf("05137638185"), 720 to listOf("05136634557"), 740 to listOf("05138652067"))
    fun radioType(id: Int) = when (id) {
        701, 702, 711, 721, 731, 741, 751 -> "سیار"
        703, 704 -> "عملیاتی"
        else -> null
    }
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
            Text(name, style = MaterialTheme.typography.titleMedium)
        }
        extra()
    }
@Composable private fun Phones(id: Int) {
    val context = LocalContext.current
    Directory.phones[id].orEmpty().forEach { number ->
        Choice(fa(number), Icons.Filled.Call, false, Modifier.fillMaxWidth()) {
            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
        }
    }
}

@Composable fun ContactsScreen() = Listing(listOf("تلفن", "بی‌سیم")) { tab, q ->
    items(Directory.ids.filter { (id, name) -> (tab == 1 || id in Directory.phones) && Directory.matches(q, id, name) }) { (id, name) ->
        Entry(id, name) { if (tab == 0) Phones(id) else Directory.radioType(id)?.let { Text(it) } }
    }
}

@Composable fun BasesScreen() = Listing(listOf("پایگاه‌ها", "شناسه‌ها")) { tab, q ->
    val found = Directory.ids.filter { (id, name) -> Directory.matches(q, id, name) }
    if (tab == 1) items(found) { (id, name) -> Entry(id, name) {} }
    else items(bases.filter { b -> found.any { it.first == b.id } }) { b ->
        Entry(b.id, found.first { it.first == b.id }.second) {
            Tag(if (b.fixed) "ثابت" else "موقت", if (b.fixed) Red else Color(0xFF087A3E))
            Text(fa(b.address))
            Text(fa(b.units.joinToString("، ")))
            if (b.id in Directory.phones) Phones(b.id) else Text("بدون تلفن")
        }
    }
}

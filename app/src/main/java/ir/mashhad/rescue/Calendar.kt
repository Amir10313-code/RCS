package ir.mashhad.rescue

import androidx.compose.foundation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

val duties = listOf("مشخص نشده", "وظیفه", "داوطلب")
fun longDate(y: Int, m: Int, d: Int) = "${fa(d)} ${Jalali.months[m - 1]} ${fa(y)} - ${Jalali.weekday(y, m, d)}"

/** ماه به صورت سال*۱۰۰+ماه. ستون اول (راست) شنبه است. */
@Composable fun CalendarGrid(month: Int, marked: Set<Int>, change: (Int) -> Unit, pick: (Int) -> Unit) {
    val y = month / 100
    val m = month % 100
    fun move(step: Int) {
        val i = y * 12 + m - 1 + step
        if (i / 12 in Jalali.years) change(i / 12 * 100 + i % 12 + 1)
    }
    var choosing by remember { mutableIntStateOf(0) }
    var today by remember { mutableStateOf(Jalali.today()) }
    LaunchedEffect(Unit) { while (true) { today = Jalali.today(); delay(15_000) } }
    if (choosing != 0) {
        val values = if (choosing == 1) (1..12).toList() else Jalali.years.toList()
        AlertDialog(onDismissRequest = { choosing = 0 }, title = { Text(if (choosing == 1) "انتخاب ماه" else "انتخاب سال") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp),
                    rememberLazyListState(values.indexOf(if (choosing == 1) m else y))) {
                    items(values, key = { it }) { v ->
                        TextButton({ change(if (choosing == 1) y * 100 + v else v * 100 + m); choosing = 0 }, Modifier.fillMaxWidth()) {
                            Text(if (choosing == 1) Jalali.months[v - 1] else fa(v))
                        }
                    }
                }
            },
            confirmButton = { TextButton({ choosing = 0 }) { Text("بستن") } })
    }
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ move(-1) }) { Icon(Icons.Filled.ChevronRight, "ماه قبل") }
            Row(Modifier.weight(1f), Arrangement.Center) {
                TextButton({ choosing = 1 }) { Text(Jalali.months[m - 1], style = MaterialTheme.typography.titleLarge) }
                TextButton({ choosing = 2 }) { Text(fa(y), style = MaterialTheme.typography.titleLarge) }
            }
            IconButton({ move(1) }) { Icon(Icons.Filled.ChevronLeft, "ماه بعد") }
        }
        Row {
            Jalali.weekNames.forEach {
                Text(it.replace("شنبه", "\nشنبه").trim(), Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        val offset = Jalali.dayIndex(y, m, 1)
        val length = Jalali.length(y, m)
        for (week in 0 until (offset + length + 6) / 7) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (col in 0..6) {
                    val d = week * 7 + col - offset + 1
                    if (d !in 1..length) Spacer(Modifier.weight(1f)) else {
                        val has = d in marked
                        val friday = col == 6
                        val isToday = today == Triple(y, m, d)
                        val gold = Color(0xFFFFC53D)
                        Box(Modifier.weight(1f).height(MinTouch).clickable { pick(d) }.padding(vertical = 5.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (has) Color(0xFF0B7A34) else MaterialTheme.colorScheme.onSurface.copy(0.08f))
                            .border(if (isToday) 2.dp else 0.dp, if (isToday) gold else Color.Transparent, RoundedCornerShape(10.dp))
                            , Alignment.Center) {
                            if (isToday) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                                .size(5.dp).clip(RoundedCornerShape(3.dp)).background(gold))
                            // دایره سفید تا عدد قرمز جمعه روی سبز خوانا بماند
                            Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (has && friday) Color.White else Color.Transparent), Alignment.Center) {
                                Text(fa(d), color = when {
                                    friday && (has || MaterialTheme.colorScheme.background.red > 0.5f) -> Color(0xFFC40016)
                                    friday -> Color(0xFFFF5A66)
                                    has -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun ShiftCalendar(vm: AppViewModel, month: Int, change: (Int) -> Unit, edit: (Shift) -> Unit) {
    val shifts by vm.shifts.collectAsState()
    var day by remember { mutableStateOf<Int?>(null) }
    val y = month / 100
    val m = month % 100
    val inMonth = shifts.filter { it.year == y && it.month == m }
    CalendarGrid(month, inMonth.map { it.day }.toSet(), change) { day = it }
    day?.let { d -> DayDialog(y, m, d, inMonth.filter { it.day == d }, { day = null }, edit) }
}

@Composable fun DayDialog(y: Int, m: Int, d: Int, list: List<Shift>, close: () -> Unit,
    edit: (Shift) -> Unit, delete: ((Shift) -> Unit)? = null) {
    val start = { s: Shift -> close(); edit(s) }
    Dialog(close) {
        Compact { Box(Modifier.background(MaterialTheme.colorScheme.background.copy(0.92f), RoundedCornerShape(20.dp))) {
        Glass(Modifier.fillMaxWidth().heightIn(max = 600.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                if (list.isEmpty()) {
                    Text(longDate(y, m, d), Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                    Icon(Icons.Filled.EditCalendar, null, Modifier.size(64.dp).align(Alignment.CenterHorizontally))
                    Text("چیزی برای این روز ثبت نشده است", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                } else list.forEachIndexed { i, s ->
                    ShiftCard(s) {
                        if (i > 0) TextButton({ start(s) }) { Text("ویرایش این شیفت") }
                        if (delete != null) TextButton({ close(); delete(s) }) { Text("حذف شیفت") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("ویرایش", Icons.Filled.Edit, false, Modifier.weight(1f)) {
                    start(list.firstOrNull() ?: Shift(year = y, month = m, day = d, hours = 0))
                }
                Choice("بستن", Icons.Filled.Close, true, Modifier.weight(1f), close)
            }
        }
        } }
    }
}

@Composable fun ShiftCard(s: Shift, actions: @Composable () -> Unit = {}) =
    Glass(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Tag(duties[s.duty])
            Tag("${fa(s.hours)} ساعته")
        }
        Text(longDate(s.year, s.month, s.day), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium)
        Group(Icons.Filled.Person, "تحویل‌دهنده", names(s.g1, s.g2, s.gc))
        Group(Icons.Filled.HowToReg, "تحویل‌گیرنده", names(s.r1, s.r2, s.rc))
        Group(Icons.Filled.School, "کارآموز", s.t1)
        Group(Icons.Filled.Description, "گزارش روزانه", s.report)
        Group(Icons.Filled.Repeat, "تغییر و تحولات", s.changes)
        actions()
    }

private fun names(a: String, b: String, count: Int) =
    if (count == 1) a else "نفر اول: ${a.ifBlank { "—" }}\nنفر دوم: ${b.ifBlank { "—" }}"

@Composable private fun Group(icon: ImageVector, title: String, text: String) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.onSurface.copy(0.07f)).padding(10.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(icon, null)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text.ifBlank { "—" }, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

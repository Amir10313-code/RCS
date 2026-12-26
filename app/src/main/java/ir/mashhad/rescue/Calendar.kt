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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

val duties = listOf("مشخص نشده", "وظیفه", "داوطلب")
fun longDate(y: Int, m: Int, d: Int) = "${fa(d)} ${Jalali.months[m - 1]} ${fa(y)} - ${Jalali.weekday(y, m, d)}"

/** ماه به صورت سال*۱۰۰+ماه. ستون اول (راست) شنبه است. */
@Composable fun CalendarGrid(month: Int, marked: Set<Int>, change: (Int) -> Unit, selected: Int = 0,
    cell: Dp = 46.dp, pick: (Int) -> Unit) {
    val y = month / 100
    val m = month % 100
    fun move(step: Int) {
        val i = y * 12 + m - 1 + step
        if (i / 12 in Jalali.years) change(i / 12 * 100 + i % 12 + 1)
    }
    val titleColor = if (isDark()) Color(0xFFFFD98A) else MaterialTheme.colorScheme.onSurface
    var choosing by remember { mutableIntStateOf(0) }
    var today by remember { mutableStateOf(Jalali.today()) }
    LaunchedEffect(Unit) { while (true) { today = Jalali.today(); delay(15_000) } }
    if (choosing != 0) {
        val values = if (choosing == 1) (1..12).toList() else Jalali.years.toList()
        GlassDialog(onDismissRequest = { choosing = 0 }, title = { Text(if (choosing == 1) "انتخاب ماه" else "انتخاب سال") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp), rememberLazyListState(values.indexOf(if (choosing == 1) m else y))) {
                    items(values, key = { it }) { v ->
                        TextButton({ change(if (choosing == 1) y * 100 + v else v * 100 + m); choosing = 0 }, Modifier.fillMaxWidth()) {
                            Text(if (choosing == 1) Jalali.months[v - 1] else fa(v))
                        }
                    }
                }
            },
            confirmButton = { TextButton({ choosing = 0 }) { Text("بستن") } })
    }
    Column(Modifier.fillMaxWidth().glass().padding(horizontal = 6.dp, vertical = 4.dp), Arrangement.spacedBy(2.dp)) {
        Row(Modifier.height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Arrow(Icons.Filled.ChevronRight, "ماه قبل") { move(-1) }
            Row(Modifier.weight(1f).fillMaxHeight(), Arrangement.Center, Alignment.CenterVertically) {
                Text(Jalali.months[m - 1], Modifier.clickable { choosing = 1 }.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = titleColor, style = MaterialTheme.typography.titleLarge)
                Text(fa(y), Modifier.clickable { choosing = 2 }.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = titleColor, style = MaterialTheme.typography.titleLarge)
            }
            Arrow(Icons.Filled.ChevronLeft, "ماه بعد") { move(1) }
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
            Row {
                for (col in 0..6) {
                    val d = week * 7 + col - offset + 1
                    if (d !in 1..length) Spacer(Modifier.weight(1f)) else Day(d, col == 6, d in marked,
                        today == Triple(y, m, d), d == selected, Modifier.weight(1f).height(cell)) { pick(d) }
                }
            }
        }
    }
}

@Composable private fun Arrow(icon: ImageVector, label: String, onClick: () -> Unit) =
    Box(Modifier.size(MinTouch, 40.dp).clip(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, label)
    }

@Composable private fun Day(d: Int, friday: Boolean, has: Boolean, today: Boolean, selected: Boolean,
    modifier: Modifier, onClick: () -> Unit) {
    val gold = Color(0xFFFFC53D)
    val dark = isDark()
    Box(modifier.clickable(onClick = onClick), Alignment.Center) {
        Box(Modifier.padding(1.5.dp).aspectRatio(1f, matchHeightConstraintsFirst = true).clip(CircleShape)
            .background(if (has) Color(0xE60E9A45) else Color.White.copy(if (dark) 0.08f else 0.55f))
            .background(Brush.verticalGradient(0f to Color.White.copy(if (dark) 0.14f else 0.30f), 0.5f to Color.Transparent))
            .border(if (selected || today) 2.5.dp else 1.dp,
                if (selected) Color.White else if (today) gold else Color.White.copy(if (dark) 0.22f else 0.55f), CircleShape),
            Alignment.Center) {
            if (has && friday) Box(Modifier.fillMaxSize(0.68f).clip(CircleShape).background(Color(0xF2FFFFFF)))
            Text(fa(d), color = when {
                friday && (has || !dark) -> Color(0xFFC40016)
                friday -> Color(0xFFFF5C68)
                has -> Color.White
                else -> MaterialTheme.colorScheme.onSurface
            }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold,
                shadow = if (has && friday) null else MaterialTheme.typography.titleLarge.shadow))
            if (today) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(4.dp).clip(CircleShape).background(gold))
        }
    }
}

@Composable fun ShiftCalendar(vm: AppViewModel, month: Int, change: (Int) -> Unit, edit: (Shift) -> Unit, cell: Dp = 46.dp) {
    val shifts by vm.shifts.collectAsState()
    var day by remember { mutableStateOf<Int?>(null) }
    val y = month / 100
    val m = month % 100
    val inMonth = shifts.filter { it.year == y && it.month == m }
    CalendarGrid(month, inMonth.map { it.day }.toSet(), change, day ?: 0, cell) { day = it }
    day?.let { d -> DayDialog(y, m, d, inMonth.filter { it.day == d }, { day = null }, edit) }
}

@Composable fun DayDialog(y: Int, m: Int, d: Int, list: List<Shift>, close: () -> Unit,
    edit: (Shift) -> Unit, delete: ((Shift) -> Unit)? = null) {
    val start = { s: Shift -> close(); edit(s) }
    Dialog(close) {
        BlurBehind()
        Compact {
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
        }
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
        Group(Icons.Filled.LocationOn, "محل شیفت", placeLabel(s.place))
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

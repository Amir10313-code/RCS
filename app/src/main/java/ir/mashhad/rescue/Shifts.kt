package ir.mashhad.rescue

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val duties = listOf("مشخص نشده", "وظیفه", "داوطلب")
private fun date(y: Int, m: Int, d: Int) = fa("$y/$m/$d")

@Composable fun ShiftsScreen(vm: AppViewModel) {
    val folders by vm.folders.collectAsState(emptyList())
    val shifts by vm.shifts.collectAsState(emptyList())
    var open by remember { mutableStateOf<Folder?>(null) }
    var editing by remember { mutableStateOf<Shift?>(null) }
    var removeShift by remember { mutableStateOf<Shift?>(null) }
    var removeFolder by remember { mutableStateOf<Folder?>(null) }
    var adding by remember { mutableStateOf(false) }
    BackHandler(open != null || editing != null) { if (editing != null) editing = null else open = null }

    editing?.let { s ->
        Editor(s, vm.profile.gender, { editing = null }) { vm.save(it); open = folder(it.year, it.month); editing = null }
        return
    }
    val f = open
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (f == null) {
            item { Choice("افزودن", Icons.Filled.Add, true, Modifier.fillMaxWidth()) { adding = true } }
            items(folders) { x ->
                Glass(Modifier.fillMaxWidth()) {
                    Choice("شیفت‌های ${Jalali.months[x.month - 1]} ${fa(x.year)}", Icons.Filled.Folder, false, Modifier.fillMaxWidth()) { open = x }
                    TextButton({ removeFolder = x }) { Text("حذف پوشه") }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ editing = Shift(year = f.year, month = f.month, day = 1, hours = 0) }) { Text("افزودن") }
                    OutlinedButton({ open = null }) { Text("بازگشت") }
                }
            }
            items(shifts.filter { it.year == f.year && it.month == f.month }, key = { it.id }) { s ->
                Glass(Modifier.fillMaxWidth().animateContentSize()) {
                    Text("${Jalali.weekday(s.year, s.month, s.day)} ${date(s.year, s.month, s.day)}", style = MaterialTheme.typography.titleMedium)
                    Tag("${fa(s.hours)} ساعته")
                    Text("نوع وظیفه: ${duties[s.duty]}")
                    listOf("تحویل‌دهنده" to listOf(s.g1, s.g2).take(s.gc), "تحویل‌گیرنده" to listOf(s.r1, s.r2).take(s.rc),
                        "کارآموز" to listOf(s.t1, s.t2).take(s.tc), "گزارش" to listOf(s.report), "تغییر و تحولات" to listOf(s.changes))
                        .forEach { (label, values) ->
                            val text = values.filter { it.isNotBlank() }.joinToString("، ")
                            if (text.isNotEmpty()) Text("$label: $text")
                        }
                    Row {
                        TextButton({ editing = s }) { Text("ویرایش") }
                        TextButton({ removeShift = s }) { Text("حذف") }
                    }
                }
            }
        }
    }
    removeShift?.let { s -> Confirm("این شیفت حذف شود؟", { removeShift = null }) { vm.delete(s) } }
    removeFolder?.let { x -> Confirm("پوشه و همه شیفت‌های آن حذف شود؟", { removeFolder = null }) { vm.delete(x) } }
    if (adding) {
        var year by remember { mutableStateOf("۱۴۰۵") }
        var month by remember { mutableIntStateOf(1) }
        var menu by remember { mutableStateOf(false) }
        val y = latin(year).toIntOrNull()
        AlertDialog(onDismissRequest = { adding = false },
            title = { Text("پوشه جدید") },
            text = {
                Column {
                    Field("سال", year, true) { year = it }
                    TextButton({ menu = true }) { Text("ماه: ${Jalali.months[month - 1]}") }
                    DropdownMenu(menu, { menu = false }) {
                        Jalali.months.forEachIndexed { i, n -> DropdownMenuItem({ Text(n) }, { month = i + 1; menu = false }) }
                    }
                }
            },
            confirmButton = { TextButton({ vm.addFolder(y!!, month); adding = false }, enabled = y != null && y in Jalali.years) { Text("ساخت") } },
            dismissButton = { TextButton({ adding = false }) { Text("انصراف") } })
    }
}

@Composable private fun Editor(s: Shift, gender: String, cancel: () -> Unit, save: (Shift) -> Unit) {
    val allowed = if (gender == "خانم") listOf(8) else listOf(16, 24)
    var day by remember { mutableStateOf(if (s.id == 0L) "" else fa(s.day)) }
    var month by remember { mutableStateOf(fa(s.month)) }
    var year by remember { mutableStateOf(fa(s.year)) }
    var x by remember { mutableStateOf(s.copy(hours = if (s.hours in allowed) s.hours else allowed.first())) }
    val date = Jalali.parse("$year/$month/$day")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Text(date?.let { "${Jalali.weekday(it.first, it.second, it.third)}، ${fa(it.third)} ${Jalali.months[it.second - 1]} ${fa(it.first)}" }
                ?: "تاریخ معتبر وارد کنید", style = MaterialTheme.typography.titleMedium)
            Field("روز", day, true) { day = it }
            Field("ماه (عدد)", month, true) { month = it }
            Field("سال", year, true) { year = it }
            Choices(allowed, x.hours, { "${fa(it)} ساعته" }) { x = x.copy(hours = it) }
        }
        Choices(listOf(1, 2), x.duty, { duties[it] }, { if (it == 1) Icons.Filled.Work else Icons.Filled.Handshake }) { x = x.copy(duty = it) }
        People("فرد تحویل‌دهنده", "نفر", x.gc, x.g1, x.g2, { x = x.copy(gc = it) }, { x = x.copy(g1 = it) }) { x = x.copy(g2 = it) }
        People("فرد تحویل‌گیرنده", "نفر", x.rc, x.r1, x.r2, { x = x.copy(rc = it) }, { x = x.copy(r1 = it) }) { x = x.copy(r2 = it) }
        People("کارآموز", "کارآموز", x.tc, x.t1, x.t2, { x = x.copy(tc = it) }, { x = x.copy(t1 = it) }) { x = x.copy(t2 = it) }
        Glass(Modifier.fillMaxWidth()) { Field("گزارش روزانه", x.report, lines = 3, icon = Icons.Filled.Description) { x = x.copy(report = it) } }
        Glass(Modifier.fillMaxWidth()) { Field("تغییر و تحولات", x.changes, lines = 3, icon = Icons.Filled.Repeat) { x = x.copy(changes = it) } }
        Choice("ذخیره", Icons.Filled.Save, true, Modifier.fillMaxWidth()) {
            date?.let { save(x.copy(year = it.first, month = it.second, day = it.third)) }
        }
        Choice("انصراف", null, false, Modifier.fillMaxWidth(), cancel)
    }
}

@Composable private fun People(title: String, word: String, count: Int, first: String, second: String,
    setCount: (Int) -> Unit, setFirst: (String) -> Unit, setSecond: (String) -> Unit) =
    Glass(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Choices(listOf(1, 2), count, { "${fa(it)} نفر" }, pick = setCount)
        Field("$word اول", first, icon = Icons.Filled.Person, change = setFirst)
        if (count == 2) Field("$word دوم", second, icon = Icons.Filled.Person, change = setSecond)
    }

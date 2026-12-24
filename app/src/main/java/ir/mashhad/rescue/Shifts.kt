package ir.mashhad.rescue

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val options = listOf("اصلی", "انتقال", "تعویض")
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
            item { Button({ adding = true }) { Text("افزودن") } }
            items(folders) { x ->
                Glass(Modifier.fillMaxWidth()) {
                    TextButton({ open = x }) { Text("شیفت‌های ${Jalali.months[x.month - 1]} ${fa(x.year)}") }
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
                    Text("${Jalali.weekday(s.year, s.month, s.day)} ${date(s.year, s.month, s.day)}، ${fa(s.hours)} ساعته")
                    Text(options[s.option] + if (s.otherDate.isEmpty()) "" else "، تاریخ دیگر: ${fa(s.otherDate)}")
                    if (s.person.isNotEmpty()) Text("تحویل‌دهنده یا جایگزین: ${s.person}")
                    if (s.report.isNotEmpty()) Text("گزارش: ${s.report}")
                    if (s.changes.isNotEmpty()) Text("تغییر و تحولات: ${s.changes}")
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
    val other = Jalali.parse(x.otherDate)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Glass(Modifier.fillMaxWidth()) {
            Field("روز", day, true) { day = it }
            Field("ماه (عدد)", month, true) { month = it }
            Field("سال", year, true) { year = it }
            Text(date?.let { Jalali.weekday(it.first, it.second, it.third) } ?: "تاریخ معتبر وارد کنید")
            Choices(allowed, x.hours, { "${fa(it)} ساعته" }) { x = x.copy(hours = it) }
            Choices(listOf(0, 1, 2), x.option, { options[it] }) { x = x.copy(option = it) }
            if (x.option != 0) Field("تاریخ دیگر (مثال ۱۴۰۵/۹/۱۲)", x.otherDate) { x = x.copy(otherDate = it) }
            Field("تحویل‌دهنده یا جایگزین", x.person) { x = x.copy(person = it) }
            Field("گزارش روزانه", x.report, lines = 3) { x = x.copy(report = it) }
            Field("تغییر و تحولات", x.changes, lines = 3) { x = x.copy(changes = it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({
                    val d = date!!
                    save(x.copy(year = d.first, month = d.second, day = d.third,
                        otherDate = if (x.option == 0) "" else latin(x.otherDate).trim()))
                }, enabled = date != null && (x.option == 0 || other != null)) { Text("ذخیره") }
                OutlinedButton(cancel) { Text("انصراف") }
            }
        }
    }
}

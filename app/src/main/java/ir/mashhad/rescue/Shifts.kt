package ir.mashhad.rescue

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp


@Composable fun ShiftsScreen(vm: AppViewModel, openKey: Int, setOpen: (Int) -> Unit,
    edit: (Shift) -> Unit) {
    var preview by remember { mutableStateOf<Long?>(null) }
    val folders by vm.folders.collectAsState()
    val shifts by vm.shifts.collectAsState()
    var removeShift by remember { mutableStateOf<Shift?>(null) }
    var removeFolder by remember { mutableStateOf<Folder?>(null) }
    var adding by remember { mutableStateOf(false) }
    val f = folders.firstOrNull { it.key == openKey }
    BackHandler(f != null) { setOpen(0) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (f == null) {
            item { Choice("افزودن", Icons.Filled.Add, true, Modifier.fillMaxWidth()) { adding = true } }
            items(folders, key = { it.key }) { x ->
                Glass(Modifier.fillMaxWidth()) {
                    Choice("شیفت‌های ${Jalali.months[x.month - 1]} ${fa(x.year)}", Icons.Filled.Folder, false, Modifier.fillMaxWidth()) { setOpen(x.key) }
                    TextButton({ removeFolder = x }) { Text("حذف پوشه") }
                }
            }
        } else {
            item {
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Choice("افزودن", Icons.Filled.Add, true, Modifier.widthIn(min = 160.dp)) {
                        edit(Shift(year = f.year, month = f.month, day = 1, hours = 0))
                    }
                }
            }
            items(shifts.filter { it.year == f.year && it.month == f.month }, key = { it.id }) { s ->
                Glass(Modifier.fillMaxWidth(), onClick = { preview = s.id }) {
                    Text(longDate(s.year, s.month, s.day), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tag(duties[s.duty])
                        Tag("${fa(s.hours)} ساعته")
                    }
                }
            }
        }
    }
    shifts.firstOrNull { it.id == preview }?.let { s ->
        DayDialog(s.year, s.month, s.day, listOf(s), { preview = null }, edit) { removeShift = it }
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

@Composable fun Editor(s: Shift, gender: String, cancel: () -> Unit, save: (Shift) -> Unit) {
    val allowed = if (gender == "خانم") listOf(8) else listOf(16, 24)
    var x by remember(s) { mutableStateOf(s.copy(hours = if (s.hours in allowed) s.hours else allowed.first())) }
    var picking by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(s.year * 100 + s.month) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
        Choice(longDate(x.year, x.month, x.day), Icons.Filled.EditCalendar, false, Modifier.fillMaxWidth()) { picking = true }
        Choices(allowed, x.hours, { "${fa(it)} ساعته" }) { x = x.copy(hours = it) }
        if (picking) Dialog({ picking = false }) {
            val solid = MaterialTheme.colorScheme.background.copy(0.92f)
            Compact { Box(Modifier.background(solid, RoundedCornerShape(20.dp))) {
                CalendarGrid(shown, emptySet(), { shown = it }) {
                    x = x.copy(year = shown / 100, month = shown % 100, day = it); picking = false
                }
            } }
        }
        Choices(listOf(1, 2), x.duty, { duties[it] }, { if (it == 1) Icons.Filled.Work else Icons.Filled.Handshake }) { x = x.copy(duty = it) }
        People("فرد تحویل‌دهنده", "نفر", x.gc, x.g1, x.g2, { x = x.copy(gc = it) }, { x = x.copy(g1 = it) }) { x = x.copy(g2 = it) }
        People("فرد تحویل‌گیرنده", "نفر", x.rc, x.r1, x.r2, { x = x.copy(rc = it) }, { x = x.copy(r1 = it) }) { x = x.copy(r2 = it) }
        Glass(Modifier.fillMaxWidth()) { Field("کارآموز", x.t1, icon = Icons.Filled.School) { x = x.copy(t1 = it) } }
        Glass(Modifier.fillMaxWidth()) { Field("گزارش روزانه", x.report, lines = 3, icon = Icons.Filled.Description) { x = x.copy(report = it) } }
        Glass(Modifier.fillMaxWidth()) { Field("تغییر و تحولات", x.changes, lines = 3, icon = Icons.Filled.Repeat) { x = x.copy(changes = it) } }
        Choice("ذخیره", Icons.Filled.Save, true, Modifier.fillMaxWidth()) {
            save(x)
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

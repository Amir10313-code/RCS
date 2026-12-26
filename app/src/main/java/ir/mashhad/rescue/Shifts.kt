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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp


/** openKey: صفر = سال‌ها، سال = ماه‌های آن، سال*۱۰۰+ماه = شیفت‌ها */
@Composable fun ShiftsScreen(vm: AppViewModel, openKey: Int, setOpen: (Int) -> Unit, edit: (Shift) -> Unit) {
    var preview by remember { mutableStateOf<Long?>(null) }
    val years by vm.years.collectAsState()
    val folders by vm.folders.collectAsState()
    val shifts by vm.shifts.collectAsState()
    var removeShift by remember { mutableStateOf<Shift?>(null) }
    var removeFolder by remember { mutableStateOf<Folder?>(null) }
    var removeYear by remember { mutableStateOf<Year?>(null) }
    var adding by remember { mutableStateOf(false) }
    val month = folders.firstOrNull { it.key == openKey }
    val year = if (openKey in Jalali.years) openKey else 0
    BackHandler(openKey != 0) { setOpen(if (openKey >= 10000) openKey / 100 else 0) }
    val list = remember(openKey) { LazyListState() }
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            month != null -> {
                item { AddButton("افزودن") { edit(Shift(year = month.year, month = month.month, day = 1, hours = 0)) } }
                items(shifts.filter { it.year == month.year && it.month == month.month }, key = { it.id }) { s ->
                    Glass(Modifier.fillMaxWidth(), onClick = { preview = s.id }) {
                        Text(longDate(s.year, s.month, s.day), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Tag(duties[s.duty])
                            Tag("${fa(s.hours)} ساعته")
                        }
                        Text("محل شیفت: ${placeLabel(s.place)}", textAlign = TextAlign.Center)
                    }
                }
            }
            year != 0 -> {
                item { AddButton("افزودن ماه") { adding = true } }
                items(folders.filter { it.year == year }, key = { it.key }) { x ->
                    val own = shifts.filter { it.year == x.year && it.month == x.month }
                    Glass(Modifier.fillMaxWidth(), onClick = { setOpen(x.key) }) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Icon(Icons.Filled.Folder, null)
                            Text("شیفت‌های ${Jalali.months[x.month - 1]} ${fa(x.year)}", Modifier.weight(1f),
                                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Tag("وظیفه: ${fa(own.filter { it.duty == 1 }.sumOf { it.hours })} ساعت", Color(0xFF2F55C8))
                                if (own.any { it.duty == 2 })
                                    Tag("داوطلب: ${fa(own.filter { it.duty == 2 }.sumOf { it.hours })} ساعت", Green)
                            }
                        }
                        DangerButton("حذف ماه") { removeFolder = x }
                    }
                }
            }
            else -> {
                item { AddButton("افزودن سال") { adding = true } }
                items(years, key = { it.year }) { y ->
                    Glass(Modifier.fillMaxWidth()) {
                        Choice("سال ${fa(y.year)}", Icons.Filled.Folder, false, Modifier.fillMaxWidth()) { setOpen(y.year) }
                        DangerButton("حذف سال") { removeYear = y }
                    }
                }
            }
        }
    }
    shifts.firstOrNull { it.id == preview }?.let { s ->
        DayDialog(s.year, s.month, s.day, listOf(s), { preview = null }, edit) { removeShift = it }
    }
    removeShift?.let { s ->
        Confirm("شیفت ${longDate(s.year, s.month, s.day)} همراه نام‌ها، گزارش و تغییر و تحولات آن پاک می‌شود.",
            { removeShift = null }) { vm.delete(s) }
    }
    removeFolder?.let { x ->
        val count = shifts.count { it.year == x.year && it.month == x.month }
        Confirm("ماه ${Jalali.months[x.month - 1]} ${fa(x.year)} و ${fa(count)} شیفت آن پاک می‌شود.",
            { removeFolder = null }) { vm.delete(x) }
    }
    removeYear?.let { y ->
        Confirm("سال ${fa(y.year)} با ${fa(folders.count { it.year == y.year })} ماه و ${fa(shifts.count { it.year == y.year })} شیفت آن پاک می‌شود.",
            { removeYear = null }) { vm.delete(y) }
    }
    if (adding && year == 0) {
        var text by remember { mutableStateOf(fa(Jalali.today().first)) }
        val y = latin(text).toIntOrNull()
        val exists = years.any { it.year == y }
        GlassDialog(onDismissRequest = { adding = false }, title = { Text("سال جدید") },
            text = {
                Column {
                    Field("سال", text, true) { text = it }
                    if (exists) Text("این سال قبلاً ساخته شده است")
                }
            },
            confirmButton = { TextButton({ vm.addYear(y!!); adding = false }, enabled = y != null && y in Jalali.years && !exists) { Text("ساخت") } },
            dismissButton = { TextButton({ adding = false }) { Text("انصراف") } })
    }
    if (adding && year != 0) {
        val free = (1..12).filter { m -> folders.none { it.year == year && it.month == m } }
        GlassDialog(onDismissRequest = { adding = false }, title = { Text("افزودن ماه") },
            text = {
                if (free.isEmpty()) Text("همه ماه‌ها ساخته شده‌اند")
                else LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(free, key = { it }) { m ->
                        TextButton({ vm.addFolder(year, m); adding = false }, Modifier.fillMaxWidth()) { Text(Jalali.months[m - 1]) }
                    }
                }
            },
            confirmButton = { TextButton({ adding = false }) { Text("انصراف") } })
    }
}

@Composable private fun AddButton(text: String, onClick: () -> Unit) =
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Choice(text, Icons.Filled.Add, true, Modifier.widthIn(min = 160.dp), onClick)
    }

@Composable fun Editor(s: Shift, profile: Profile, cancel: () -> Unit, save: (Shift) -> Unit) {
    val gender = profile.gender
    val allowed = if (gender == "خانم") listOf(8) else listOf(16, 24)
    var x by remember(s) {
        mutableStateOf(s.copy(hours = if (s.hours in allowed) s.hours else allowed.first(), r1 = profile.fullName,
            place = if (s.id == 0L && places.any { it.first.toString() == profile.base }) profile.base else s.place))
    }
    var choosingPlace by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(s.year * 100 + s.month) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
        Choice(longDate(x.year, x.month, x.day), Icons.Filled.EditCalendar, false, Modifier.fillMaxWidth()) { picking = true }
        Choices(allowed, x.hours, { "${fa(it)} ساعته" }) { x = x.copy(hours = it) }
        if (picking) Dialog({ picking = false }) {
            BlurBehind()
            Compact {
                CalendarGrid(shown, emptySet(), { shown = it }, if (shown == x.year * 100 + x.month) x.day else 0) {
                    x = x.copy(year = shown / 100, month = shown % 100, day = it); picking = false
                }
            }
        }
        Choices(listOf(1, 2), x.duty, { duties[it] }, { if (it == 1) Icons.Filled.Work else Icons.Filled.Handshake }) { x = x.copy(duty = it) }
        Glass(Modifier.fillMaxWidth()) {
            Text("محل شیفت", style = MaterialTheme.typography.titleMedium)
            Box {
                Choice(placeLabel(x.place), Icons.Filled.ArrowDropDown, false, Modifier.fillMaxWidth()) { choosingPlace = true }
                DropdownMenu(choosingPlace, { choosingPlace = false }, Modifier.glass()) {
                    places.forEach { (code, _) ->
                        DropdownMenuItem({ Text(placeLabel(code.toString())) }, { x = x.copy(place = code.toString()); choosingPlace = false })
                    }
                }
            }
        }
        People("فرد تحویل‌دهنده", "نفر", x.gc, x.g1, x.g2, { x = x.copy(gc = it) }, { x = x.copy(g1 = it) }) { x = x.copy(g2 = it) }
        People("فرد تحویل‌گیرنده", "نفر", x.rc, x.r1, x.r2, { x = x.copy(rc = it) }, {}, locked = true) { x = x.copy(r2 = it) }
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
    setCount: (Int) -> Unit, setFirst: (String) -> Unit, locked: Boolean = false, setSecond: (String) -> Unit) =
    Glass(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Choices(listOf(1, 2), count, { "${fa(it)} نفر" }, pick = setCount)
        if (!locked) Field("$word اول", first, icon = Icons.Filled.Person, change = setFirst)
        else Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, "غیرقابل ویرایش")
                Text("$word اول: $first", textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            }
        }
        if (count == 2) Field("$word دوم", second, icon = Icons.Filled.Person, change = setSecond)
    }

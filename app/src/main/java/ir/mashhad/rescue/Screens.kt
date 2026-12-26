package ir.mashhad.rescue

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable fun CodesScreen() {
    var q by rememberSaveable { mutableStateOf("") }
    val result = Codes.search(q)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            BasicTextField(TextFieldValue(q, TextRange(q.length)),
                { v -> q = latin(v.text).filter { it in '0'..'9' }.take(2) },
                Modifier.fillMaxWidth().wrapContentWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                decorationBox = { inner ->
                    Box(Modifier.glass().padding(horizontal = 28.dp, vertical = 10.dp), Alignment.Center) {
                        Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold)
                            Row {
                                Text("10 - ", style = style)
                                Text(q.ifEmpty { "_ _" }, Modifier.widthIn(min = 64.dp), style = style)
                            }
                        }
                    }
                })
        }
        if (result.isEmpty()) item { Glass(Modifier.fillMaxWidth()) { Text("این کد ثبت نشده است") } }
        items(result, key = { it.number }) { c -> CodeCard(c) }
    }
}
@Composable private fun CodeCard(c: Code) =
    Row(Modifier.fillMaxWidth().glass().padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Tag("\u200E10-${c.number}", Red, Modifier.width(76.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            c.eoc?.let { Text(it, textAlign = TextAlign.Center) }
            if (c.eoc != null && c.vhf != null) HorizontalDivider()
            c.vhf?.let { Text(it, textAlign = TextAlign.Center) }
        }
        Text("VHF", Modifier.border(1.dp, Red, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelLarge)
    }

@Composable fun ProfileScreen(vm: AppViewModel, done: () -> Unit) {
    var p by remember { mutableStateOf(vm.profile) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Text("ثبت اطلاعات", style = MaterialTheme.typography.titleLarge)
            Field("نام", p.first, icon = Icons.Filled.Person) { p = p.copy(first = it) }
            Field("نام خانوادگی", p.last, icon = Icons.Filled.Person) { p = p.copy(last = it) }
            Field("کد امدادگر (کد ملی)", p.code, true) { p = p.copy(code = it) }
            BasePicker(p.base) { p = p.copy(base = it) }
        }
        Choices(listOf("آقا", "خانم"), p.gender, { it }, { if (it == "آقا") Icons.Filled.Man else Icons.Filled.Woman }) { p = p.copy(gender = it) }
        Choice(if (vm.profile.first.isEmpty()) "ورود" else "ذخیره", Icons.Filled.Save, true, Modifier.fillMaxWidth()) {
            if (p.first.isBlank() || p.last.isBlank() || p.gender.isEmpty()) message = "نام، نام خانوادگی و خانم یا آقا لازم است"
            else if (!validNationalCode(p.code)) message = "کد ملی اشتباه است"
            else { vm.saveProfile(p.copy(first = p.first.trim(), code = latin(p.code).trim())); done() }
        }
        Text(message)
    }
}

private val baseOptions = listOf(700 to "مرکز پاسخگویی اضطراری", 705 to "پایگاه ملک‌آباد (شهید جعفری)",
    706 to "پایگاه امام رضا (ع) آبروان", 707 to "پایگاه شهید رئیسی", 710 to "مرکز پیام منطقه 1",
    720 to "مرکز پیام منطقه 2", 730 to "مرکز پیام منطقه 3", 740 to "مرکز پیام منطقه 4", 750 to "مرکز پیام منطقه ثامن")

@Composable private fun BasePicker(value: String, pick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = baseOptions.firstOrNull { it.first.toString() == value }?.let { "${it.second} - ${it.first}" }
        ?: value.ifBlank { "انتخاب پایگاه" }
    Box {
        Choice(label, Icons.Filled.ArrowDropDown, false, Modifier.fillMaxWidth()) { open = true }
        DropdownMenu(open, { open = false }, Modifier.glass()) {
            baseOptions.forEach { (code, name) ->
                DropdownMenuItem({ Text("$name - $code") }, { pick(code.toString()); open = false })
            }
        }
    }
}

@Composable fun SettingsScreen(vm: AppViewModel, profile: () -> Unit) {
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::read) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Text("تم برنامه", style = MaterialTheme.typography.titleMedium)
            Choices(listOf(0, 1, 2), vm.theme, { listOf("روز", "شب", "سیستم")[it] }) { vm.chooseTheme(it) }
        }
        Choice("پنل کاربری", Icons.Filled.Person, false, Modifier.fillMaxWidth(), profile)
        Glass(Modifier.fillMaxWidth()) {
            Text("فایل پشتیبان رمزگذاری نشده است؛ آن را در جای امن نگه دارید.")
            Choice("تهیه پشتیبان", Icons.Filled.Save, false, Modifier.fillMaxWidth()) {
                val (y, m, d) = Jalali.today()
                create.launch("rescue-backup-$y-$m-$d.json")
            }
            Choice("بازگردانی پشتیبان", Icons.Filled.Repeat, false, Modifier.fillMaxWidth()) { open.launch(arrayOf("*/*")) }
            if (vm.message.isNotEmpty()) Text(vm.message)
        }
    }
    vm.pending?.let { b ->
        GlassDialog(onDismissRequest = { vm.pending = null }, title = { Text("جایگزینی اطلاعات") },
            text = { Text("همه اطلاعات فعلی با این پشتیبان (${fa(b.shifts.size)} شیفت) جایگزین شود؟") },
            confirmButton = { TextButton({ vm.restore(b); vm.pending = null }) { Text("جایگزین شود") } },
            dismissButton = { TextButton({ vm.pending = null }) { Text("انصراف") } })
    }
}

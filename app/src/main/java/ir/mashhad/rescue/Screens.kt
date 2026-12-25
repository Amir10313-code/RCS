package ir.mashhad.rescue

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.*

/** رقم هفت‌قطعه‌ای ساعت دیجیتال. */
@Composable private fun Segment(ch: Char) {
    val color = MaterialTheme.colorScheme.onSurface
    val on = if (ch == '-') "g" else listOf("abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abfgcd")[ch - '0']
    Canvas(Modifier.size(34.dp, 62.dp)) {
        val w = size.width; val h = size.height; val p = 4.dp.toPx()
        val lines = mapOf('a' to (Offset(p, 0f) to Offset(w - p, 0f)), 'b' to (Offset(w, p) to Offset(w, h / 2 - p)),
            'c' to (Offset(w, h / 2 + p) to Offset(w, h - p)), 'd' to (Offset(p, h) to Offset(w - p, h)),
            'e' to (Offset(0f, h / 2 + p) to Offset(0f, h - p)), 'f' to (Offset(0f, p) to Offset(0f, h / 2 - p)),
            'g' to (Offset(p, h / 2) to Offset(w - p, h / 2)))
        on.forEach { val l = lines.getValue(it); drawLine(color, l.first, l.second, 6.dp.toPx(), StrokeCap.Round) }
    }
}

@Composable fun CodesScreen() {
    var q by rememberSaveable { mutableStateOf("") }
    val result = Codes.search(q)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            BasicTextField(TextFieldValue(q, TextRange(q.length)),
                { v -> q = latin(v.text).filter { it in '0'..'9' }.take(2) },
                Modifier.fillMaxWidth().wrapContentWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                decorationBox = { inner ->
                    val blink by rememberInfiniteTransition(label = "blink").animateFloat(1f, 0.15f,
                        infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "alpha")
                    Box(Modifier.size(220.dp).glass(), Alignment.Center) {
                        Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                Text("10 -", style = MaterialTheme.typography.headlineSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                    repeat(2) { i ->
                                        Box(Modifier.size(44.dp, 68.dp), Alignment.BottomCenter) {
                                            if (i < q.length) Segment(q[i])
                                            else Box(Modifier.size(40.dp, 6.dp).alpha(blink).background(MaterialTheme.colorScheme.primary))
                                        }
                                    }
                                }
                            }
                        }
                    }
                })
        }
        if (result.isEmpty()) item { Glass(Modifier.fillMaxWidth()) { Text("این کد ثبت نشده است") } }
        items(result, key = { it.number }) { c ->
            Glass(Modifier.fillMaxWidth()) {
                Text("\u200E10-${c.number}", style = MaterialTheme.typography.titleLarge)
                c.eoc?.let { Meaning(if (c.vhf != null) "EOC" else null, it) }
                if (c.eoc != null && c.vhf != null) HorizontalDivider()
                c.vhf?.let { Meaning("VHF", it) }
            }
        }
    }
}
@Composable private fun Meaning(tag: String?, text: String) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (tag != null) Tag(tag)
        Text(text)
    }

@Composable fun ProfileScreen(vm: AppViewModel, done: () -> Unit) {
    var p by remember { mutableStateOf(vm.profile) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Text("ثبت اطلاعات", style = MaterialTheme.typography.titleLarge)
            Field("نام", p.first, icon = Icons.Filled.Person) { p = p.copy(first = it) }
            Field("نام خانوادگی", p.last, icon = Icons.Filled.Person) { p = p.copy(last = it) }
            Field("کد امدادی (اختیاری)", p.code, icon = Icons.Filled.Badge) { p = p.copy(code = it) }
            Field("پایگاه (اختیاری)", p.base, icon = Icons.Filled.Apartment) { p = p.copy(base = it) }
        }
        Choices(listOf("آقا", "خانم"), p.gender, { it }, { if (it == "آقا") Icons.Filled.Man else Icons.Filled.Woman }) { p = p.copy(gender = it) }
        Choice(if (vm.profile.first.isEmpty()) "ورود" else "ذخیره", Icons.Filled.Save, true, Modifier.fillMaxWidth()) {
            if (p.first.isBlank() || p.last.isBlank() || p.gender.isEmpty()) message = "نام، نام خانوادگی و خانم یا آقا لازم است"
            else { vm.saveProfile(p.copy(first = p.first.trim())); done() }
        }
        Text(message)
    }
}

@Composable fun SettingsScreen(vm: AppViewModel, profile: () -> Unit) {
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::read) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(12.dp)) {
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
        AlertDialog(onDismissRequest = { vm.pending = null }, title = { Text("جایگزینی اطلاعات") },
            text = { Text("همه اطلاعات فعلی با این پشتیبان (${fa(b.shifts.size)} شیفت) جایگزین شود؟") },
            confirmButton = { TextButton({ vm.restore(b); vm.pending = null }) { Text("جایگزین شود") } },
            dismissButton = { TextButton({ vm.pending = null }) { Text("انصراف") } })
    }
}

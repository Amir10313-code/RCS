package ir.mashhad.rescue

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable fun CodesScreen() {
    var q by rememberSaveable { mutableStateOf("") }
    val result = Codes.search(q)
    val color = MaterialTheme.colorScheme.primary
    LazyColumn(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Glass(Modifier.size(220.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterVertically) {
                        val style = TextStyle(color = color, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text("۱۰ - [", style = style)
                        BasicTextField(fa(q), { v -> q = latin(v).filter { it in '0'..'9' }.take(3) },
                            Modifier.width(76.dp), textStyle = style, singleLine = true, cursorBrush = SolidColor(color),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        Text("]", style = style)
                    }
                }
            }
        }
        if (result.isEmpty()) item { Text("این کد ثبت نشده است") }
        items(result, key = { it.number }) { c ->
            Glass(Modifier.fillMaxWidth()) {
                Text(fa("10-${c.number}"), color = color, style = MaterialTheme.typography.titleLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
                c.eoc?.let { Text(if (c.vhf != null) "EOC: $it" else it) }
                c.vhf?.let { Text("VHF: $it") }
            }
        }
    }
}

@Composable fun ProfileScreen(vm: AppViewModel) {
    var p by remember { mutableStateOf(vm.profile) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Glass(Modifier.fillMaxWidth()) {
            Text("پنل کاربری")
            Field("نام", p.first) { p = p.copy(first = it) }
            Field("نام خانوادگی", p.last) { p = p.copy(last = it) }
            Choices(listOf("خانم", "آقا"), p.gender, { it }) { p = p.copy(gender = it) }
            Field("کد امدادی (اختیاری)", p.code) { p = p.copy(code = it) }
            Field("پایگاه (اختیاری)", p.base) { p = p.copy(base = it) }
            Button({
                if (p.first.isBlank() || p.last.isBlank() || p.gender.isEmpty()) message = "نام، نام خانوادگی و خانم یا آقا لازم است"
                else { vm.saveProfile(p.copy(first = p.first.trim())); message = "ذخیره شد" }
            }) { Text("ذخیره") }
            Text(message)
        }
    }
}

@Composable fun SettingsScreen(vm: AppViewModel) = Column(Modifier.fillMaxSize()) {
    Glass(Modifier.fillMaxWidth()) {
        Text("تم برنامه")
        Choices(listOf(0, 1, 2), vm.theme, { listOf("روز", "شب", "پیش‌فرض سیستم")[it] }) { vm.chooseTheme(it) }
    }
}

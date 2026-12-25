package ir.mashhad.rescue

import android.graphics.Color
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            val dark = when (vm.theme) { 0 -> false; 1 -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) {
                val bar = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(bar, bar)
            }
            RescueTheme(dark) { AppBackground { App(vm) } }
        }
    }
}

private val menu = listOf(
    "کدها" to Icons.Filled.CellTower, "مدیریت شیفت‌ها" to Icons.Filled.EditCalendar,
    "دفتر ارتباطات" to Icons.Filled.Call, "پایگاه‌ها و شناسه‌ها" to Icons.Filled.LocationOn,
    "تنظیمات" to Icons.Filled.Settings)

@Composable private fun App(vm: AppViewModel) {
    var splash by rememberSaveable { mutableStateOf(true) }
    var page by rememberSaveable { mutableIntStateOf(-1) }
    var openFolder by rememberSaveable { mutableIntStateOf(0) }
    fun currentMonth() = Jalali.today().let { it.first * 100 + it.second }
    var month by remember { mutableIntStateOf(currentMonth()) }
    var profileFrom by rememberSaveable { mutableIntStateOf(-1) }
    var later by rememberSaveable { mutableStateOf(false) }
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var editing by remember { mutableStateOf<Shift?>(null) }
    val edit: (Shift) -> Unit = { editing = it }
    LaunchedEffect(Unit) { delay(1200); splash = false }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
        if (splash) {
            Spacer(Modifier.weight(1f))
            Logo(180.dp)
            Glass(Modifier.fillMaxWidth()) {
                Text("همراه سازمانی امداد و نجات مشهد", Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.weight(1f))
        } else if (vm.profile.first.isEmpty()) {
            Logo(96.dp)
            ProfileScreen(vm) {}
        } else if (editing != null) {
            BackHandler { editing = null }
            Header("جزئیات شیفت", { back?.onBackPressed() }, {})
            Editor(editing!!, vm.profile.gender, { editing = null }) { vm.save(it); month = it.year * 100 + it.month; editing = null }
        } else {
            BackHandler(page >= 0) { page = if (page == 5) profileFrom else -1 }
            if (!later && page != 5 && !validNationalCode(vm.profile.code)) AlertDialog(
                onDismissRequest = { later = true }, title = { Text("اصلاح کد ملی") },
                text = { Text("کد امدادگر همان کد ملی و الزامی است. اطلاعات شما حفظ شده است؛ لطفاً کد ملی را وارد کنید.") },
                confirmButton = { TextButton({ profileFrom = page; page = 5 }) { Text("اصلاح") } },
                dismissButton = { TextButton({ later = true }) { Text("بعداً") } })
            Header(if (page < 0) null else menu.getOrNull(page)?.first ?: "پنل کاربری", { back?.onBackPressed() }, { profileFrom = page; page = 5 })
            AnimatedContent(page, Modifier.weight(1f).fillMaxWidth(), label = "page") {
                when (it) {
                    0 -> CodesScreen()
                    1 -> ShiftsScreen(vm, openFolder, { f -> openFolder = f }, edit)
                    2 -> ContactsScreen()
                    3 -> BasesScreen()
                    4 -> SettingsScreen(vm) { profileFrom = 4; page = 5 }
                    5 -> ProfileScreen(vm) { page = profileFrom }
                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(14.dp)) {
                        (0..3 step 2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                for (i in row..row + 1) Tile(menu[i], Modifier.weight(1f)) { openFolder = 0; month = currentMonth(); page = i }
                            }
                        }
                        Tile(menu[4], Modifier.fillMaxWidth()) { month = currentMonth(); page = 4 }
                        ShiftCalendar(vm, month, { m -> month = m }, edit)
                    }
                }
            }
        }
    }
}

@Composable private fun Tile(item: Pair<String, ImageVector>, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.height(140.dp).glass(onClick = onClick).padding(10.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(item.second, null, Modifier.size(56.dp))
        HorizontalDivider(Modifier.padding(vertical = 8.dp).width(100.dp), 2.dp, Red)
        Text(item.first, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }

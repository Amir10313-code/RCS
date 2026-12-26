package ir.mashhad.rescue

import android.graphics.Color
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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

@Composable private fun App(vm: AppViewModel) {
    var page by rememberSaveable { mutableIntStateOf(-1) }
    var openFolder by rememberSaveable { mutableIntStateOf(0) }
    fun currentMonth() = Jalali.today().let { it.first * 100 + it.second }
    var month by remember { mutableIntStateOf(currentMonth()) }
    var profileFrom by rememberSaveable { mutableIntStateOf(-1) }
    var later by rememberSaveable { mutableStateOf(false) }
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var editing by remember { mutableStateOf<Shift?>(null) }
    val edit: (Shift) -> Unit = { editing = it }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        if (vm.profile.first.isEmpty()) {
            Logo(96.dp)
            ProfileScreen(vm) {}
        } else if (editing != null) {
            BackHandler { editing = null }
            Header("جزئیات شیفت", { back?.onBackPressed() }, {})
            Editor(editing!!, vm.profile.gender, { editing = null }) { vm.save(it); month = it.year * 100 + it.month; editing = null }
        } else {
            BackHandler(page >= 0) { page = if (page == 5) profileFrom else -1 }
            if (!later && page != 5 && !validNationalCode(vm.profile.code)) GlassDialog(
                onDismissRequest = { later = true }, title = { Text("اصلاح کد ملی") },
                text = { Text("کد امدادگر همان کد ملی و الزامی است. اطلاعات شما حفظ شده است؛ لطفاً کد ملی را وارد کنید.") },
                confirmButton = { TextButton({ profileFrom = page; page = 5 }) { Text("اصلاح") } },
                dismissButton = { TextButton({ later = true }) { Text("بعداً") } })
            Header(if (page < 0) null else menu.getOrNull(page)?.first ?: "پنل کاربری", { back?.onBackPressed() }, { profileFrom = page; page = 5 })
            Crossfade(page, Modifier.weight(1f).fillMaxWidth(), animationSpec = tween(120), label = "page") {
                when (it) {
                    0 -> CodesScreen()
                    1 -> ShiftsScreen(vm, openFolder, { f -> openFolder = f }, edit)
                    2 -> ContactsScreen()
                    3 -> BasesScreen()
                    4 -> SettingsScreen(vm) { profileFrom = 4; page = 5 }
                    5 -> ProfileScreen(vm) { page = profileFrom }
                    else -> Home(vm, month, { m -> month = m }, edit) { i ->
                        if (i != 4) openFolder = 0
                        month = currentMonth(); page = i
                    }
                }
            }
        }
    }
}


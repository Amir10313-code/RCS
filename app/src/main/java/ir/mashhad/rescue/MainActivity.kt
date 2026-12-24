package ir.mashhad.rescue

import android.graphics.Color
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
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
            RescueTheme(dark) { GlassBackground { App(vm) } }
        }
    }
}

@Composable private fun App(vm: AppViewModel) {
    var splash by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { delay(1200); splash = false }
    val title = "همراه سازمانی امداد و نجات مشهد"
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        if (splash) {
            Spacer(Modifier.weight(1f))
            Image(painterResource(R.drawable.ic_launcher), null, Modifier.size(128.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.weight(1f))
            return@Column
        }
        Glass(Modifier.fillMaxWidth()) { Text(title, style = MaterialTheme.typography.titleMedium) }
        if (vm.profile.first.isEmpty()) {
            ProfileScreen(vm)
        } else {
            AnimatedContent(tab, Modifier.weight(1f).fillMaxWidth(), label = "tab") {
                when (it) { 0 -> CodesScreen(); 1 -> ShiftsScreen(vm); 2 -> ProfileScreen(vm); else -> SettingsScreen(vm) }
            }
            Glass(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    listOf("کدها", "شیفت‌ها", "پنل من", "تنظیمات").forEachIndexed { i, name ->
                        FilterChip(tab == i, { tab = i }, { Text(name) }, Modifier.animateContentSize())
                    }
                }
            }
        }
    }
}

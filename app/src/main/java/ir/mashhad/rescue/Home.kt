package ir.mashhad.rescue

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val menu = listOf(
    "کدها" to Icons.Filled.CellTower, "مدیریت شیفت‌ها" to Icons.Filled.EditCalendar,
    "دفتر ارتباطات" to Icons.Filled.Call, "پایگاه‌ها و شناسه‌ها" to Icons.Filled.LocationOn,
    "تنظیمات" to Icons.Filled.Settings)

private val nightIcons = listOf(R.drawable.ic_menu_codes, R.drawable.ic_menu_shifts,
    R.drawable.ic_menu_contacts, R.drawable.ic_menu_bases)
private val dayIcons = listOf(R.drawable.ic_menu_codes_day, R.drawable.ic_menu_shifts_day,
    R.drawable.ic_menu_contacts_day, R.drawable.ic_menu_bases_day)

/** اندازه‌ها از ارتفاع موجود حساب می‌شوند؛ فقط اگر جا نشود اسکرول می‌خورد. */
@Composable fun Home(vm: AppViewModel, month: Int, setMonth: (Int) -> Unit, edit: (Shift) -> Unit, open: (Int) -> Unit) {
    val largeFont = LocalConfiguration.current.fontScale > 1.15f
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gap = 6.dp
        val rest = maxHeight - gap * 4
        val tile = rest * 0.17f
        val settings = (rest * 0.10f).coerceAtLeast(MinTouch)
        val cell = (rest - tile * 2 - settings - 108.dp) / 6
        val fits = !largeFont && cell >= 27.dp && tile >= 66.dp
        val base = Modifier.fillMaxSize()
        Column(if (fits) base else base.verticalScroll(rememberScrollState()), Arrangement.spacedBy(gap)) {
            val height = if (fits) tile else 120.dp
            listOf(0, 2).forEach { first ->
                Row(Modifier.height(height), Arrangement.spacedBy(gap)) {
                    for (i in first..first + 1) Tile(menu[i].first, i, height, Modifier.weight(1f).fillMaxHeight()) { open(i) }
                }
            }
            Choice(menu[4].first, menu[4].second, false,
                Modifier.fillMaxWidth().height(if (fits) settings else MinTouch)) { open(4) }
            ShiftCalendar(vm, month, setMonth, edit, if (fits) cell.coerceAtMost(50.dp) else 46.dp)
            if (!fits) Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable private fun Tile(title: String, index: Int, height: Dp, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.glass(onClick = onClick).padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        val icons = if (isDark()) nightIcons else dayIcons
        Image(painterResource(icons[index]), null, Modifier.size((height * 0.4f).coerceAtMost(54.dp)))
        HorizontalDivider(Modifier.padding(vertical = 3.dp).width(80.dp), 2.dp, Red)
        Text(title, textAlign = TextAlign.Center, maxLines = 2, style = MaterialTheme.typography.titleMedium)
    }

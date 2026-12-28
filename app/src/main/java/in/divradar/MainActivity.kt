package `in`.divradar

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

fun share(c: Context, text: String, pkg: String? = null) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try { c.startActivity(if (pkg != null) i.setPackage(pkg) else Intent.createChooser(i, "Share")) }
    catch (e: ActivityNotFoundException) { c.startActivity(Intent.createChooser(i.setPackage(null), "Share")) }
}

class MainActivity : ComponentActivity() {
    private val vm: ScanViewModel by viewModels()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (b == null && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        schedule(this)
        setContent { MaterialTheme(darkColorScheme(primary = Color(0xFF5EEAD4), secondary = Color(0xFFFBBF24),
            background = Color(0xFF071A18), surface = Color(0xFF0E2A27))) { App(vm) } }
    }

    @Composable fun App(vm: ScanViewModel) {
        val p = prefs(this)
        val picks by vm.picks.collectAsState()
        val busy by vm.busy.collectAsState()
        val msg by vm.msg.collectAsState()
        val lastScan by vm.lastScan.collectAsState()
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var watch by remember { mutableStateOf(p.getStringSet("watch", emptySet())!!.toSet()) }
        var min by remember { mutableFloatStateOf(p.getInt("min", 10).toFloat()) }
        var invest by rememberSaveable { mutableStateOf(p.getString("invest", "100000") ?: "100000") }
        val listStates = remember { List(3) { LazyListState() } }
        BackHandler(enabled = tab != 0) { tab = 0 }
        Scaffold(bottomBar = { NavigationBar {
            listOf("📡" to "Picks", "⭐" to "Watch", "🧮" to "Income", "⚙️" to "Settings").forEachIndexed { i, t ->
                NavigationBarItem(tab == i, { tab = i }, { Text(t.first) }, label = { Text(t.second) }) }
        } }) { pad ->
            Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
                Text("DivRadar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(if (lastScan.isEmpty()) "Not scanned yet" else "Last scan: $lastScan IST")
                if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (tab) {
                    3 -> {
                        Text("Minimum yield: ${min.toInt()}%", Modifier.padding(top = 24.dp))
                        Slider(min, { min = it; p.edit().putInt("min", it.toInt()).apply() }, valueRange = 3f..20f)
                        Text("Changes to minimum yield apply on the next scan.")
                        Text("Auto-scan: weekdays, hourly 9:30–15:30 IST. Allow unrestricted battery use for reliable alerts.", Modifier.padding(top = 12.dp))
                    }
                    else -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ vm.refresh() }, enabled = !busy) { Text("Scan now") }
                            val shown = if (tab == 1) picks.filter { it.symbol in watch } else picks
                            OutlinedButton({ share(this@MainActivity, shown.take(10).joinToString("\n\n") { it.text() }) },
                                enabled = shown.isNotEmpty()) { Text("Share list") }
                        }
                        if (tab == 2) OutlinedTextField(invest, {
                            val v = it.filter(Char::isDigit).take(10)
                            invest = v
                            p.edit().putString("invest", v).apply()
                        }, label = { Text("Amount per stock (₹)") }, singleLine = true)
                        val list = if (tab == 1) picks.filter { it.symbol in watch } else picks
                        if (list.isEmpty()) Text(if (tab == 1) "Star a pick to watch it." else "No picks yet. Tap Scan now.", Modifier.padding(top = 24.dp))
                        key(tab) {
                        LazyColumn(state = listStates[tab], verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                            items(list, key = { it.symbol }) { s -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.symbol, style = MaterialTheme.typography.titleLarge)
                                    Text("%.1f%%".format(s.yld), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text("₹${s.price} · dividends ₹${"%.2f".format(s.dps)} · 52w ₹${s.low}–₹${s.high}")
                                Text(s.verdict, fontWeight = FontWeight.Bold)
                                if (s.upcoming.isNotEmpty()) Text("Upcoming ex-date: ${s.upcoming}", color = MaterialTheme.colorScheme.primary)
                                if (tab == 2) {
                                    val shares = ((invest.toLongOrNull() ?: 0) / s.price).toLong()
                                    Text("$shares shares → about ₹${"%.0f".format(shares * s.dps)} a year before tax, if repeated")
                                } else s.news.take(3).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                                Row {
                                    TextButton({ watch = if (s.symbol in watch) watch - s.symbol else watch + s.symbol
                                        p.edit().putStringSet("watch", watch).apply() }) { Text(if (s.symbol in watch) "★ Watching" else "☆ Watch") }
                                    TextButton({ share(this@MainActivity, s.text(), "com.whatsapp") }) { Text("WhatsApp") }
                                    TextButton({ share(this@MainActivity, s.text()) }) { Text("Share") }
                                }
                            } } }
                        }
                        }
                    }
                }
            }
        }
    }
}

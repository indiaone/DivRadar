package `in`.divradar

import android.content.*
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.concurrent.thread

fun share(c: Context, text: String, pkg: String? = null) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try { c.startActivity(if (pkg != null) i.setPackage(pkg) else Intent.createChooser(i, "Share")) }
    catch (e: ActivityNotFoundException) { c.startActivity(Intent.createChooser(i.setPackage(null), "Share")) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        schedule(this)
        setContent { MaterialTheme(darkColorScheme(primary = Color(0xFF5EEAD4), secondary = Color(0xFFFBBF24),
            background = Color(0xFF071A18), surface = Color(0xFF0E2A27))) { App() } }
    }

    @Composable fun App() {
        val p = prefs(this)
        var picks by remember { mutableStateOf(load(this)) }
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var busy by remember { mutableStateOf(false) }
        var msg by remember { mutableStateOf("") }
        var watch by remember { mutableStateOf(p.getStringSet("watch", emptySet())!!.toSet()) }
        var min by remember { mutableFloatStateOf(p.getInt("min", 10).toFloat()) }
        var invest by rememberSaveable { mutableStateOf("100000") }
        val listStates = remember { List(3) { LazyListState() } }
        fun refresh() {
            busy = true; msg = ""
            thread {
                val r = runCatching { scan(this) }
                runOnUiThread { busy = false; r.onSuccess { picks = it }.onFailure { msg = "Scan failed: ${it.message}" } }
            }
        }
        Scaffold(bottomBar = { NavigationBar {
            listOf("📡" to "Picks", "⭐" to "Watch", "🧮" to "Income", "⚙️" to "Settings").forEachIndexed { i, t ->
                NavigationBarItem(tab == i, { tab = i }, { Text(t.first) }, label = { Text(t.second) }) }
        } }) { pad ->
            Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
                Text("DivRadar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Last scan: ${p.getString("at", "never")} IST")
                if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (tab) {
                    3 -> {
                        Text("Minimum yield: ${min.toInt()}%", Modifier.padding(top = 24.dp))
                        Slider(min, { min = it; p.edit().putInt("min", it.toInt()).apply() }, valueRange = 3f..20f)
                        Text("Auto-scan: weekdays, hourly 9:30–15:30 IST. Allow unrestricted battery use for reliable alerts.")
                    }
                    else -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ refresh() }, enabled = !busy) { Text("Scan now") }
                            val shown = if (tab == 1) picks.filter { it.symbol in watch } else picks
                            OutlinedButton({ share(this@MainActivity, shown.take(10).joinToString("\n\n") { it.text() }) },
                                enabled = shown.isNotEmpty()) { Text("Share list") }
                        }
                        if (tab == 2) OutlinedTextField(invest, { invest = it.filter(Char::isDigit).take(10) }, label = { Text("Amount per stock (₹)") })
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

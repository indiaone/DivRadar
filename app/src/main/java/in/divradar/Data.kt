package `in`.divradar

import android.content.Context
import android.text.Html
import org.json.*
import java.net.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

val IST: ZoneId = ZoneId.of("Asia/Kolkata")
fun prefs(c: Context) = c.getSharedPreferences("dr", Context.MODE_PRIVATE)

data class Pick(val symbol: String, val name: String, val price: Double, val dps: Double, val yld: Double,
    val low: Double, val high: Double, val upcoming: String, val special: Boolean,
    val score: Int = 0, val news: List<String> = emptyList()) {
    val verdict get() = when {
        score < 0 -> "Caution: negative news"
        special -> "Check: includes special dividend"
        yld > 25 -> "Verify: unusually high yield"
        price < low * 1.05 -> "Caution: near 52-week low"
        else -> "Worth researching"
    }
    fun text() = "$symbol ($name)\n₹$price | trailing yield ${"%.1f".format(yld)}% | dividends ₹$dps\n$verdict" +
        (if (upcoming.isNotEmpty()) "\nUpcoming ex-date: $upcoming" else "") +
        (news.firstOrNull()?.let { "\nNews: $it" } ?: "") + "\nNot investment advice."
    fun json() = JSONObject().put("s", symbol).put("n", name).put("p", price).put("d", dps).put("y", yld)
        .put("l", low).put("h", high).put("u", upcoming).put("x", special).put("c", score).put("w", JSONArray(news))
    companion object {
        fun from(o: JSONObject) = Pick(o.getString("s"), o.getString("n"), o.getDouble("p"), o.getDouble("d"),
            o.getDouble("y"), o.getDouble("l"), o.getDouble("h"), o.getString("u"), o.getBoolean("x"), o.getInt("c"),
            o.getJSONArray("w").let { a -> List(a.length()) { a.getString(it) } })
    }
}

fun load(c: Context): List<Pick> = JSONArray(prefs(c).getString("picks", "[]")).let { a ->
    List(a.length()) { Pick.from(a.getJSONObject(it)) } }

object Net {
    private val cookies = CookieManager().also { CookieHandler.setDefault(it) }
    fun open(url: String, body: String? = null, headers: Map<String, String> = emptyMap()): Pair<String, String?> {
        cookies.cookieStore
        val h = URL(url).openConnection() as HttpURLConnection
        h.connectTimeout = 20000; h.readTimeout = 40000
        h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        h.setRequestProperty("Accept-Language", "en-IN,en")
        headers.forEach { h.setRequestProperty(it.key, it.value) }
        if (body != null) { h.requestMethod = "POST"; h.doOutput = true; h.outputStream.use { it.write(body.toByteArray()) } }
        if (h.responseCode >= 400) error("${URL(url).host} returned ${h.responseCode}")
        return h.inputStream.bufferedReader().use { it.readText() } to h.getHeaderField("Mcp-Session-Id")
    }
}

/** Minimal MCP streamable-HTTP client. */
class Mcp(private val url: String) {
    private var session: String? = null
    private var ready = false
    private fun send(method: String, params: JSONObject, id: Int?): String {
        val msg = JSONObject().put("jsonrpc", "2.0").put("method", method).put("params", params)
        id?.let { msg.put("id", it) }
        val h = mutableMapOf("Content-Type" to "application/json", "Accept" to "application/json, text/event-stream")
        session?.let { h["Mcp-Session-Id"] = it }
        val (text, sid) = Net.open(url, msg.toString(), h)
        if (sid != null) session = sid
        return if (text.trimStart().startsWith("{")) text
        else text.lineSequence().filter { it.startsWith("data:") }.map { it.drop(5).trim() }
            .lastOrNull { it.contains("\"result\"") || it.contains("\"error\"") } ?: ""
    }
    @Synchronized private fun init() {
        if (ready) return
        send("initialize", JSONObject().put("protocolVersion", "2025-03-26").put("capabilities", JSONObject())
            .put("clientInfo", JSONObject().put("name", "DivRadar").put("version", "1.0")), 1)
        send("notifications/initialized", JSONObject(), null)
        ready = true
    }
    fun call(tool: String, args: JSONObject = JSONObject()): String {
        init()
        val msg = send("tools/call", JSONObject().put("name", tool).put("arguments", args), 2)
        val r = JSONObject(msg)
        val result = r.optJSONObject("result")
            ?: error(r.optJSONObject("error")?.optString("message")?.take(200) ?: "MCP request failed")
        val text = result.optJSONArray("content")?.optJSONObject(0)?.optString("text") ?: ""
        if (result.optBoolean("isError")) error("Market data error: ${text.take(160)}")
        return text
    }
}

/** Finds every quote object, whatever the wrapper looks like. */
fun quotes(node: Any?, out: MutableMap<String, JSONObject>) {
    if (node is JSONObject) {
        if (node.has("symbol") && node.has("lastTradedPrice")) out[node.getString("symbol")] = node
        else node.keys().forEach { quotes(node.opt(it), out) }
    } else if (node is JSONArray) for (i in 0 until node.length()) quotes(node.opt(i), out)
}

private val good = listOf("profit rises", "profit jumps", "order win", "wins order", "upgrade", "record", "dividend", "buyback", "surge", "growth")
private val bad = listOf("fraud", "probe", "sebi", "downgrade", "loss", "falls", "plunge", "default", "penalty", "raid", "resign", "slump")

fun news(name: String): Pair<Int, List<String>> {
    val q = URLEncoder.encode("\"${name.removeSuffix(" Limited")}\" share when:30d", "UTF-8")
    val xml = Net.open("https://news.google.com/rss/search?q=$q&hl=en-IN&gl=IN&ceid=IN:en").first
    var score = 0
    val lines = Regex("<item>.*?<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL).findAll(xml).take(5).map { m ->
        val t = Html.fromHtml(m.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString().trim()
        val s = good.count { t.lowercase().contains(it) } - bad.count { t.lowercase().contains(it) }
        score += s
        (if (s > 0) "▲ " else if (s < 0) "▼ " else "• ") + t
    }.toList()
    return score to lines
}

private const val MCP_URL = "https://mcp.nseindia.in/cmmkt/mcp"
private val quotePrefixes = (('0'..'9') + ('A'..'Z')).map { it.toString() }

/** cm_get_equity_stocks requires limit + symbolFilter and returns at most 500 rows, so cover A-Z and digits. */
fun marketQuotes(): Map<String, JSONObject> {
    val market = java.util.concurrent.ConcurrentHashMap<String, JSONObject>()
    val chunks = quotePrefixes.chunked((quotePrefixes.size + 5) / 6)
    val pool = java.util.concurrent.Executors.newFixedThreadPool(chunks.size)
    try {
        val jobs = chunks.map { chunk ->
            pool.submit {
                val mcp = Mcp(MCP_URL)
                chunk.forEach { p ->
                    var failure: Throwable? = null
                    for (attempt in 1..3) {
                        try {
                            val raw = mcp.call("cm_get_equity_stocks",
                                JSONObject().put("limit", 500).put("symbolFilter", p))
                            quotes(org.json.JSONTokener(raw).nextValue(), market)
                            failure = null
                            break
                        } catch (e: Exception) {
                            failure = e
                            if (attempt < 3) runCatching { Thread.sleep(300L * attempt) }
                        }
                    }
                    failure?.let { throw it }
                }
            }
        }
        try { jobs.forEach { it.get() } }
        catch (e: java.util.concurrent.ExecutionException) { throw e.cause ?: e }
    } finally {
        pool.shutdownNow()
    }
    return market
}

fun scan(c: Context): List<Pick> {
    val market = marketQuotes()
    if (market.isEmpty()) error("No stock prices received")

    val today = LocalDate.now(IST)
    val f = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    var actionsRaw: String? = null
    var actionsFailure: Throwable? = null
    for (attempt in 1..3) {
        try {
            Net.open("https://www.nseindia.com/companies-listing/corporate-filings-actions")
            actionsRaw = Net.open("https://www.nseindia.com/api/corporates-corporateActions?index=equities" +
                "&from_date=${today.minusDays(365).format(f)}&to_date=${today.plusDays(90).format(f)}").first
            actionsFailure = null
            break
        } catch (e: Exception) {
            actionsFailure = e
            if (attempt < 3) runCatching { Thread.sleep(300L * attempt) }
        }
    }
    actionsFailure?.let { throw it }
    val actions = JSONArray(actionsRaw ?: "[]")
    val exFmt = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    val amount = Regex("""\bR[se]\.?\s*-?\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
    val rows = (0 until actions.length()).map { actions.getJSONObject(it) }
        .filter { it.optString("subject").contains("dividend", true) }
        .distinctBy { it.optString("symbol") + it.optString("exDate") + it.optString("subject") }
        .groupBy { it.optString("symbol") }

    val min = prefs(c).getInt("min", 10)
    val base = rows.mapNotNull { (sym, list) ->
        val q = market[sym] ?: return@mapNotNull null
        val price = q.optDouble("lastTradedPrice", 0.0)
        var dps = 0.0; var next = ""; var nextDate: LocalDate? = null; var special = false
        list.forEach { a ->
            val ex = runCatching { LocalDate.parse(a.optString("exDate"), exFmt) }.getOrNull() ?: return@forEach
            val subject = a.optString("subject")
            if (ex.isAfter(today)) {
                if (nextDate == null || ex.isBefore(nextDate)) { nextDate = ex; next = a.optString("exDate") }
            } else {
                dps += amount.findAll(subject).sumOf { it.groupValues[1].toDouble() }
                if (subject.contains("special", true)) special = true
            }
        }
        if (price <= 0 || dps * 100 / price <= min) null
        else Pick(sym, list.first().optString("comp", sym), price, dps, dps * 100 / price,
            q.optDouble("fiftyTwoWeekLow"), q.optDouble("fiftyTwoWeekHigh"), next, special)
    }.sortedByDescending { it.yld }.take(30)
    val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
    val found = try {
        val jobs = base.map { p ->
            pool.submit<Pick> {
                runCatching { news(p.name) }.getOrNull()?.let { p.copy(score = it.first, news = it.second) }
                    ?: p.copy(news = listOf("• News unavailable"))
            }
        }
        jobs.map { it.get() }
    } finally {
        pool.shutdownNow()
    }
    prefs(c).edit().putString("picks", JSONArray(found.map { it.json() }).toString())
        .putString("at", LocalDateTime.now(IST).format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"))).apply()
    return found
}

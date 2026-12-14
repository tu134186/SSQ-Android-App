package com.tu.ssq

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime
import java.util.UUID

class AppState(private val context: Context) {
    private val prefs = context.getSharedPreferences("ssq_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var retryCount = 0

    var draws by mutableStateOf<List<Draw>>(emptyList())
        private set
    var tickets by mutableStateOf<List<Ticket>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var lastUpdated by mutableStateOf<Long?>(null)
        private set
    var tab by mutableStateOf(0)
    var toast by mutableStateOf<String?>(null)

    var aiPick by mutableStateOf<AIPick?>(null)
        private set
    var aiLoading by mutableStateOf(false)
        private set
    var aiError by mutableStateOf<String?>(null)
        private set
    var aiKey by mutableStateOf(prefs.getString("ai_key", "") ?: "")
        private set

    var hasMoreHistory by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    private var loadedPage = 1

    /** 新一期开奖且自己中奖时，通知界面弹结果 */
    var winEvent by mutableStateOf<WinEvent?>(null)

    data class WinEvent(val code: String, val count: Int, val money: Int, val best: Int)

    init {
        load()
    }

    val latest: Draw? get() = draws.firstOrNull()

    fun prefString(key: String, def: String = ""): String = prefs.getString(key, def) ?: def
    fun prefBool(key: String, def: Boolean = false): Boolean = prefs.getBoolean(key, def)
    fun setPrefString(key: String, value: String) { prefs.edit().putString(key, value).apply() }

    fun setAIKey(key: String) {
        aiKey = key
        prefs.edit().putString("ai_key", key).apply()
    }
    fun setPrefBool(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }
    fun setPrefFloat(key: String, value: Float) { prefs.edit().putFloat(key, value).apply() }

    private fun dayText(t: ZonedDateTime): String =
        String.format("%04d-%02d-%02d", t.year, t.monthValue, t.dayOfMonth)

    val shouldHaveNewDraw: Boolean
        get() {
            val d = latest ?: return false
            return d.dateText < dayText(Schedule.lastDraw())
        }

    suspend fun refresh(silent: Boolean = false, manual: Boolean = false) {
        if (loading) return
        loading = true
        try {
            val list = withContext(Dispatchers.IO) {
                try {
                    Api.fetch(100, 1)
                } catch (e: Exception) {
                    Thread.sleep(1000)
                    Api.fetch(100, 1)
                }
            }
            val oldLatest = draws.firstOrNull()?.code
            val map = LinkedHashMap<String, Draw>()
            for (d in list) map[d.code] = d
            for (d in draws) if (!map.containsKey(d.code)) map[d.code] = d
            draws = map.values.sortedByDescending { it.code }
            if (loadedPage == 1) hasMoreHistory = list.size >= 100
            lastUpdated = System.currentTimeMillis()
            error = null
            saveDraws()
            retryCount = 0
            if (manual) toast = "已是最新"

            draws.firstOrNull()?.let { d ->
                recordHits(d)
                if (oldLatest != null && oldLatest != d.code) {
                    notifyWinners(d)
                }
                checkAutoWin(d)
            }
        } catch (e: Exception) {
            if (!silent || draws.isEmpty()) {
                error = if (e is java.io.IOException) "网络连不上，检查一下网络再试" else "开奖数据读取失败，稍后再试"
            }
            // 30 秒后悄悄重试（最多 3 次）
            if (retryCount < 3) {
                retryCount++
                scope.launch {
                    delay(30_000)
                    refresh(silent = true)
                }
            }
        } finally {
            loading = false
        }
    }

    private fun recordHits(draw: Draw) {
        var list = tickets
        var changed = false
        list.forEachIndexed { i, t ->
            // 开奖之后才记的票没参加这期
            if (isPending(t)) return@forEachIndexed
            if (t.history.containsKey(draw.code)) return@forEachIndexed
            val h = Judge.hit(t, draw)
            if (h.isWinner) {
                val nh = HashMap(t.history)
                nh[draw.code] = WinRecord(
                    code = draw.code,
                    money = h.fixedMoney * t.multiple.coerceAtLeast(1),
                    date = System.currentTimeMillis()
                )
                list = list.toMutableList().also { it[i] = t.copy(history = nh) }
                changed = true
            }
        }
        if (changed) {
            tickets = list
            saveTickets()
        }
    }

    private fun notifyWinners(draw: Draw) {
        if (!prefBool("notify_win") || tickets.isEmpty()) return
        val winners = tickets.mapNotNull { t ->
            if (isPending(t)) return@mapNotNull null
            val h = Judge.hit(t, draw)
            if (h.isWinner) t to h else null
        }
        if (winners.isEmpty()) return
        val money = winners.sumOf { it.second.fixedMoney * it.first.multiple.coerceAtLeast(1) }
        val best = winners.minByOrNull { it.second.level }?.second?.levelName ?: ""
        Notifier.notifyWin(context, draw.code, winners.size, money, best)
    }

    // ---- 我的号码 ----

    fun addTicket(reds: List<Int>, blue: Int, note: String = "", multiple: Int = 1, silent: Boolean = false): Boolean {
        val m = multiple.coerceIn(1, 99)
        val sorted = reds.sorted()
        if (tickets.any { it.reds.sorted() == sorted && it.blue == blue }) {
            if (!silent) toast = "这注号码已经有了"
            return false
        }
        tickets = listOf(Ticket(id = UUID.randomUUID().toString(), reds = sorted, blue = blue, note = note, multiple = m)) + tickets
        saveTickets()
        if (!silent) toast = "已保存 1 注"
        latest?.let { recordHits(it) }
        return true
    }

    /** 复式：拆成多注保存，返回新增注数 */
    fun addComplex(reds: List<Int>, blues: List<Int>, multiple: Int, note: String): Int {
        val combos = Lottery.combinations(reds.sorted(), 6)
        var added = 0
        combos.forEach { combo ->
            blues.sorted().forEach { b ->
                val ok = addTicket(combo, b, note.ifBlank { "复式" }, multiple, silent = true)
                if (ok) added++
            }
        }
        toast = if (added > 0) "已保存 $added 注" else "这些号码都已经记过了"
        return added
    }

    fun deleteTickets(ids: Set<String>): Int {
        val n = tickets.count { ids.contains(it.id) }
        if (n > 0) {
            tickets = tickets.filterNot { ids.contains(it.id) }
            saveTickets()
            toast = "已删除 $n 注"
        }
        return n
    }

    fun deleteTicket(id: String) {
        tickets = tickets.filterNot { it.id == id }
        saveTickets()
    }

    /** 这注是否在最新一期开奖之后才记的（还没参加开奖） */
    fun isPending(t: Ticket): Boolean {
        val d = latest ?: return false
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
        val day = try {
            fmt.parse(d.dateText)
        } catch (e: Exception) {
            return false
        } ?: return false
        val cal = java.util.Calendar.getInstance()
        cal.time = day
        cal.set(java.util.Calendar.HOUR_OF_DAY, 21)
        cal.set(java.util.Calendar.MINUTE, 15)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return t.createdAt > cal.timeInMillis
    }

    fun hit(t: Ticket): HitInfo? {
        val d = latest ?: return null
        if (isPending(t)) return null
        return Judge.hit(t, d)
    }

    val pendingCount: Int
        get() = tickets.count { isPending(it) }

    data class Ledger(val cost: Int, val won: Int, val thisPeriod: Int, val count: Int)

    val ledger: Ledger
        get() {
            var cost = 0
            var won = 0
            tickets.forEach { t ->
                cost += t.cost
                won += t.totalWon
            }
            val period = latest?.let { d ->
                tickets.sumOf { it.history[d.code]?.money ?: 0 }
            } ?: 0
            return Ledger(cost, won, period, tickets.size)
        }

    data class Summary(val totalWinner: Int, val totalMoney: Int, val bestLevel: Int)

    val summary: Summary
        get() {
            var winner = 0
            var money = 0
            var best = 0
            for (t in tickets) {
                val h = hit(t) ?: continue
                if (h.isWinner) {
                    winner++
                    money += h.fixedMoney * t.multiple.coerceAtLeast(1)
                    if (best == 0 || h.level < best) best = h.level
                }
            }
            return Summary(winner, money, best)
        }

    // ---- 兑奖 / 守号 / 账单 ----

    val pendingClaims: List<Pair<Ticket, WinRecord>>
        get() {
            val out = ArrayList<Pair<Ticket, WinRecord>>()
            tickets.forEach { t ->
                t.history.values.forEach { r ->
                    if (!r.claimed && !r.expired) out.add(t to r)
                }
            }
            return out.sortedByDescending { it.second.date }
        }

    val winTimeline: List<Pair<Ticket, WinRecord>>
        get() {
            val out = ArrayList<Pair<Ticket, WinRecord>>()
            tickets.forEach { t -> t.history.values.forEach { out.add(t to it) } }
            return out.sortedByDescending { it.second.date }
        }

    fun markClaimed(ticketId: String, code: String) {
        tickets = tickets.map { t ->
            if (t.id == ticketId) {
                val r = t.history[code] ?: return@map t
                val nh = HashMap(t.history)
                nh[code] = r.copy(claimed = true)
                t.copy(history = nh)
            } else t
        }
        saveTickets()
        toast = "已标记为兑奖"
    }

    private val heldCache = HashMap<String, Int>()
    private var heldCacheKey = ""

    fun heldPeriods(t: Ticket): Int {
        val key = draws.firstOrNull()?.code ?: ""
        if (heldCacheKey != key) {
            heldCache.clear()
            heldCacheKey = key
        }
        heldCache[t.id]?.let { return it }
        val f = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
        val start = f.format(java.util.Date(t.createdAt))
        val n = draws.count { it.dateText >= start }
        heldCache[t.id] = n
        return n
    }

    data class Yearly(val year: Int, val cost: Int, val won: Int, val tickets: Int, val wins: Int) {
        val profit: Int get() = won - cost
    }

    val yearly: Yearly
        get() {
            val y = java.time.LocalDate.now().year
            var cost = 0
            var won = 0
            var cnt = 0
            var wins = 0
            tickets.forEach { t ->
                val ty = java.time.Instant.ofEpochMilli(t.createdAt)
                    .atZone(java.time.ZoneId.systemDefault()).year
                if (ty == y) { cost += t.cost; cnt++ }
                t.history.values.forEach { r ->
                    val ry = java.time.Instant.ofEpochMilli(r.date)
                        .atZone(java.time.ZoneId.systemDefault()).year
                    if (ry == y) { won += r.money; wins++ }
                }
            }
            return Yearly(y, cost, won, cnt, wins)
        }

    private fun checkAutoWin(draw: Draw) {
        val seen = prefs.getString("last_seen_draw", null)
        if (seen != null && seen != draw.code) {
            val winners = tickets.mapNotNull { t ->
                val h = Judge.hit(t, draw)
                if (h.isWinner) t to h else null
            }
            if (winners.isNotEmpty()) {
                val money = winners.sumOf { it.second.fixedMoney * it.first.multiple.coerceAtLeast(1) }
                val best = winners.minByOrNull { it.second.level }?.second?.level ?: 0
                winEvent = WinEvent(draw.code, winners.size, money, best)
            }
        }
        prefs.edit().putString("last_seen_draw", draw.code).apply()
    }

    /** 再往前加载 100 期 */
    suspend fun loadMore() {
        if (loadingMore || !hasMoreHistory) return
        loadingMore = true
        try {
            val next = loadedPage + 1
            val list = withContext(Dispatchers.IO) { Api.fetch(next * 100, next) }
            if (list.isEmpty()) {
                hasMoreHistory = false
            } else {
                val map = LinkedHashMap<String, Draw>()
                draws.forEach { map[it.code] = it }
                list.forEach { if (!map.containsKey(it.code)) map[it.code] = it }
                draws = map.values.sortedByDescending { it.code }
                loadedPage = next
                if (list.size < 100) hasMoreHistory = false
                saveDraws()
            }
        } catch (e: Exception) {
            toast = "加载失败，稍后再试"
        } finally {
            loadingMore = false
        }
    }

    // ---- 导入导出 ----

    fun exportText(): String = TicketCodec.encode(tickets)

    fun importText(text: String): Int {
        val parsed = TicketCodec.decode(text)
        var added = 0
        val list = tickets.toMutableList()
        parsed.forEach { t ->
            if (list.any { it.reds.sorted() == t.reds.sorted() && it.blue == t.blue }) return@forEach
            list.add(t)
            added++
        }
        if (added > 0) {
            tickets = list.sortedByDescending { it.createdAt }
            saveTickets()
            latest?.let { recordHits(it) }
        }
        toast = if (added > 0) "导入了 $added 注" else "没有可导入的新号码"
        return added
    }

    // ---- AI ----

    suspend fun runAIPick() {
        if (aiLoading) return
        aiLoading = true
        aiError = null
        try {
            val pick = withContext(Dispatchers.IO) {
                AISelector.pick(
                    draws,
                    prefString("ai_key"),
                    prefString("ai_model", "deepseek-chat")
                )
            }
            aiPick = pick
        } catch (e: AIException) {
            aiError = e.message
        } catch (e: Exception) {
            aiError = "AI 选号失败，再试一次"
        } finally {
            aiLoading = false
        }
    }

    // ---- 缓存 ----

    private fun load() {
        draws = Api.drawsFromJson(prefs.getString("draws", "[]") ?: "[]")
        tickets = Api.ticketsFromJson(prefs.getString("tickets", "[]") ?: "[]")
        val t = prefs.getLong("updated", 0L)
        if (t > 0L) lastUpdated = t
    }

    private fun saveDraws() {
        prefs.edit()
            .putString("draws", Api.drawsToJson(draws))
            .putLong("updated", System.currentTimeMillis())
            .apply()
    }

    private fun saveTickets() {
        prefs.edit().putString("tickets", Api.ticketsToJson(tickets)).apply()
    }
}

/// 号码导入导出的文本格式：01,02,03,04,05,06|08|x2
object TicketCodec {
    fun encode(tickets: List<Ticket>): String = tickets.joinToString("\n") { t ->
        val reds = t.reds.joinToString(",") { String.format("%02d", it) }
        val note = if (t.note.isBlank()) "" else "|" + t.note.replace("|", " ")
        "$reds|${String.format("%02d", t.blue)}|x${t.multiple}$note"
    }

    fun decode(text: String): List<Ticket> {
        val out = ArrayList<Ticket>()
        text.split("\n").forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split("|")
            if (parts.size < 2) return@forEach
            val reds = parts[0].split(",", "，", " ", "、")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..33 }
            val blue = parts[1].trim().toIntOrNull() ?: return@forEach
            if (reds.size != 6 || blue !in 1..16) return@forEach
            var multiple = 1
            var note = "导入"
            if (parts.size >= 3) {
                val third = parts[2].trim()
                val m = third.removePrefix("x").removePrefix("X").toIntOrNull()
                if (third.startsWith("x", true) && m != null) {
                    multiple = m.coerceIn(1, 99)
                } else if (third.isNotEmpty()) {
                    note = third
                }
            }
            if (parts.size >= 4 && parts[3].trim().isNotEmpty()) note = parts[3].trim()
            out.add(Ticket(id = UUID.randomUUID().toString(), reds = reds.sorted(), blue = blue, note = note, multiple = multiple))
        }
        return out
    }
}

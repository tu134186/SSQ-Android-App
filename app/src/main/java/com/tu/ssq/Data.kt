package com.tu.ssq

import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

data class Prize(val type: Int, val num: Int, val money: Int) {
    val levelName: String
        get() = when (type) {
            1 -> "一等奖"
            2 -> "二等奖"
            3 -> "三等奖"
            4 -> "四等奖"
            5 -> "五等奖"
            6 -> "六等奖"
            else -> "其他"
        }
}

data class Draw(
    val code: String,
    val date: String,
    val red: String,
    val blue: String,
    val poolmoney: String?,
    val sales: String?,
    val content: String?,
    val prizes: List<Prize>,
    val detailsLink: String? = null
) {
    val reds: List<Int>
        get() = red.split(",").mapNotNull { it.trim().toIntOrNull() }

    val blueNum: Int
        get() = blue.trim().toIntOrNull() ?: 0

    val dateText: String
        get() = date.substringBefore("(")

    val weekday: String
        get() {
            val i = date.indexOf('(')
            val j = date.indexOf(')')
            return if (i >= 0 && j > i) date.substring(i + 1, j) else ""
        }

    val dateLine: String
        get() = if (weekday.isEmpty()) dateText else "$dateText 周$weekday"

    val shortDate: String
        get() = if (dateText.length >= 10) dateText.substring(5) else dateText

    val shortDateLine: String
        get() = if (weekday.isEmpty()) shortDate else "$shortDate 周$weekday"

    val poolMoney: Long
        get() = poolmoney?.trim()?.toLongOrNull() ?: 0L

    val salesMoney: Long
        get() = sales?.trim()?.toLongOrNull() ?: 0L

    fun prize(level: Int): Prize? = prizes.firstOrNull { it.type == level }
}

data class WinRecord(
    val code: String,
    val money: Int,
    val date: Long,
    val claimed: Boolean = false
) {
    val deadline: java.time.LocalDate
        get() = java.time.Instant.ofEpochMilli(date)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .plusDays(60)

    val daysLeft: Int
        get() = java.time.temporal.ChronoUnit.DAYS
            .between(java.time.LocalDate.now(), deadline)
            .toInt()

    val expired: Boolean get() = daysLeft < 0
}

data class Ticket(
    val id: String,
    val reds: List<Int>,
    val blue: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val multiple: Int = 1,
    /** 期号 -> 该期命中金额（已乘倍数），只存中奖的 */
    val history: Map<String, WinRecord> = emptyMap()
) {
    val key: String
        get() = reds.sorted().joinToString(",") + "|" + blue

    val cost: Int get() = 2 * multiple.coerceAtLeast(1)
    val totalWon: Int get() = history.values.sumOf { it.money }
}

object Lottery {
    /** 从 n 个里选 k 个的全部组合 */
    fun combinations(arr: List<Int>, k: Int): List<List<Int>> {
        if (k <= 0 || arr.size < k) return emptyList()
        val out = ArrayList<List<Int>>()
        val cur = ArrayList<Int>()
        fun dfs(start: Int) {
            if (cur.size == k) {
                out.add(ArrayList(cur))
                return
            }
            var i = start
            while (i < arr.size) {
                cur.add(arr[i])
                dfs(i + 1)
                cur.removeAt(cur.size - 1)
                i++
            }
        }
        dfs(0)
        return out
    }

    /** 复式注数 C(reds,6) * blues */
    fun betCount(reds: Int, blues: Int): Int {
        if (reds < 6 || blues < 1) return 0
        var c = 1
        for (i in 0 until 6) c = c * (reds - i) / (i + 1)
        return c * blues
    }
}

/** 每个号码当前遗漏多少期（0 = 最新一期就出了） */
fun omission(draws: List<Draw>, blue: Boolean): Map<Int, Int> {
    val map = HashMap<Int, Int>()
    draws.forEachIndexed { index, d ->
        val nums = if (blue) listOf(d.blueNum) else d.reds
        nums.forEach { n ->
            if (!map.containsKey(n)) map[n] = index
        }
    }
    return map
}

data class HitInfo(
    val redHits: Int,
    val blueHit: Boolean,
    val level: Int,
    val fixedMoney: Int
) {
    val isWinner: Boolean get() = level > 0

    val levelName: String
        get() = when (level) {
            1 -> "一等奖"
            2 -> "二等奖"
            3 -> "三等奖"
            4 -> "四等奖"
            5 -> "五等奖"
            6 -> "六等奖"
            else -> "未中奖"
        }

    val summary: String
        get() {
            if (level > 0) return "中 $redHits 红${if (blueHit) " 1 蓝" else ""} · $levelName"
            if (redHits == 0 && !blueHit) return "没中"
            return "中 $redHits 红${if (blueHit) " 1 蓝" else ""} · 没中奖"
        }
}

object Judge {
    fun hit(t: Ticket, d: Draw): HitInfo {
        val reds = t.reds.toSet()
        val drawReds = d.reds.toSet()
        val redHits = reds.intersect(drawReds).size
        val blueHit = t.blue == d.blueNum
        var level = 0
        var money = 0
        when {
            redHits == 6 && blueHit -> { level = 1; money = 0 }
            redHits == 6 -> { level = 2; money = 0 }
            redHits == 5 && blueHit -> { level = 3; money = 3000 }
            redHits == 5 -> { level = 4; money = 200 }
            redHits == 4 && blueHit -> { level = 4; money = 200 }
            redHits == 4 -> { level = 5; money = 10 }
            redHits == 3 && blueHit -> { level = 5; money = 10 }
            blueHit -> { level = 6; money = 5 }
        }
        return HitInfo(redHits, blueHit, level, money)
    }
}

object Schedule {
    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val drawDays = setOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)

    fun now(): ZonedDateTime = ZonedDateTime.now(zone)

    fun nextDraw(now: ZonedDateTime = now()): ZonedDateTime {
        var i = 0
        while (i <= 8) {
            val day = now.toLocalDate().plusDays(i.toLong())
            if (drawDays.contains(day.dayOfWeek)) {
                val t = day.atTime(21, 15).atZone(zone)
                if (t.isAfter(now)) return t
            }
            i++
        }
        return now.plusDays(1)
    }

    fun lastDraw(now: ZonedDateTime = now()): ZonedDateTime {
        var i = 0
        while (i <= 8) {
            val day = now.toLocalDate().minusDays(i.toLong())
            if (drawDays.contains(day.dayOfWeek)) {
                val t = day.atTime(21, 15).atZone(zone)
                if (!t.isAfter(now)) return t
            }
            i++
        }
        return now.minusDays(1)
    }

    fun weekdayName(t: ZonedDateTime): String = when (t.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        else -> "周日"
    }

    fun dateTimeText(t: ZonedDateTime): String =
        "${t.monthValue}月${t.dayOfMonth}日 " + String.format("%02d:%02d", t.hour, t.minute)
}


/** 春节休市：除夕 ~ 正月初八（用 Android 自带的农历） */
object Holiday {
    private var cachedYear = -1
    private var cached: List<Long> = emptyList()

    private fun springFestivals(around: Long = System.currentTimeMillis()): List<Long> {
        val year = java.time.Instant.ofEpochMilli(around)
            .atZone(java.time.ZoneId.systemDefault()).year
        if (cachedYear == year && cached.isNotEmpty()) return cached

        val out = ArrayList<Long>()
        val cc = android.icu.util.ChineseCalendar()
        val zone = java.time.ZoneId.systemDefault()
        var day = java.time.LocalDate.now().minusDays(40)
        val end = day.plusDays(440)
        while (day.isBefore(end)) {
            val millis = day.atStartOfDay(zone).toInstant().toEpochMilli()
            cc.timeInMillis = millis
            val month = cc.get(android.icu.util.ChineseCalendar.MONTH)
            val d = cc.get(android.icu.util.ChineseCalendar.DATE)
            if (month == 0 && d == 1) out.add(millis)
            day = day.plusDays(1)
        }
        cached = out
        cachedYear = year
        return out
    }

    /** 当前是否在休市期内，返回 (开始, 结束) */
    fun springBreakRange(now: Long = System.currentTimeMillis()): Pair<Long, Long>? {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        for (s in springFestivals(now)) {
            val start = java.time.Instant.ofEpochMilli(s).atZone(zone).toLocalDate().minusDays(1)
            val end = java.time.Instant.ofEpochMilli(s).atZone(zone).toLocalDate().plusDays(7)
            if (!today.isBefore(start) && !today.isAfter(end)) {
                return start.atStartOfDay(zone).toInstant().toEpochMilli() to
                    end.atStartOfDay(zone).toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun isSpringBreak(now: Long = System.currentTimeMillis()): Boolean = springBreakRange(now) != null

    fun nextBreakStart(now: Long = System.currentTimeMillis()): Long? {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        for (s in springFestivals(now)) {
            val start = java.time.Instant.ofEpochMilli(s).atZone(zone).toLocalDate().minusDays(1)
            if (start.isAfter(today)) {
                return start.atStartOfDay(zone).toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun text(millis: Long): String {
        val f = java.text.SimpleDateFormat("M月d日", java.util.Locale.CHINA)
        return f.format(java.util.Date(millis))
    }
}

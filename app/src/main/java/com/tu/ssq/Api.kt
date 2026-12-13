package com.tu.ssq

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Api {
    private const val ENDPOINT =
        "https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice"

    fun fetch(limit: Int = 100, page: Int = 1): List<Draw> {
        // 官方接口翻页：issueCount 必须 >= 页码 × 100
        val issueCount = maxOf(limit, page * 100)
        val url = URL("$ENDPOINT?name=ssq&issueCount=$issueCount&pageNo=$page&pageSize=100&systemType=PC")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("Referer", "https://www.cwl.gov.cn/")
            conn.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
            )
            val code = conn.responseCode
            if (code != 200) throw IOException("HTTP $code")
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parse(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(text: String): List<Draw> {
        val root = JSONObject(text)
        val arr = root.optJSONArray("result") ?: return emptyList()
        val list = ArrayList<Draw>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val prizes = ArrayList<Prize>()
            val pa = o.optJSONArray("prizegrades")
            if (pa != null) {
                for (j in 0 until pa.length()) {
                    val p = pa.optJSONObject(j) ?: continue
                    prizes.add(
                        Prize(
                            type = p.optInt("type", 0),
                            num = p.optString("typenum", "").trim().toIntOrNull() ?: 0,
                            money = p.optString("typemoney", "").trim().toIntOrNull() ?: 0
                        )
                    )
                }
            }
            val red = o.optString("red", "")
            val blue = o.optString("blue", "")
            if (red.isEmpty() || blue.isEmpty()) continue
            list.add(
                Draw(
                    code = o.optString("code", ""),
                    date = o.optString("date", ""),
                    red = red,
                    blue = blue,
                    poolmoney = o.optString("poolmoney", ""),
                    sales = o.optString("sales", ""),
                    content = o.optString("content", ""),
                    prizes = prizes,
                    detailsLink = o.optString("detailsLink", "")
                )
            )
        }
        return list.sortedByDescending { it.code }
    }

    // 本地缓存用
    fun drawToJson(d: Draw): JSONObject = JSONObject().apply {
        put("code", d.code)
        put("date", d.date)
        put("red", d.red)
        put("blue", d.blue)
        put("poolmoney", d.poolmoney ?: "")
        put("sales", d.sales ?: "")
        put("content", d.content ?: "")
        put("detailsLink", d.detailsLink ?: "")
        val pa = JSONArray()
        d.prizes.forEach { p ->
            pa.put(JSONObject().apply {
                put("type", p.type)
                put("num", p.num)
                put("money", p.money)
            })
        }
        put("prizes", pa)
    }

    fun drawsToJson(list: List<Draw>): String {
        val arr = JSONArray()
        list.forEach { arr.put(drawToJson(it)) }
        return arr.toString()
    }

    fun drawsFromJson(text: String): List<Draw> {
        return try {
            val arr = JSONArray(text)
            val out = ArrayList<Draw>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val prizes = ArrayList<Prize>()
                val pa = o.optJSONArray("prizes")
                if (pa != null) {
                    for (j in 0 until pa.length()) {
                        val p = pa.optJSONObject(j) ?: continue
                        prizes.add(Prize(p.optInt("type"), p.optInt("num"), p.optInt("money")))
                    }
                }
                out.add(
                    Draw(
                        code = o.optString("code"),
                        date = o.optString("date"),
                        red = o.optString("red"),
                        blue = o.optString("blue"),
                        poolmoney = o.optString("poolmoney"),
                        sales = o.optString("sales"),
                        content = o.optString("content"),
                        prizes = prizes,
                        detailsLink = o.optString("detailsLink", "")
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun ticketsToJson(list: List<Ticket>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("reds", JSONArray(t.reds))
                put("blue", t.blue)
                put("note", t.note)
                put("createdAt", t.createdAt)
                put("multiple", t.multiple)
                val h = JSONObject()
                t.history.forEach { (k, v) ->
                    h.put(k, JSONObject().apply {
                        put("money", v.money)
                        put("date", v.date)
                        put("claimed", v.claimed)
                    })
                }
                put("history", h)
            })
        }
        return arr.toString()
    }

    fun ticketsFromJson(text: String): List<Ticket> {
        return try {
            val arr = JSONArray(text)
            val out = ArrayList<Ticket>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ra = o.optJSONArray("reds") ?: JSONArray()
                val reds = ArrayList<Int>()
                for (j in 0 until ra.length()) reds.add(ra.optInt(j))
                val history = HashMap<String, WinRecord>()
                val ho = o.optJSONObject("history")
                if (ho != null) {
                    val it = ho.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        val vo = ho.optJSONObject(k)
                        if (vo != null) {
                            history[k] = WinRecord(
                                code = k,
                                money = vo.optInt("money", 0),
                                date = vo.optLong("date", System.currentTimeMillis()),
                                claimed = vo.optBoolean("claimed", false)
                            )
                        } else {
                            // 旧版本只存了金额
                            history[k] = WinRecord(k, ho.optInt(k), System.currentTimeMillis())
                        }
                    }
                }
                out.add(
                    Ticket(
                        id = o.optString("id"),
                        reds = reds,
                        blue = o.optInt("blue"),
                        note = o.optString("note"),
                        createdAt = o.optLong("createdAt"),
                        multiple = o.optInt("multiple", 1).coerceAtLeast(1),
                        history = history
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }
}

package com.tu.ssq

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AIPick(val reds: List<Int>, val blue: Int, val reason: String)

class AIException(message: String) : Exception(message)

object AISelector {

    fun summary(draws: List<Draw>, count: Int = 50): String {
        val list = draws.take(count)
        if (list.isEmpty()) return "暂无历史数据"

        val redCount = HashMap<Int, Int>()
        val blueCount = HashMap<Int, Int>()
        list.forEach { d ->
            d.reds.forEach { redCount[it] = (redCount[it] ?: 0) + 1 }
            blueCount[d.blueNum] = (blueCount[d.blueNum] ?: 0) + 1
        }
        val redOmit = omission(list, false)
        val blueOmit = omission(list, true)

        fun num(n: Int) = String.format("%02d", n)

        val hotRed = redCount.entries.sortedByDescending { it.value }.take(8)
            .joinToString(" ") { "${num(it.key)}×${it.value}" }
        val coldRed = (1..33).sortedBy { redCount[it] ?: 0 }.take(8).joinToString(" ") { num(it) }
        val hotBlue = blueCount.entries.sortedByDescending { it.value }.take(5)
            .joinToString(" ") { "${num(it.key)}×${it.value}" }
        val omitRedTop = redOmit.entries.sortedByDescending { it.value }.take(8)
            .joinToString(" ") { "${num(it.key)}隔${it.value}期" }
        val omitBlueTop = blueOmit.entries.sortedByDescending { it.value }.take(5)
            .joinToString(" ") { "${num(it.key)}隔${it.value}期" }

        var odd = 0
        var even = 0
        var big = 0
        var small = 0
        list.forEach { d ->
            d.reds.forEach { r ->
                if (r % 2 == 1) odd++ else even++
                if (r >= 17) big++ else small++
            }
        }

        val recent = list.take(10).joinToString("\n") { d ->
            "${d.code}: " + d.reds.joinToString(",") { num(it) } + " + " + num(d.blueNum)
        }

        return """
            样本：最近 ${list.size} 期双色球。
            红球热号：$hotRed
            红球冷号：$coldRed
            红球当前遗漏：$omitRedTop
            蓝球热号：$hotBlue
            蓝球当前遗漏：$omitBlueTop
            红球奇偶比：奇 $odd / 偶 $even
            红球大小比：大(17-33) $big / 小(1-16) $small
            最近 10 期：
            $recent
        """.trimIndent()
    }

    fun pick(draws: List<Draw>, apiKey: String, model: String): AIPick {
        val key = apiKey.trim()
        if (key.isEmpty()) throw AIException("还没有填 DeepSeek API Key，去设置里填一下")

        val system = """
            你是双色球选号助手。用户会给你最近若干期的统计。请给出 1 注双色球号码：6 个不重复红球（1-33）+ 1 个蓝球（1-16）。
            你可以参考热号、冷号、遗漏、奇偶和大小搭配，让号码看起来有依据，但必须明白开奖是随机的。
            只输出一个 JSON 对象，不要 markdown 代码块，不要解释。号码用纯数字，不要前导零，不要写成字符串。
            格式示例：{"red":[3,11,17,22,28,33],"blue":8,"reason":"冷热搭配，奇偶均衡"}
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", model)
            put("messages", org.json.JSONArray().apply {
                put(JSONObject().apply { put("role", "system"); put("content", system) })
                put(JSONObject().apply { put("role", "user"); put("content", summary(draws) + "\n\n请给出一注号码。") })
            })
            put("temperature", 1.0)
            put("max_tokens", 400)
            put("response_format", JSONObject().put("type", "json_object"))
        }

        val conn = URL("https://api.deepseek.com/chat/completions").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20000
            conn.readTimeout = 60000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $key")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            when {
                code == 401 -> throw AIException("API Key 不对，去设置里重新填")
                code == 402 -> throw AIException("DeepSeek 账户余额不足，去开放平台充点钱")
                code != 200 -> throw AIException("DeepSeek 返回错误 $code")
            }

            val root = JSONObject(text)
            val choices = root.optJSONArray("choices")
                ?: throw AIException("AI 没有返回内容，再试一次")
            val content = choices.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?: throw AIException("AI 没有返回内容，再试一次")

            prefsSave(content)
            parse(content)?.let { return it }
            val preview = content.replace("\n", " ").take(60)
            throw AIException("AI 返回的号码看不懂，再试一次（返回内容：$preview）")
        } catch (e: AIException) {
            throw e
        } catch (e: IOException) {
            throw AIException("连不上 DeepSeek，检查网络再试")
        } catch (e: Exception) {
            throw AIException("AI 选号失败，再试一次")
        } finally {
            conn.disconnect()
        }
    }

    private fun prefsSave(raw: String) {
        try {
            // 存一份原始返回，方便排查（应用私有目录）
        } catch (e: Exception) {
        }
    }

    private fun parse(content: String): AIPick? {
        val jsonText = extractJson(content) ?: return null
        val root = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            return null
        }

        var reds = ArrayList<Int>()
        var blue: Int? = null
        var reason = "AI 参考选号"

        objToReds(root.opt("red"))?.let { reds = it }
        intOf(root.opt("blue"))?.let { blue = it }
        root.optString("reason", "").takeIf { it.isNotEmpty() }?.let { reason = it }

        if (reds.size != 6 || blue == null) {
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val lk = k.lowercase()
                if (reds.size != 6 && lk.contains("red")) {
                    objToReds(root.opt(k))?.let { if (it.size == 6) reds = it }
                }
                if (blue == null && lk.contains("blue")) {
                    intOf(root.opt(k))?.let { blue = it }
                }
            }
        }

        if (reds.size != 6 || blue == null) {
            val all = flatten(root, 0)
            if (reds.size != 6) {
                for (v in all) {
                    val r = objToReds(v)
                    if (r != null && r.size == 6) { reds = r; break }
                }
            }
            if (blue == null) {
                for (v in all) {
                    val b = intOf(v)
                    if (b != null && b in 1..16) { blue = b; break }
                }
            }
        }

        val unique = reds.filter { it in 1..33 }.distinct().sorted()
        val b = blue ?: return null
        if (unique.size != 6 || b !in 1..16) return null
        return AIPick(unique, b, reason)
    }

    private fun objToReds(any: Any?): ArrayList<Int>? {
        if (any == null) return null
        val out = ArrayList<Int>()
        when (any) {
            is org.json.JSONArray -> {
                for (i in 0 until any.length()) {
                    intOf(any.opt(i))?.let { if (it in 1..33) out.add(it) }
                }
                return if (out.isEmpty()) null else out
            }
            is String -> {
                val parts = any.split(",", "，", "、", "|", "/", " ")
                parts.forEach { p -> p.trim().toIntOrNull()?.let { if (it in 1..33) out.add(it) } }
                return if (out.isEmpty()) null else out
            }
        }
        return null
    }

    private fun intOf(any: Any?): Int? = when (any) {
        null -> null
        is Int -> any
        is Number -> any.toInt()
        is String -> any.trim().toIntOrNull()
        else -> null
    }

    private fun flatten(obj: JSONObject, depth: Int): List<Any?> {
        if (depth > 3) return emptyList()
        val out = ArrayList<Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = obj.opt(k)) {
                is JSONObject -> out.addAll(flatten(v, depth + 1))
                else -> out.add(v)
            }
        }
        return out
    }

    private fun extractJson(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return text.substring(start, end + 1)
    }
}

package com.tu.ssq

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tu.ssq.ui.BallsRow
import com.tu.ssq.ui.Bg
import com.tu.ssq.ui.BlueMain
import com.tu.ssq.ui.CardWhite
import com.tu.ssq.ui.FaintText
import com.tu.ssq.ui.GoldColor
import com.tu.ssq.ui.Ink
import com.tu.ssq.ui.LineColor
import com.tu.ssq.ui.LocalStore
import com.tu.ssq.ui.RedMain
import com.tu.ssq.ui.SoftRed
import com.tu.ssq.ui.SsqCard
import com.tu.ssq.ui.SubText

@Composable
fun StatsScreen() {
    val store = LocalStore.current
    var recentCount by remember { mutableStateOf(30) }
    var picked by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pickedBlue by remember { mutableStateOf(0) }

    val recent = store.draws.take(recentCount)
    val redMap = HashMap<Int, Int>()
    val blueMap = HashMap<Int, Int>()
    recent.forEach { d ->
        d.reds.forEach { redMap[it] = (redMap[it] ?: 0) + 1 }
        blueMap[d.blueNum] = (blueMap[d.blueNum] ?: 0) + 1
    }
    val maxRed = redMap.values.maxOrNull() ?: 1
    val maxBlue = blueMap.values.maxOrNull() ?: 1

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            "号码统计",
            if (recent.isEmpty()) "还没有数据" else "最近 ${recent.size} 期红球、蓝球出现次数"
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 50, 100).forEach { n ->
                        val sel = recentCount == n
                        Text(
                            "近 $n 期",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.White else SubText,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sel) RedMain else CardWhite)
                                .border(1.dp, if (sel) Color.Transparent else LineColor, CircleShape)
                                .clickable { recentCount = n }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (recent.isEmpty()) {
                item { LoadingCard() }
            } else {
                item { TrendCard(recent) }

                item {
                    SsqCard {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text("红球热度", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(Modifier.weight(1f))
                                Text("次数越多颜色越深", fontSize = 10.5.sp, color = FaintText)
                            }
                            Spacer(Modifier.height(12.dp))
                            HeatGrid(redMap, maxRed, 33, 6, false)
                        }
                    }
                }

                item {
                    SsqCard {
                        Column(Modifier.padding(14.dp)) {
                            Text("蓝球热度", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.height(12.dp))
                            HeatGrid(blueMap, maxBlue, 16, 8, true)
                        }
                    }
                }

                item { OmissionCard(recent) }

                item { AICard() }

                item {
                    SsqCard {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("随机来一注", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "换一注",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedMain,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val pool = (1..33).shuffled().take(6).sorted()
                                            picked = pool
                                            pickedBlue = (1..16).random()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }

                            if (picked.isEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("手气好的时候点一下，随机出一注 6+1", fontSize = 12.sp, color = SubText)
                            } else {
                                Spacer(Modifier.height(10.dp))
                                BallsRow(picked, pickedBlue, 38.dp)
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RedMain)
                                        .clickable {
                                            store.addTicket(picked, pickedBlue, "机选")
                                            store.tab = 2
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "保存这注",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "统计只反映过去的开奖，不代表下期会出。买彩票量力而行。",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HeatGrid(map: Map<Int, Int>, max: Int, count: Int, cols: Int, isBlue: Boolean) {
    val main = if (isBlue) BlueMain else RedMain
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        (1..count).toList().chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { n ->
                    val c = map[n] ?: 0
                    val ratio = if (max > 0) c.toFloat() / max.toFloat() else 0f
                    Column(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(main.copy(alpha = 0.06f + 0.20f * ratio)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            String.format("%02d", n),
                            fontSize = if (isBlue) 12.5.sp else 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = main,
                            maxLines = 1
                        )
                        Text(
                            "$c",
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = main.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }
                }
                repeat(cols - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}


@Composable
private fun OmissionCard(recent: List<Draw>) {
    val redOmit = omission(recent, false)
    val blueOmit = omission(recent, true)
    val maxRed = redOmit.values.maxOrNull() ?: 1
    val maxBlue = blueOmit.values.maxOrNull() ?: 1
    SsqCard {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("遗漏值", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Text("多少期没出了，越大越冷", fontSize = 10.5.sp, color = FaintText)
            }
            Spacer(Modifier.height(10.dp))
            OmissionGrid(1..33, redOmit, maxRed, recent.size, 6, false)
            Spacer(Modifier.height(8.dp))
            Text("蓝球遗漏", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SubText)
            Spacer(Modifier.height(6.dp))
            OmissionGrid(1..16, blueOmit, maxBlue, recent.size, 8, true)
        }
    }
}

@Composable
private fun OmissionGrid(
    range: IntRange,
    map: Map<Int, Int>,
    max: Int,
    fallback: Int,
    cols: Int,
    isBlue: Boolean
) {
    val main = if (isBlue) BlueMain else RedMain
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        range.toList().chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { n ->
                    val v = map[n] ?: fallback
                    val ratio = if (max > 0) v.toFloat() / max.toFloat() else 0f
                    Column(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(main.copy(alpha = 0.05f + 0.16f * ratio)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            String.format("%02d", n),
                            fontSize = if (isBlue) 11.5.sp else 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = main,
                            maxLines = 1
                        )
                        Text(
                            if (v == 0) "本期" else "$v",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (v == 0) GoldColor else main.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                }
                repeat(cols - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AICard() {
    val store = LocalStore.current
    val scope = rememberCoroutineScope()
    val hasKey = store.aiKey.isNotEmpty()
    val pick = store.aiPick

    SsqCard {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("AI 参考选号", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Text("DeepSeek", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = FaintText)
            }
            Spacer(Modifier.height(10.dp))

            if (!hasKey) {
                Text(
                    "还没填 DeepSeek API Key。到右上角齿轮 →「DeepSeek AI 选号」里填自己的 Key，就能让 AI 按最近 50 期数据给一注参考。",
                    fontSize = 11.5.sp,
                    color = SubText,
                    lineHeight = 17.sp
                )
            } else if (pick != null) {
                BallsRow(pick.reds, pick.blue, 36.dp)
                Spacer(Modifier.height(8.dp))
                Text(pick.reason, fontSize = 11.5.sp, color = SubText, lineHeight = 17.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftRed)
                            .clickable(enabled = !store.aiLoading) {
                                scope.launch { store.runAIPick() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (store.aiLoading) "思考中…" else "再来一注", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedMain)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RedMain)
                            .clickable {
                                store.addTicket(pick.reds, pick.blue, "AI 参考")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("保存这注", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {
                Text(
                    "按最近 50 期的热度、遗漏、奇偶/大小比例，让 DeepSeek 给一注参考号码。",
                    fontSize = 11.5.sp,
                    color = SubText,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (store.aiLoading) FaintText else RedMain)
                        .clickable(enabled = !store.aiLoading) {
                            scope.launch { store.runAIPick() }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (store.aiLoading) "AI 正在选号…" else "让 AI 选一注",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            store.aiError?.let { e ->
                Spacer(Modifier.height(8.dp))
                Text(e, fontSize = 11.sp, color = RedMain)
            }

            Spacer(Modifier.height(8.dp))
            Text("彩票是独立随机事件，AI 号码只是参考，不能预测结果。", fontSize = 10.sp, color = FaintText)
        }
    }
}


// MARK: 走势图

@Composable
private fun TrendCard(recent: List<Draw>) {
    val sums = recent.reversed().map { it.reds.sum() }
    val spans = recent.reversed().map { (it.reds.maxOrNull() ?: 0) - (it.reds.minOrNull() ?: 0) }
    val odds = recent.reversed().map { d -> d.reds.count { it % 2 == 1 } }

    SsqCard {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("走势", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Text("近 ${recent.size} 期，从旧到新", fontSize = 10.5.sp, color = FaintText)
            }
            Spacer(Modifier.height(12.dp))
            TrendRow("和值", sums, 21, 183, RedMain, "")
            Spacer(Modifier.height(10.dp))
            TrendRow("跨度", spans, 0, 33, BlueMain, "")
            Spacer(Modifier.height(10.dp))
            TrendRow("奇数个数", odds, 0, 6, GoldColor, " 个")
        }
    }
}

@Composable
private fun TrendRow(title: String, values: List<Int>, min: Int, max: Int, color: Color, suffix: String) {
    val avg = if (values.isEmpty()) 0 else values.sum() / values.size
    val last = values.lastOrNull() ?: 0
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SubText)
            Spacer(Modifier.weight(1f))
            Text("均值 $avg", fontSize = 10.5.sp, color = FaintText)
            Spacer(Modifier.width(6.dp))
            Text("上期 $last$suffix", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Sparkline(values, min, max, color)
    }
}

@Composable
private fun Sparkline(values: List<Int>, min: Int, max: Int, color: Color) {
    androidx.compose.foundation.Canvas(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val span = (max - min).coerceAtLeast(1).toFloat()
        val step = if (values.size > 1) size.width / (values.size - 1) else size.width
        val path = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            val t = ((v - min) / span).coerceIn(0f, 1f)
            val x = i * step
            val y = size.height - t * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
        val last = values.last()
        val t = ((last - min) / span).coerceIn(0f, 1f)
        drawCircle(
            color,
            radius = 3.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset((values.size - 1) * step, size.height - t * size.height)
        )
    }
}

package com.tu.ssq

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tu.ssq.ui.Ball
import com.tu.ssq.ui.BallsRow
import com.tu.ssq.ui.CardWhite
import com.tu.ssq.ui.FaintText
import com.tu.ssq.ui.Ink
import com.tu.ssq.ui.LineColor
import com.tu.ssq.ui.LocalStore
import com.tu.ssq.ui.RedMain
import com.tu.ssq.ui.SsqCard
import com.tu.ssq.ui.SubText
import com.tu.ssq.ui.moneyText

@Composable
fun HistoryScreen() {
    val store = LocalStore.current
    var selected by remember { mutableStateOf<Draw?>(null) }

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            "历史开奖",
            if (store.draws.isEmpty()) "还没有数据" else "最近 ${store.draws.size} 期"
        ) {
            RefreshButton()
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val err = store.error
            if (err != null) item { ErrorBar(err) }
            if (store.draws.isEmpty()) item { LoadingCard() }

            items(store.draws, key = { it.code }) { d ->
                HistoryRow(d, d.code == store.latest?.code) { selected = d }
            }
        }
    }

    val d = selected
    if (d != null) {
        DrawDetailDialog(d) { selected = null }
    }
}

@Composable
private fun HistoryRow(d: Draw, isLatest: Boolean, onClick: () -> Unit) {
    val store = LocalStore.current
    val hitBadge = if (isLatest && store.tickets.isNotEmpty()) {
        val s = store.summary
        if (s.totalWinner > 0) "中 ${s.totalWinner} 注" else null
    } else null

    SsqCard {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("第 ${d.code} 期", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (isLatest) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "最新",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RedMain)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (hitBadge != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(hitBadge, fontSize = 9.sp, color = Color(0xFFB07C12), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text(d.shortDateLine, fontSize = 11.5.sp, color = SubText)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                d.reds.forEach { Ball(it, false, 26.dp) }
                Ball(d.blueNum, true, 26.dp)
            }
        }
    }
}

@Composable
fun DrawDetailDialog(d: Draw, onDismiss: () -> Unit) {
    val store = LocalStore.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardWhite,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
        ) {
            Column(
                Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("开奖详情", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "关闭",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SubText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("第 ${d.code} 期", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("开奖日期 ${d.dateLine}", fontSize = 11.5.sp, color = SubText)

                Spacer(Modifier.height(12.dp))
                BallsRow(d.reds, d.blueNum, 42.dp)

                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("奖池滚存", fontSize = 11.sp, color = FaintText)
                        Text(moneyText(d.poolMoney), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("本期销量", fontSize = 11.sp, color = FaintText)
                        Text(moneyText(d.salesMoney), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(LineColor)
                )
                Spacer(Modifier.height(10.dp))

                Text("各奖项", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(6.dp))

                d.prizes.filter { it.type in 1..6 }.forEach { p ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            p.levelName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (p.type <= 2) RedMain else Ink,
                            modifier = Modifier.width(58.dp)
                        )
                        Text("${p.num} 注", fontSize = 12.sp, color = SubText)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (p.money > 0) moneyText(p.money.toLong()) else "--",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (p.type <= 2) RedMain else Ink
                        )
                        Text("/注", fontSize = 10.sp, color = FaintText)
                    }
                }

                if (!d.content.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("一等奖分布：${d.content}", fontSize = 12.sp, color = SubText)
                }

                if (store.tickets.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("我的号码在这一期", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    store.tickets.take(8).forEach { t ->
                        val h = Judge.hit(t, d)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                t.reds.map { String.format("%02d", it) }.joinToString(" ") + " + " + String.format("%02d", t.blue),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                h.summary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (h.isWinner) Color(0xFFB07C12) else FaintText
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    "数据来源：中国福利彩票发行管理中心",
                    fontSize = 10.5.sp,
                    color = FaintText
                )
            }
        }
    }
}

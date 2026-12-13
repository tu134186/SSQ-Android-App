package com.tu.ssq

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import android.content.Intent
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
import com.tu.ssq.ui.moneyText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

@Composable
fun LatestScreen() {
    val store = LocalStore.current
    val latest = store.latest
    var showSettings by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            "双色球",
            if (latest != null) "最新一期 · 第 ${latest.code} 期" else "最新开奖结果"
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsButton { showSettings = true }
                RefreshButton()
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (latest != null) {
                    DrawCard(latest)
                    if (store.pendingClaims.isNotEmpty()) {
                        PendingClaimBar()
                    }
                } else if (store.loading) {
                    LoadingCard()
                } else {
                    EmptyCard()
                }
            }

            if (latest != null) {
                item { CountdownCard() }
                if (store.shouldHaveNewDraw) {
                    item { PendingBar() }
                }
                if (store.tickets.isNotEmpty()) {
                    item { TicketSummaryCard() }
                }
                item { PrizeCard(latest) }
            }

            val err = store.error
            if (err != null) {
                item { ErrorBar(err) }
            }
            item { FooterNote() }
        }
    }

    if (showSettings) {
        SettingsDialog { showSettings = false }
    }
}

@Composable
fun SettingsButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CardWhite)
            .border(1.dp, LineColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Settings,
            contentDescription = "设置",
            tint = SubText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun DrawCard(d: Draw) {
    SsqCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("第 ${d.code} 期", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(d.dateLine, fontSize = 12.sp, color = SubText, fontWeight = FontWeight.Medium)
            }
            Text(
                "已开奖",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = RedMain,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SoftRed)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            BallsRow(d.reds, d.blueNum, 42.dp)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(LineColor)
        )

        Row(Modifier.padding(vertical = 12.dp)) {
            InfoBlock("奖池滚存", moneyText(d.poolMoney), Modifier.weight(1f))
            Box(
                Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(LineColor)
            )
            InfoBlock("本期销量", moneyText(d.salesMoney), Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoBlock(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 11.sp, color = FaintText)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
fun PendingClaimBar() {
    val store = LocalStore.current
    val list = store.pendingClaims
    val first = list.firstOrNull() ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GoldColor.copy(alpha = 0.10f))
            .border(1.dp, GoldColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { store.tab = 2 }
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("有 ${list.size} 注奖还没兑", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("最近一注 ${first.second.money} 元，还剩 ${first.second.daysLeft} 天", fontSize = 11.sp, color = SubText)
        }
        Text("去兑奖 ›", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = GoldColor)
    }
}

@Composable
fun CountdownCard() {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMs = System.currentTimeMillis()
        }
    }

    val now = Instant.ofEpochMilli(nowMs).atZone(zone)
    val breakRange = Holiday.springBreakRange(nowMs)
    if (breakRange != null) {
        SsqCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("春节期间休市", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${Holiday.text(breakRange.first)} - ${Holiday.text(breakRange.second)}",
                        fontSize = 11.sp,
                        color = SubText
                    )
                }
                Text(
                    "这段时间不开奖，正月初九开市。休市期间买票会在开市后第一期开奖。",
                    fontSize = 11.5.sp,
                    color = SubText,
                    lineHeight = 17.sp
                )
            }
        }
        return
    }
    val next = Schedule.nextDraw(now)
    val secs = Duration.between(now, next).seconds.coerceAtLeast(0)
    val days = secs / 86400
    val hours = (secs % 86400) / 3600
    val minutes = (secs % 3600) / 60
    val seconds = secs % 60

    SsqCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("距下期开奖", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.weight(1f))
                Text(
                    "${Schedule.dateTimeText(next)} ${Schedule.weekdayName(next)}",
                    fontSize = 11.5.sp,
                    color = SubText,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (days > 0) TimeBox(days.toString(), "天")
                TimeBox(String.format("%02d", hours), "时")
                TimeBox(String.format("%02d", minutes), "分")
                TimeBox(String.format("%02d", seconds), "秒")
            }

            Text("双色球每周二、四、日 21:15 开奖", fontSize = 10.5.sp, color = FaintText)
        }
    }
}

@Composable
private fun RowScope.TimeBox(value: String, unit: String) {
    Column(
        Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(value, fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
        Text(unit, fontSize = 10.sp, lineHeight = 13.sp, color = FaintText, maxLines = 1)
    }
}

@Composable
fun PendingBar() {
    val store = LocalStore.current
    val scope = rememberCoroutineScope()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SoftRed)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .width(16.dp)
                .height(16.dp),
            strokeWidth = 2.dp,
            color = RedMain
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("这一期正在统计中", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text("刚开完奖，官方数据一般 1 分钟内发布", fontSize = 11.sp, color = SubText)
        }
        Text(
            "刷新",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = RedMain,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !store.loading) { scope.launch { store.refresh() } }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TicketSummaryCard() {
    val store = LocalStore.current
    val s = store.summary
    SsqCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { store.tab = 2 }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(42.dp)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(if (s.totalWinner > 0) GoldColor.copy(alpha = 0.16f) else Bg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (s.totalWinner > 0) "★" else "票",
                    fontSize = 17.sp,
                    color = if (s.totalWinner > 0) GoldColor else SubText,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (s.totalWinner > 0) {
                    Text(
                        "我的 ${store.tickets.size} 注里，有 ${s.totalWinner} 注中奖了",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        "固定奖金共 ${s.totalMoney} 元",
                        fontSize = 11.5.sp,
                        color = SubText,
                        maxLines = 1
                    )
                } else if (store.pendingCount == store.tickets.size) {
                    Text(
                        "我的 ${store.tickets.size} 注已记好",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    Text("等下一期开奖后自动对奖 · 点这里管理号码", fontSize = 11.5.sp, color = SubText, maxLines = 1)
                } else {
                    Text(
                        "我的 ${store.tickets.size} 注，这期没有中奖",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    Text("别灰心，下期继续 · 点这里管理号码", fontSize = 11.5.sp, color = SubText, maxLines = 1)
                }
            }
            Text("›", fontSize = 20.sp, color = FaintText)
        }
    }
}

@Composable
fun PrizeCard(d: Draw) {
    var expanded by remember { mutableStateOf(false) }
    val prizes = d.prizes.filter { it.type in 1..6 }
    val shown = if (expanded) prizes else prizes.take(3)

    SsqCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("本期中奖情况", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            if (prizes.size > 3) {
                Text(
                    if (expanded) "收起" else "全部奖项",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RedMain,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        shown.forEach { p ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
            Text(
                "一等奖分布：${d.content}",
                fontSize = 11.sp,
                color = SubText,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
            )
        } else {
            Spacer(Modifier.height(10.dp))
        }

        val ctx = LocalContext.current
        val link = d.detailsLink
        if (!link.isNullOrBlank()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.cwl.gov.cn" + link))
                            )
                        } catch (e: Exception) {
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("查看官方开奖公告 ↗", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = BlueMain)
            }
        }
    }
}

@Composable
fun LoadingCard() {
    SsqCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier
                    .width(22.dp)
                    .height(22.dp),
                strokeWidth = 2.5.dp,
                color = RedMain
            )
            Text("正在获取最新开奖结果…", fontSize = 13.sp, color = SubText)
        }
    }
}

@Composable
fun EmptyCard() {
    val store = LocalStore.current
    val scope = rememberCoroutineScope()
    SsqCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 46.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("还没拿到开奖数据", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text("检查一下网络，然后点下面的按钮", fontSize = 12.5.sp, color = SubText)
            Box(
                Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(RedMain)
                    .clickable(enabled = !store.loading) {
                        scope.launch { store.refresh() }
                    }
                    .padding(horizontal = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("重新获取", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
    }
}

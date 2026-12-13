package com.tu.ssq

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tu.ssq.ui.SoftBlue
import com.tu.ssq.ui.SubText

@Composable
fun TicketsScreen() {
    val store = LocalStore.current
    var showPicker by remember { mutableStateOf(false) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val subtitle = if (store.tickets.isEmpty()) {
        "把买过的号码存进来，开奖自动算"
    } else {
        val s = store.summary
        if (s.totalWinner > 0) "${store.tickets.size} 注 · 这期中奖 ${s.totalWinner} 注"
        else "${store.tickets.size} 注 · 对最新一期开奖"
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader("我的号码", subtitle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (store.tickets.isNotEmpty()) {
                    Text(
                        if (selecting) "完成" else "多选",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SubText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selecting = !selecting
                                selected = emptySet()
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                Box(
                    Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(RedMain)
                        .clickable { showPicker = true }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+ 添加", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (store.tickets.isEmpty()) {
                item { EmptyTicketsCard { showPicker = true } }
            } else {
                item { LedgerCard() }
                val d = store.latest
                if (d != null) {
                    item {
                        Text(
                            "对照第 ${d.code} 期（${d.shortDate}）开奖结果",
                            fontSize = 11.5.sp,
                            color = FaintText,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }
                }
                items(store.tickets, key = { it.id }) { t ->
                    TicketRow(
                        t,
                        showActions = !selecting,
                        selected = if (selecting) selected.contains(t.id) else null
                    ) {
                        selected = if (selected.contains(t.id)) selected - t.id else selected + t.id
                    }
                }
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardWhite)
                            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
                            .clickable { store.tab = 3 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "看看最近哪些号码出得多 ›",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RedMain,
                            maxLines = 1
                        )
                    }
                }
            }

            item {
                Text(
                    "彩票中奖是随机的，这里只帮你算，不预测结果。",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    
        if (selecting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(CardWhite)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(SoftRed)
                        .clickable {
                            selected = if (selected.size == store.tickets.size) emptySet()
                            else store.tickets.map { it.id }.toSet()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (selected.size == store.tickets.size && store.tickets.isNotEmpty()) "取消全选" else "全选",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RedMain
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected.isEmpty()) FaintText else RedMain)
                        .clickable(enabled = selected.isNotEmpty()) { confirmDelete = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (selected.isEmpty()) "删除" else "删除 ${selected.size} 注",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("删除 ${selected.size} 注？") },
                text = { Text("删除后这些号码记录就没了，不能恢复。") },
                confirmButton = {
                    TextButton(onClick = {
                        store.deleteTickets(selected)
                        selected = emptySet()
                        selecting = false
                        confirmDelete = false
                    }) { Text("删除", color = RedMain) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text("取消") }
                }
            )
        }

}

    if (showPicker) {
        NumberPickerDialog { showPicker = false }
    }
}

@Composable
private fun TicketRow(
    t: Ticket,
    showActions: Boolean = true,
    selected: Boolean? = null,
    onToggle: () -> Unit = {}
) {
    val store = LocalStore.current
    val hit = store.hit(t)
    var confirm by remember { mutableStateOf(false) }

    SsqCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = selected != null, onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) RedMain else CardWhite)
                        .border(1.5.dp, if (selected) RedMain else LineColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Text("✓", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    t.reds.forEach { Ball(it, false, 22.dp) }
                    Ball(t.blue, true, 22.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (t.multiple > 1) {
                        Text(
                            "x${t.multiple}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(RedMain.copy(alpha = 0.85f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (t.note.isNotBlank()) {
                        Text(t.note, fontSize = 11.sp, color = SubText, maxLines = 1)
                    }
                    if (t.totalWon > 0) {
                        Text("累计中 ${t.totalWon} 元", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = GoldColor)
                    }
                    Text("已守 ${store.heldPeriods(t)} 期", fontSize = 10.sp, color = FaintText)
                    val pending = t.history.values.filter { !it.claimed && !it.expired }.maxByOrNull { it.date }
                    if (pending != null) {
                        Text("待兑 ${pending.money} 元 · 剩 ${pending.daysLeft} 天", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = GoldColor)
                    }
                }
            }

            if (store.isPending(t)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "待开奖",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueMain,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SoftBlue)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("下一期开奖后自动对奖", fontSize = 10.sp, color = FaintText, maxLines = 1)
                }
            } else if (hit != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (hit.isWinner) hit.levelName else "没中",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hit.isWinner) Color.White else FaintText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (hit.isWinner) GoldColor else Bg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (hit.isWinner && hit.fixedMoney > 0) "${hit.fixedMoney} 元" else hit.summary,
                        fontSize = 10.5.sp,
                        color = if (hit.isWinner) GoldColor else FaintText,
                        maxLines = 1
                    )
                }
            }

            if (showActions) {
            Spacer(Modifier.width(6.dp))
            Text(
                "✕",
                fontSize = 13.sp,
                color = FaintText,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { confirm = true }
                    .padding(6.dp)
            )
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("删除这注？") },
            text = { Text("删除后这条号码记录就没有了。") },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteTicket(t.id)
                    confirm = false
                }) { Text("删除", color = RedMain) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun EmptyTicketsCard(action: () -> Unit) {
    SsqCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(SoftRed),
                contentAlignment = Alignment.Center
            ) {
                Text("票", fontSize = 26.sp, color = RedMain)
            }
            Text("还没记录号码", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "在彩票店买完两块钱一注，随手把号码存进来。\n以后开奖，打开就能看到中没中。",
                fontSize = 12.5.sp,
                color = SubText,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 19.sp
            )
            Box(
                Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(RedMain)
                    .clickable(onClick = action)
                    .padding(horizontal = 30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("记一注号码", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NumberGrid(
    range: IntRange,
    selected: Set<Int>,
    isBlue: Boolean,
    onToggle: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        range.toList().chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { n ->
                    val sel = selected.contains(n)
                    val main = if (isBlue) BlueMain else RedMain
                    Box(
                        Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) main else CardWhite)
                            .border(1.dp, if (sel) Color.Transparent else LineColor, RoundedCornerShape(10.dp))
                            .clickable { onToggle(n) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            String.format("%02d", n),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else main
                        )
                    }
                }
                repeat(7 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun NumberPickerDialog(onDismiss: () -> Unit) {
    val store = LocalStore.current
    var reds by remember { mutableStateOf(setOf<Int>()) }
    var blues by remember { mutableStateOf(setOf<Int>()) }
    var note by remember { mutableStateOf("") }
    var multiple by remember { mutableStateOf(1) }
    var complex by remember { mutableStateOf(false) }

    val betCount = Lottery.betCount(reds.size, blues.size)
    val totalCost = betCount * 2 * multiple
    val canSave = if (complex) {
        reds.size in 6..10 && blues.size in 1..3 && betCount > 1
    } else {
        reds.size == 6 && blues.size == 1
    }

    fun toggleRed(n: Int) {
        reds = if (reds.contains(n)) reds - n
        else if (reds.size < (if (complex) 10 else 6)) reds + n
        else {
            store.toast = if (complex) "复式最多选 10 个红球" else "红球最多选 6 个"
            reds
        }
    }

    fun toggleBlue(n: Int) {
        blues = if (complex) {
            if (blues.contains(n)) blues - n
            else if (blues.size < 3) blues + n
            else {
                store.toast = "复式最多选 3 个蓝球"
                blues
            }
        } else {
            if (blues.contains(n)) emptySet<Int>() else setOf(n)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardWhite,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            Column(
                Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("记一注号码", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "取消",
                        fontSize = 13.sp,
                        color = SubText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeChip("单式", !complex) {
                        complex = false
                        if (reds.size > 6) reds = reds.take(6).toSet()
                        if (blues.size > 1) blues = blues.take(1).toSet()
                    }
                    ModeChip("复式", complex) { complex = true }
                    Spacer(Modifier.weight(1f))
                    if (complex) {
                        Text("红 7-10 / 蓝 1-3", fontSize = 10.sp, color = FaintText)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Bg)
                        .padding(12.dp)
                ) {
                    if (reds.isEmpty() && blues.isEmpty()) {
                        Text(
                            "红球选 6 个，蓝球选 1 个" + if (complex) "（复式可多选）" else "",
                            fontSize = 12.5.sp,
                            color = SubText,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            reds.sorted().take(7).forEach { Ball(it, false, 28.dp) }
                            if (reds.size > 7) {
                                Text("+${reds.size - 7}", fontSize = 11.sp, color = SubText, modifier = Modifier.align(Alignment.CenterVertically))
                            }
                            blues.sorted().forEach { Ball(it, true, 28.dp) }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("红球", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text("已选 ${reds.size}/${if (complex) 10 else 6}", fontSize = 11.sp, color = FaintText)
                }
                Spacer(Modifier.height(7.dp))
                NumberGrid(1..33, reds, false) { toggleRed(it) }

                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("蓝球", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(if (blues.isEmpty()) "还没选" else "已选 ${blues.size} 个", fontSize = 11.sp, color = FaintText)
                }
                Spacer(Modifier.height(7.dp))
                NumberGrid(1..16, blues, true) { toggleBlue(it) }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("倍数", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    listOf(1, 2, 3, 5).forEach { m ->
                        val sel = multiple == m
                        Box(
                            Modifier
                                .size(width = 44.dp, height = 30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) RedMain else CardWhite)
                                .border(1.dp, if (sel) Color.Transparent else LineColor, RoundedCornerShape(9.dp))
                                .clickable { multiple = m },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("x$m", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else SubText)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Bg)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(if (complex) "复式注数" else "本注花费", fontSize = 12.sp, color = SubText)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (complex) "$betCount 注 · 共 $totalCost 元" else "$totalCost 元",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                }

                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(SoftRed)
                        .clickable {
                            val pool = (1..33).shuffled()
                            reds = pool.take(if (complex) 8 else 6).toSet()
                            val bp = (1..16).shuffled()
                            blues = bp.take(if (complex) 2 else 1).toSet()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (complex) "随机复式" else "机选一注", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RedMain)
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（选填）", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (canSave) RedMain else FaintText)
                        .clickable(enabled = canSave) {
                            if (complex) {
                                val n = store.addComplex(reds.toList(), blues.toList(), multiple, note.trim())
                                if (n > 0) onDismiss()
                            } else {
                                val b = blues.firstOrNull()
                                if (b != null && store.addTicket(reds.toList(), b, note.trim(), multiple)) onDismiss()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (canSave) {
                            if (complex) "保存 $betCount 注 · 共 $totalCost 元" else "保存这注 · $totalCost 元"
                        } else {
                            if (complex) "请选 6-10 红 + 1-3 蓝" else "请选满 6 红 1 蓝"
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) RedMain else CardWhite)
            .border(1.dp, if (selected) Color.Transparent else LineColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else SubText)
    }
}


@Composable
private fun LedgerCard() {
    val store = LocalStore.current
    val l = store.ledger
    SsqCard {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LedgerBlock("累计投入", "${l.cost} 元", Ink, Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(26.dp).background(LineColor))
            LedgerBlock("累计中奖", "${l.won} 元", if (l.won > 0) GoldColor else Ink, Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(26.dp).background(LineColor))
            LedgerBlock("本期", "${l.thisPeriod} 元", if (l.thisPeriod > 0) RedMain else Ink, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LedgerBlock(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 10.5.sp, color = FaintText)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

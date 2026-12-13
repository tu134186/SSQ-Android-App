package com.tu.ssq

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.tu.ssq.ui.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatementDialog(onDismiss: () -> Unit) {
    val store = LocalStore.current
    val ctx = LocalContext.current
    val y = store.yearly
    val wins = store.winTimeline

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Bg)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("账单", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CardWhite)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontSize = 14.sp, color = SubText)
                }
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SsqCard {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${y.year} 年度账单", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Text("按 App 里记录的号码统计", fontSize = 10.5.sp, color = SubText)
                            }
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(SoftRed)
                                    .clickable { sharePoster(ctx, y) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("生成图片", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RedMain)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            StatBlock("投入", "${y.cost} 元", Ink, Modifier.weight(1f))
                            VDivider()
                            StatBlock("中奖", "${y.won} 元", if (y.won > 0) GoldColor else Ink, Modifier.weight(1f))
                            VDivider()
                            StatBlock(
                                if (y.profit >= 0) "盈亏" else "亏损",
                                (if (y.profit >= 0) "+" else "") + "${y.profit} 元",
                                if (y.profit > 0) Color(0xFF21A359) else if (y.profit < 0) RedMain else Ink,
                                Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("共 ${y.tickets} 注 · 中奖 ${y.wins} 次", fontSize = 11.sp, color = FaintText)
                    }
                }

                SsqCard {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("中奖记录", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.weight(1f))
                            if (wins.isNotEmpty()) {
                                Text("共 ${wins.size} 次", fontSize = 10.5.sp, color = FaintText)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (wins.isEmpty()) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("还没有中奖记录", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SubText)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "记的号码中奖后，这里会出现每一期的记录和兑奖倒计时",
                                    fontSize = 11.sp,
                                    color = FaintText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            wins.take(50).forEach { (t, r) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("第 ${r.code} 期", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                        Text(dateText(r.date), fontSize = 10.5.sp, color = FaintText)
                                    }
                                    Text(
                                        "+${r.money} 元",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldColor
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when {
                                            r.claimed -> "已兑奖"
                                            r.expired -> "已过期"
                                            else -> "剩 ${r.daysLeft} 天"
                                        },
                                        fontSize = 10.sp,
                                        color = when {
                                            r.claimed -> Color(0xFF21A359)
                                            r.expired -> FaintText
                                            r.daysLeft <= 7 -> RedMain
                                            else -> SubText
                                        }
                                    )
                                    if (!r.claimed && !r.expired) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            Modifier
                                                .clip(CircleShape)
                                                .background(SoftRed)
                                                .clickable { store.markClaimed(t.id, r.code) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("已兑", fontSize = 11.sp, color = RedMain, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    "只统计 App 里记录的号码，不含没记的。\n彩票有风险，量力而行。",
                    fontSize = 10.5.sp,
                    color = FaintText,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun StatBlock(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 10.5.sp, color = FaintText)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun VDivider() {
    Box(Modifier.width(1.dp).height(28.dp).background(LineColor))
}

private fun dateText(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(millis))

/// 画一张账单海报并发出去
private fun sharePoster(ctx: Context, y: AppState.Yearly) {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val bg = Paint().apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            AColor.parseColor("#C62828"), AColor.parseColor("#67090D"),
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.WHITE }
    val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#CCFFFFFF") }
    val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

    white.typeface = bold
    white.textSize = 44f
    c.drawText("双色球", 80f, 130f, white)
    c.drawText("${y.year}", w - 220f, 130f, white)

    white.textSize = 86f
    c.drawText("我的年度战绩", 80f, 300f, white)

    dim.textSize = 34f
    c.drawText("投入", 80f, 470f, dim)
    c.drawText("中奖", 430f, 470f, dim)
    c.drawText(if (y.profit >= 0) "盈亏" else "亏损", 780f, 470f, dim)

    white.textSize = 64f
    c.drawText("${y.cost}", 80f, 560f, white)
    c.drawText("${y.won}", 430f, 560f, white)
    c.drawText(if (y.profit >= 0) "+${y.profit}" else "${y.profit}", 780f, 560f, white)

    dim.textSize = 30f
    c.drawText("元", 80f, 610f, dim)
    c.drawText("元", 430f, 610f, dim)
    c.drawText("元", 780f, 610f, dim)

    white.textSize = 36f
    c.drawText("${y.tickets} 注  ·  中奖 ${y.wins} 次", 80f, 760f, white)

    dim.textSize = 26f
    c.drawText("数据来自双色球 App 记录 · 彩票有风险，量力而行", 80f, h - 100f, dim)

    try {
        val file = File(ctx.cacheDir, "ssq_statement.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "分享账单图片"))
    } catch (e: Exception) {
        android.widget.Toast.makeText(ctx, "生成图片失败", android.widget.Toast.LENGTH_SHORT).show()
    }
}

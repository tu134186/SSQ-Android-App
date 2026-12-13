package com.tu.ssq.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tu.ssq.AppState
import androidx.compose.runtime.staticCompositionLocalOf

/** 全局外观状态：深色、字号缩放 */
object ThemeState {
    var dark by mutableStateOf(false)
    var fontScale by mutableStateOf(1f)
}

val Bg: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF14161A) else Color(0xFFF4F5F7)

val CardWhite: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF1E2127) else Color(0xFFFFFFFF)

val Ink: Color
    @Composable get() = if (ThemeState.dark) Color(0xFFEDEFF3) else Color(0xFF191C23)

val SubText: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF9AA2AE) else Color(0xFF787F8C)

val FaintText: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF6E7683) else Color(0xFFADB3BD)

val LineColor: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF2F343D) else Color(0xFFE6E9EE)

val SoftRed: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF3A2023) else Color(0xFFFEF0F0)

val SoftBlue: Color
    @Composable get() = if (ThemeState.dark) Color(0xFF1D2A42) else Color(0xFFEFF4FE)

// 品牌色：深浅色都用同一套
val RedMain = Color(0xFFD52D32)
val RedDark = Color(0xFF9E161D)
val RedLight = Color(0xFFEF5350)
val BlueMain = Color(0xFF1B69D9)
val BlueDark = Color(0xFF0E458C)
val BlueLight = Color(0xFF4796F5)
val GoldColor = Color(0xFFE0A326)

val LocalStore = staticCompositionLocalOf<AppState> { error("Store not provided") }

@Composable
fun SsqTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = RedMain,
            onPrimary = Color.White,
            background = Bg,
            onBackground = Ink,
            surface = CardWhite,
            onSurface = Ink
        ),
        content = content
    )
}

@Composable
fun Ball(n: Int, isBlue: Boolean, size: Dp = 38.dp) {
    val colors = if (isBlue) {
        listOf(BlueLight, BlueMain, BlueDark)
    } else {
        listOf(RedLight, RedMain, RedDark)
    }
    Box(
        modifier = Modifier
            .size(size)
            .shadow(
                elevation = size * 0.10f,
                shape = CircleShape,
                ambientColor = colors[1],
                spotColor = colors[1]
            )
            .background(Brush.linearGradient(colors), CircleShape)
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.30f), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = String.format("%02d", n),
            color = Color.White,
            fontSize = (size.value * 0.40f).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun BallsRow(reds: List<Int>, blue: Int, maxSize: Dp = 44.dp) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val spacing = 6.dp
        val byWidth = (maxWidth - spacing * 6) / 7
        val size = if (byWidth < maxSize) byWidth else maxSize
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                spacing,
                Alignment.CenterHorizontally
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            reds.forEach { Ball(it, false, size) }
            Ball(blue, true, size)
        }
    }
}

@Composable
fun SsqCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, LineColor, RoundedCornerShape(18.dp)),
        content = content
    )
}

fun moneyText(v: Long): String = when {
    v <= 0L -> "--"
    v >= 100_000_000L -> String.format("%.2f 亿", v / 100_000_000.0)
    v >= 10_000L -> String.format("%.1f 万", v / 10_000.0)
    else -> "$v 元"
}

fun issueText(code: String): String =
    if (code.length >= 7) "${code.take(4)} 年第 ${code.drop(4)} 期" else "第 $code 期"

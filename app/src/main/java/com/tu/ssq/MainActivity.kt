package com.tu.ssq

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import android.app.Activity
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tu.ssq.ui.Bg
import com.tu.ssq.ui.CardWhite
import com.tu.ssq.ui.FaintText
import com.tu.ssq.ui.GoldColor
import com.tu.ssq.ui.Ink
import com.tu.ssq.ui.LineColor
import com.tu.ssq.ui.LocalStore
import com.tu.ssq.ui.RedMain
import com.tu.ssq.ui.SoftRed
import com.tu.ssq.ui.SsqTheme
import com.tu.ssq.ui.SubText
import com.tu.ssq.ui.ThemeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingTab by androidx.compose.runtime.mutableStateOf<Int?>(null)

    /**
     * 锁定字体缩放：系统把字体调大时，App 布局会被撑变形（格子变竖长条），
     * 这里统一按 1.0 渲染，保证任何手机、任何系统字体设置下比例一致。
     */
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = 1f
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingTab = intent?.getStringExtra("ssq_tab")?.toIntOrNull()
        setContent {
            SsqTheme {
                val tab = pendingTab
                SsqApp(startTab = tab)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTab = intent.getStringExtra("ssq_tab")?.toIntOrNull()
    }
}

@Composable
fun SsqApp(startTab: Int? = null) {
    val context = LocalContext.current.applicationContext
    val activityContext = LocalContext.current
    val store = remember { AppState(context) }
    val prefs = remember { context.getSharedPreferences("ssq_prefs", android.content.Context.MODE_PRIVATE) }

    // 快捷菜单跳转
    LaunchedEffect(startTab) {
        if (startTab != null && startTab in 0..3) store.tab = startTab
    }

    // 应用锁
    var locked by remember { mutableStateOf(store.prefBool("app_lock")) }
    val unlockLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { locked = false }

    fun requestUnlock() {
        val km = activityContext.getSystemService(android.content.Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        val i = km?.createConfirmDeviceCredentialIntent("解锁双色球", "验证后查看开奖和我的号码")
        if (i != null) {
            try {
                unlockLauncher.launch(i)
            } catch (e: Exception) {
                locked = false
            }
        } else {
            locked = false
        }
    }
    LaunchedEffect(Unit) {
        if (locked) requestUnlock()
    }

    LaunchedEffect(Unit) {
        ThemeState.dark = prefs.getBoolean("dark", false)
        ThemeState.fontScale = prefs.getFloat("font_scale", 1f)
        Notifier.ensureChannel(context)
        Notifier.syncDrawReminder(context, prefs.getBoolean("notify_draw", false))
        store.refresh(silent = true)
        while (true) {
            delay(180_000L)
            store.refresh(silent = true)
        }
    }

    val baseDensity = LocalDensity.current
    val userScale = ThemeState.fontScale
    val dark = ThemeState.dark
    val view = LocalView.current
    SideEffect {
        if (!view.isInEditMode && view.context is Activity) {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.parseColor(if (dark) "#14161A" else "#F4F5F7")
            window.navigationBarColor = android.graphics.Color.parseColor(if (dark) "#1A1D22" else "#FFFFFF")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(
        LocalStore provides store,
        LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * userScale)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Bg)
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .widthIn(max = 540.dp)
                            .fillMaxWidth()
                    ) {
                        // 四个页面常驻，只移出屏幕/透明，切换时保留滚动位置
                        Box(
                            Modifier
                                .fillMaxSize()
                                .offset(x = if (store.tab == 0) 0.dp else 3000.dp)
                                .alpha(if (store.tab == 0) 1f else 0f)
                        ) { LatestScreen() }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .offset(x = if (store.tab == 1) 0.dp else 3000.dp)
                                .alpha(if (store.tab == 1) 1f else 0f)
                        ) { HistoryScreen() }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .offset(x = if (store.tab == 2) 0.dp else 3000.dp)
                                .alpha(if (store.tab == 2) 1f else 0f)
                        ) { TicketsScreen() }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .offset(x = if (store.tab == 3) 0.dp else 3000.dp)
                                .alpha(if (store.tab == 3) 1f else 0f)
                        ) { StatsScreen() }
                    }
                }
                BottomBar()
            }
            ToastHost()

            if (locked) {
                LockScreen { requestUnlock() }
            }

            val winEvent = store.winEvent
            if (winEvent != null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { store.winEvent = null },
                    title = { Text("你的号码中奖了", fontWeight = FontWeight.Bold) },
                    text = {
                        Text("第 ${winEvent.code} 期：${winEvent.count} 注中奖，固定奖金共 ${winEvent.money} 元")
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            store.tab = 2
                            store.winEvent = null
                        }) { Text("看看是哪几注", color = RedMain) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { store.winEvent = null }) { Text("知道了") }
                    }
                )
            }
        }
    }
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🔒", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text("双色球已锁定", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text("验证后查看开奖和我的号码", fontSize = 12.5.sp, color = SubText)
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .clip(CircleShape)
                .background(RedMain)
                .clickable(onClick = onUnlock)
                .padding(horizontal = 30.dp, vertical = 12.dp)
        ) {
            Text("验证解锁", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun BoxScope.ToastHost() {
    val store = LocalStore.current
    val text = store.toast
    LaunchedEffect(text) {
        if (text != null) {
            delay(1800)
            if (store.toast == text) store.toast = null
        }
    }
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter)
    ) {
        Text(
            text ?: "",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .padding(top = 16.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.85f))
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

private data class TabItem(val index: Int, val name: String, val icon: ImageVector)

@Composable
private fun BottomBar() {
    val store = LocalStore.current
    val items = listOf(
        TabItem(0, "开奖", Icons.Filled.Home),
        TabItem(1, "历史", Icons.Filled.DateRange),
        TabItem(2, "我的号码", Icons.Filled.Star),
        TabItem(3, "统计", Icons.Filled.Info)
    )
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardWhite)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(LineColor)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = store.tab == item.index
                val tint = if (selected) RedMain else FaintText
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clickable { store.tab = item.index },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(item.icon, contentDescription = item.name, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.name,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun PageHeader(title: String, subtitle: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1)
            Text(subtitle, fontSize = 11.5.sp, color = SubText, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        trailing?.invoke()
    }
}

@Composable
fun RefreshButton() {
    val store = LocalStore.current
    val scope = rememberCoroutineScope()
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "angle"
    )
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CardWhite)
            .border(1.dp, LineColor, CircleShape)
            .clickable(enabled = !store.loading) { scope.launch { store.refresh() } },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Refresh,
            contentDescription = "刷新",
            tint = RedMain,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (store.loading) angle else 0f)
        )
    }
}

@Composable
fun ErrorBar(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFEF6E7))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("!", color = Color(0xFFA6620D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(text, fontSize = 12.5.sp, color = Color(0xFFA6620D), fontWeight = FontWeight.Medium)
    }
}

@Composable
fun FooterNote() {
    val store = LocalStore.current
    val ts = store.lastUpdated
    val minutesAgo = ts?.let { ((System.currentTimeMillis() - it) / 60000).toInt() }
    val stale = (minutesAgo ?: 0) >= 30
    val updated = if (ts == null) {
        "还没有更新过"
    } else {
        val sec = ((System.currentTimeMillis() - ts) / 1000).toInt()
        when {
            sec < 60 -> "刚刚更新"
            sec < 3600 -> "${sec / 60} 分钟前更新"
            sec < 86400 -> "${sec / 3600} 小时前更新"
            else -> java.text.SimpleDateFormat("M月d日 HH:mm", java.util.Locale.CHINA).format(java.util.Date(ts)) + " 更新"
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("数据来源：中国福利彩票发行管理中心", fontSize = 11.sp, color = FaintText)
        Text(if (stale) "$updated，下拉刷新" else updated, fontSize = 11.sp, color = if (stale) GoldColor else FaintText)
    }
}

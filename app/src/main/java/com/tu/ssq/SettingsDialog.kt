package com.tu.ssq

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tu.ssq.ui.*

@Composable
fun SettingsDialog(onDismiss: () -> Unit) {
    val store = LocalStore.current
    val ctx = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var dark by remember { mutableStateOf(ThemeState.dark) }
    var fontScale by remember { mutableStateOf(ThemeState.fontScale) }
    var notifyDraw by remember { mutableStateOf(store.prefBool("notify_draw")) }
    var notifyWin by remember { mutableStateOf(store.prefBool("notify_win")) }
    var aiKey by remember { mutableStateOf(store.prefString("ai_key")) }
    var aiModel by remember { mutableStateOf(store.prefString("ai_model", "deepseek-chat")) }
    var importOpen by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var appLock by remember { mutableStateOf(store.prefBool("app_lock")) }
    var notifyHoliday by remember { mutableStateOf(store.prefBool("notify_holiday")) }
    var showStatement by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            store.toast = "没有通知权限，去系统设置里打开"
        }
    }

    fun askPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.hasPermission(ctx)) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Bg)
        ) {
            // 顶栏
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("设置", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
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
                // 提醒
                SettingsCard("提醒") {
                    ToggleRow(
                        "开奖提醒",
                        "每周二、四、日 21:20 提醒你去看号码",
                        notifyDraw
                    ) { on ->
                        notifyDraw = on
                        store.setPrefBool("notify_draw", on)
                        if (on) askPermissionIfNeeded()
                        Notifier.syncDrawReminder(ctx, on)
                    }
                    RowDivider()
                    ToggleRow(
                        "中奖提醒",
                        "记的号码中奖了才提醒，平时不打扰",
                        notifyWin
                    ) { on ->
                        notifyWin = on
                        store.setPrefBool("notify_win", on)
                        if (on) askPermissionIfNeeded()
                    }
                }

                // 外观
                SettingsCard("外观") {
                    ToggleRow("深色模式", "晚上看不刺眼", dark) { on ->
                        dark = on
                        ThemeState.dark = on
                        store.setPrefBool("dark", on)
                    }
                    RowDivider()
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("字号", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("小" to 0.9f, "标准" to 1f, "大" to 1.12f).forEach { (label, v) ->
                                val sel = kotlin.math.abs(fontScale - v) < 0.01f
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) RedMain else Bg)
                                        .clickable {
                                            fontScale = v
                                            ThemeState.fontScale = v
                                            store.setPrefFloat("font_scale", v)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else SubText)
                                }
                            }
                        }
                    }
                }

                // 安全
                SettingsCard("安全") {
                    ToggleRow("应用锁", "打开 App 需要验证指纹或锁屏密码", appLock) { on ->
                        appLock = on
                        store.setPrefBool("app_lock", on)
                    }
                }

                // 号码
                SettingsCard("我的号码") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionButton("复制号码") {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("双色球号码", store.exportText()))
                            store.toast = if (store.tickets.isEmpty()) "还没有号码" else "已复制，可粘贴发给朋友"
                        }
                        ActionButton("粘贴导入") { importOpen = true }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SoftRed)
                            .clickable { showStatement = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("年度账单 / 中奖记录", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedMain)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // 附近
                SettingsCard("附近") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(SoftRed)
                                .clickable {
                                    try {
                                        val i = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("geo:0,0?q=福利彩票")
                                        )
                                        ctx.startActivity(i)
                                    } catch (e: Exception) {
                                        store.toast = "没有找到地图应用"
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("找附近福利彩票店", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedMain)
                        }
                    }
                }

                // AI
                SettingsCard("DeepSeek AI 选号") {
                    Text(
                        "填你自己的 DeepSeek API Key，App 会按最近 50 期的热度、遗漏、奇偶比例问 AI 要一注参考号码。\nKey 只存在你手机本地，不会写进安装包。",
                        fontSize = 11.5.sp,
                        color = SubText,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = aiKey,
                        onValueChange = { aiKey = it },
                        label = { Text("API Key（sk-...）", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModelChip("对话版", "deepseek-chat", aiModel) { aiModel = it }
                        ModelChip("推理版", "deepseek-reasoner", aiModel) { aiModel = it }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (aiKey.trim().isEmpty()) FaintText else RedMain)
                            .clickable {
                                store.setAIKey(aiKey.trim())
                                store.setPrefString("ai_model", aiModel)
                                store.toast = if (aiKey.trim().isEmpty()) "Key 已清空" else "Key 已保存"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("保存 Key", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "去 DeepSeek 开放平台申请 Key ›",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BlueMain,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { uriHandler.openUri("https://platform.deepseek.com/api_keys") }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "提醒：彩票是独立随机事件，AI 号码只是参考玩法，不能预测结果。",
                        fontSize = 10.5.sp,
                        color = FaintText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                // 关于
                SettingsCard("关于") {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("双色球 ${BuildConfig.VERSION_NAME}（build ${BuildConfig.VERSION_CODE}）", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "开奖数据来自中国福利彩票发行管理中心。本 App 不是官方应用，只做查询和记录，中奖金额以彩票中心为准。",
                            fontSize = 11.sp,
                            color = SubText,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }

    if (showStatement) {
        StatementDialog { showStatement = false }
    }

    if (importOpen) {
        Dialog(onDismissRequest = { importOpen = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardWhite)
                    .padding(16.dp)
            ) {
                Text("导入号码", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text("把导出的文本粘进来，每行一注，例如：\n01,02,03,04,05,06|08|x2", fontSize = 11.sp, color = SubText, lineHeight = 16.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Bg)
                            .clickable {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                importText = cm.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("粘贴", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SubText)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(RedMain)
                            .clickable {
                                store.importText(importText)
                                importOpen = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("导入", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardWhite)
            .border(1.dp, LineColor, RoundedCornerShape(16.dp))
    ) {
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            modifier = Modifier.padding(start = 16.dp, top = 13.dp, bottom = 6.dp)
        )
        content()
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(subtitle, fontSize = 11.sp, color = SubText, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RedMain)
        )
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(LineColor)
    )
}

@Composable
private fun RowScope.ActionButton(title: String, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(SoftRed)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedMain)
    }
}

@Composable
private fun ModelChip(label: String, id: String, selectedId: String, onSelect: (String) -> Unit) {
    val sel = selectedId == id
    Box(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (sel) RedMain else Bg)
            .clickable { onSelect(id) }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else SubText)
    }
}

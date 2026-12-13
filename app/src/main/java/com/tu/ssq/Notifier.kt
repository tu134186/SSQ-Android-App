package com.tu.ssq

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

object Notifier {
    const val CHANNEL_ID = "ssq_default"
    private const val ID_WIN = 1001
    private const val ID_DRAW = 1002

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "开奖与中奖提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                ch.description = "开奖提醒、中奖提醒"
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun hasPermission(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    private fun show(ctx: Context, id: Int, title: String, text: String) {
        ensureChannel(ctx)
        if (!hasPermission(ctx)) return
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: SecurityException) {
            // 没权限就算了
        }
    }

    fun notifyWin(ctx: Context, code: String, count: Int, money: Int, best: String) {
        val parts = ArrayList<String>()
        parts.add("$count 注中奖")
        if (best.isNotEmpty()) parts.add("最高$best")
        if (money > 0) parts.add("固定奖金约 $money 元")
        show(ctx, ID_WIN, "第 $code 期：你的号码中奖了", parts.joinToString("，") + "。点开看看。")
    }

    // ---- 开奖提醒（每周二、四、日 21:20） ----

    private fun drawPending(ctx: Context, req: Int): PendingIntent {
        val intent = Intent(ctx, DrawAlarmReceiver::class.java).apply {
            putExtra("req", req)
        }
        return PendingIntent.getBroadcast(
            ctx, req, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTime(day: DayOfWeek, zone: ZoneId): Long {
        val now = ZonedDateTime.now(zone)
        var t = now.withHour(21).withMinute(20).withSecond(0).withNano(0)
        if (t.isBefore(now)) t = t.plusDays(1)
        while (t.dayOfWeek != day) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }

    fun syncDrawReminder(ctx: Context, enabled: Boolean) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zone = ZoneId.of("Asia/Shanghai")
        val days = listOf(DayOfWeek.SUNDAY to 1, DayOfWeek.TUESDAY to 2, DayOfWeek.THURSDAY to 3)
        days.forEach { (day, req) ->
            val pi = drawPending(ctx, req)
            am.cancel(pi)
            if (enabled) {
                try {
                    am.setInexactRepeating(
                        AlarmManager.RTC_WAKEUP,
                        nextTime(day, zone),
                        AlarmManager.INTERVAL_DAY * 7,
                        pi
                    )
                } catch (e: Exception) {
                    // 忽略
                }
            }
        }
    }

    /** 春节休市前一天 20:00 提醒 */
    fun syncHolidayReminder(ctx: Context, enabled: Boolean) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            ctx, 9, Intent(ctx, HolidayReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
        if (!enabled) return
        val start = Holiday.nextBreakStart() ?: return
        val fire = start - 24L * 3600 * 1000 + 20L * 3600 * 1000
        if (fire <= System.currentTimeMillis()) return
        try {
            am.set(AlarmManager.RTC_WAKEUP, fire, pi)
        } catch (e: Exception) {
        }
    }

    fun notifyHoliday(ctx: Context, start: Long) {
        show(ctx, 1003, "明天起春节休市", "双色球 ${Holiday.text(start)} 开始休市，正月初九开市。")
    }

    fun notifyDrawTime(ctx: Context) {
        show(ctx, ID_DRAW, "今晚双色球开奖", "21:15 开奖，21:20 后打开就能看到号码。")
    }
}

class DrawAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("ssq_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("notify_draw", false)) {
            Notifier.notifyDrawTime(context)
        }
    }
}

class HolidayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("ssq_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("notify_holiday", false)) {
            Holiday.nextBreakStart()?.let { Notifier.notifyHoliday(context, it) }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("ssq_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("notify_draw", false)) {
            Notifier.syncDrawReminder(context, true)
        }
        if (prefs.getBoolean("notify_holiday", false)) {
            Notifier.syncHolidayReminder(context, true)
        }
    }
}

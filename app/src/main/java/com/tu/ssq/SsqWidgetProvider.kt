package com.tu.ssq

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class SsqWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            val cached = Api.drawsFromJson(prefs(context).getString("data", "[]") ?: "[]")
            appWidgetManager.updateAppWidget(id, build(context, cached.firstOrNull()))
            refresh(context, id)
        }
    }

    private fun refresh(context: Context, id: Int) {
        Thread {
            try {
                val list = Api.fetch(3)
                prefs(context).edit().putString("data", Api.drawsToJson(list)).apply()
                val manager = AppWidgetManager.getInstance(context)
                manager.updateAppWidget(id, build(context, list.firstOrNull()))
            } catch (e: Exception) {
                // 网络失败就保持缓存
            }
        }.start()
    }

    companion object {
        fun prefs(context: Context) =
            context.getSharedPreferences("ssq_widget", Context.MODE_PRIVATE)

        fun build(ctx: Context, d: Draw?): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_ssq)
            val ballIds = intArrayOf(
                R.id.ball1, R.id.ball2, R.id.ball3, R.id.ball4,
                R.id.ball5, R.id.ball6, R.id.ball7
            )
            v.setOnClickPendingIntent(R.id.widget_root, openIntent(ctx))

            if (d == null) {
                v.setTextViewText(R.id.widget_title, "双色球")
                v.setTextViewText(R.id.widget_date, "")
                v.setTextViewText(R.id.widget_countdown, "还没有数据，打开 App 刷新一下")
                return v
            }

            v.setTextViewText(R.id.widget_title, "第 ${d.code} 期")
            v.setTextViewText(R.id.widget_date, d.shortDateLine)

            d.reds.take(6).forEachIndexed { i, n ->
                v.setTextViewText(ballIds[i], String.format("%02d", n))
                v.setInt(ballIds[i], "setBackgroundResource", R.drawable.bg_ball_red)
            }
            v.setTextViewText(ballIds[6], String.format("%02d", d.blueNum))
            v.setInt(ballIds[6], "setBackgroundResource", R.drawable.bg_ball_blue)

            v.setTextViewText(R.id.widget_countdown, countdownText())
            return v
        }

        fun countdownText(): String {
            val zone = ZoneId.of("Asia/Shanghai")
            val now = ZonedDateTime.now(zone)
            val next = Schedule.nextDraw(now)
            val secs = Duration.between(now, next).seconds.coerceAtLeast(0)
            val days = secs / 86400
            val h = (secs % 86400) / 3600
            val m = (secs % 3600) / 60
            return if (days > 0) "距下期开奖 $days 天 $h 小时"
            else String.format("距下期开奖 %02d:%02d", h, m)
        }

        fun openIntent(ctx: Context): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

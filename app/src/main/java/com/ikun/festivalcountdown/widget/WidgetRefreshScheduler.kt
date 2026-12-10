package com.ikun.festivalcountdown.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * 小组件本机刷新闹钟——完全在本机，不联网。
 * 每天 0 点过后刷新一次（天数减一），外加每 30 分钟自我续约刷新一次
 * （天数、秒表对时都不用打开 APP；秒表本身在桌面每秒自己走）。
 * 即使手机断网、没挂 VPN，闹钟照样响，天数照样减。
 */
object WidgetRefreshScheduler {

    private const val REQUEST_DAILY = 0
    private const val REQUEST_PERIODIC = 1
    private const val PERIODIC_INTERVAL_MILLIS = 30L * 60L * 1000L // 30 分钟

    fun scheduleDaily(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CountdownWidgetProvider::class.java).apply {
            action = CountdownWidgetProvider.ACTION_WIDGET_REFRESH
        }
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_DAILY, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, next.timeInMillis, pending,
            )
        } catch (e: SecurityException) {
            // 用户没给精确闹钟权限：退回普通闹钟，仍可每天更新
            alarmManager.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        }
    }

    /**
     * 每 30 分钟刷新一次小组件：触发后由 provider 再定下一个 30 分钟，自我续约。
     * 精确闹钟没授权时退回普通闹钟，到点可能晚几分钟——秒表本身不受影响（它在桌面自己走），
     * 天数最晚由每天 0:05 的闹钟兜底。
     */
    fun schedulePeriodic(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CountdownWidgetProvider::class.java).apply {
            action = CountdownWidgetProvider.ACTION_WIDGET_TICK
        }
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_PERIODIC, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = System.currentTimeMillis() + PERIODIC_INTERVAL_MILLIS
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, next, pending,
            )
        } catch (e: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, next, pending)
        }
    }
}

package com.ikun.festivalcountdown.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ikun.festivalcountdown.MainActivity
import java.util.Calendar

/**
 * 小组件本机刷新闹钟——完全在本机，不联网。
 * 每天午夜刚过（0:00:30）刷新一次（天数减一、秒表重新对时），外加每 30 分钟自我续约刷新一次
 * （天数、秒表对时都不用打开 APP；秒表本身在桌面每秒自己走）。
 * 即使手机断网、没挂 VPN，闹钟照样响，天数照样减。
 *
 * 注意：秒表（Chronometer）过了 0 点不会停，会一直走成负数，所以午夜这次刷新必须准时。
 * 精确闹钟靠清单里的 USE_EXACT_ALARM 自动授予；万一还是被系统拒绝，
 * 午夜刷新退回 setAlarmClock（系统闹钟通道，保证准时，代价是状态栏多一个闹钟图标）。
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
        // 午夜刚过 30 秒就刷新：留一点余量保证日期已经翻过去，
        // 又不让秒表在负数区停留太久（v1.2.4 是 0:05，还被系统拖延到 1 点多）。
        val next = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 30)
            set(Calendar.MILLISECOND, 0)
        }
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, next.timeInMillis, pending,
            )
        } catch (e: SecurityException) {
            // 精确闹钟被拒：走系统闹钟通道，保证午夜准时刷新，秒表不走负数
            val showIntent = PendingIntent.getActivity(
                context, REQUEST_DAILY,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(next.timeInMillis, showIntent), pending,
            )
        }
    }

    /**
     * 每 30 分钟刷新一次小组件：触发后由 provider 再定下一个 30 分钟，自我续约。
     * 精确闹钟被拒时退回普通闹钟，到点可能晚几分钟——秒表本身不受影响（它在桌面自己走），
     * 天数最晚由每天 0:00:30 的闹钟兜底。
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

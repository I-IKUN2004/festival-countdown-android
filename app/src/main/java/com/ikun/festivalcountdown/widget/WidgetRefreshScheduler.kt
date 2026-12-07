package com.ikun.festivalcountdown.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * 每天 0 点过后刷新小组件——完全在本机，不联网。
 * 用 AlarmManager 在手机上定一个闹钟：下一次凌晨 0:05 触发，
 * 触发后由 CountdownWidgetProvider 重新算一遍倒计时并安排下一天。
 * 即使手机断网、没挂 VPN，闹钟照样响，天数照样减。
 */
object WidgetRefreshScheduler {

    fun scheduleDaily(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CountdownWidgetProvider::class.java).apply {
            action = CountdownWidgetProvider.ACTION_WIDGET_REFRESH
        }
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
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
}

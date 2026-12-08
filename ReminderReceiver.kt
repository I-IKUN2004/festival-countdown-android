package com.ikun.festivalcountdown

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.reminderText
import com.ikun.festivalcountdown.data.upcomingFestivals
import java.time.LocalDate
import java.time.ZoneId

/**
 * 提前提醒：只提前 3 天和 1 天，没有 7 天。
 * 全部是本地通知：App 打开 / 开机时，用 AlarmManager 在本机
 * 定好每条提醒的闹钟，到点由本机弹出通知，不联网、不靠服务器。
 */
class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "festival_reminders"
        const val EXTRA_NAME = "name"
        const val EXTRA_DAYS_BEFORE = "days_before"
        const val EXTRA_TEXT = "text"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID, "节日提醒", NotificationManager.IMPORTANCE_DEFAULT,
                    ).apply { description = "节日提前 3 天和 1 天的提醒" },
                )
            }
        }

        /** 为接下来 4 天内到期的每个节日 / 自定义倒计时安排 3 天和 1 天提醒。 */
        fun scheduleAll(context: Context) {
            val store = Store(context)
            val today = LocalDate.now()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

            data class Target(val name: String, val date: LocalDate, val key: String)
            val targets = mutableListOf<Target>()
            for (u in upcomingFestivals(today)) {
                targets += Target(u.festival.name, u.date, u.festival.key)
            }
            for (c in store.loadCustoms()) {
                if (!c.isPast(today)) targets += Target(c.name, c.nextDate(today), "custom-${c.id}")
            }

            for (t in targets) {
                for (daysBefore in listOf(3, 1)) {
                    if (!store.reminderEnabled(daysBefore)) continue
                    val fireDate = t.date.minusDays(daysBefore.toLong())
                    if (fireDate.isBefore(today)) continue
                    val fireMillis = fireDate.atTime(9, 0)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val intent = Intent(context, ReminderReceiver::class.java).apply {
                        putExtra(EXTRA_NAME, t.name)
                        putExtra(EXTRA_DAYS_BEFORE, daysBefore)
                        putExtra(EXTRA_TEXT, reminderText(t.name, daysBefore))
                    }
                    val requestCode = (t.key.hashCode() * 10 + daysBefore)
                    val pending = PendingIntent.getBroadcast(
                        context, requestCode, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    try {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fireMillis, pending)
                    } catch (e: SecurityException) {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, fireMillis, pending)
                    }
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_NAME) ?: return
        val text = intent.getStringExtra(EXTRA_TEXT) ?: return
        val daysBefore = intent.getIntExtra(EXTRA_DAYS_BEFORE, 3)
        ensureChannel(context)
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // 用系统自带的 Notification.Builder（API 26+ 支持通知渠道），
        // 不依赖 AndroidX，这样非界面代码只用 android.jar 就能编译。
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(name)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(name.hashCode() * 10 + daysBefore, notification)
    }
}

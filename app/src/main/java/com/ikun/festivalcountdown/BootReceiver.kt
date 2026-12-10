package com.ikun.festivalcountdown

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ikun.festivalcountdown.widget.CountdownWidgetProvider
import com.ikun.festivalcountdown.widget.WidgetRefreshScheduler

/**
 * 开机 / 改时间 / 改时区后，重新安排每天 0 点的小组件刷新
 * 和提前 3 天 / 1 天的本地提醒。全部在本机完成，不联网。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetRefreshScheduler.scheduleDaily(context)
        WidgetRefreshScheduler.schedulePeriodic(context)
        ReminderReceiver.scheduleAll(context)
        CountdownWidgetProvider.refreshAll(context)
    }
}

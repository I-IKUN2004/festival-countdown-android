package com.ikun.festivalcountdown.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.ikun.festivalcountdown.MainActivity
import com.ikun.festivalcountdown.R
import com.ikun.festivalcountdown.data.FestivalTheme
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.themeFor
import com.ikun.festivalcountdown.data.upcomingFestivals
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * 桌面小组件。关键设计——本地更新，不联网：
 *
 * 1. 每次更新时，倒计时是在手机本机算出来的：
 *    今天 = LocalDate.now()（手机自己的时间），
 *    剩余天数 = ChronoUnit.DAYS.between(今天, 节日日期)。
 *    没有服务器、没有快照、没有 VPN，断网也一样算。
 * 2. 更新时机全部由本机触发，不靠服务器推送：
 *    - 每天 0 点过后由 AlarmManager 在本机触发
 *      （WidgetRefreshScheduler，见 widget/WidgetRefreshScheduler.kt）；
 *    - 系统日期 / 时区改变、开机、用户在 App 里改了置顶或倒计时，
 *      都会立刻在本机刷新一次。
 * 3. updatePeriodMillis 设为 0：不依赖系统每 30 分钟的轮询，
 *    而是由上面第 2 条的本机闹钟精确在午夜更新，避免跨天后
 *    天数还停在昨天。
 */
class CountdownWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_REFRESH =
            "com.ikun.festivalcountdown.ACTION_WIDGET_REFRESH"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(
                android.content.ComponentName(context, CountdownWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) updateWidgets(context, mgr, ids)
        }

        fun updateWidgets(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val today = LocalDate.now()
            val store = Store(context)
            val pins = store.loadPins()

            data class Row(val name: String, val date: LocalDate, val theme: FestivalTheme, val key: String)

            val rows = mutableListOf<Row>()
            for (u in upcomingFestivals(today)) {
                rows += Row(u.festival.name, u.date, u.festival.theme, u.festival.key)
            }
            for (c in store.loadCustoms()) {
                val d = c.nextDate(today)
                if (!c.isPast(today)) rows += Row(c.name, d, themeFor(c.name), "custom-${c.id}")
            }
            rows.sortBy { it.date }
            if (rows.isEmpty()) return

            // 主角：有置顶就用最早的置顶，否则用最近的节日
            val hero = rows.firstOrNull { it.key in pins } ?: rows.first()
            val pinnedRows = rows.filter { it.key in pins && it.key != hero.key }
            val listRows = (pinnedRows + rows.filter { it.key != hero.key })
                .distinctBy { it.key }.take(3)

            val fmt = DateTimeFormatter.ofPattern("yyyy年M月d日")
            val days = ChronoUnit.DAYS.between(today, hero.date)

            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown)
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(hero.theme.bg))
                views.setTextViewText(R.id.widget_title, "下一个节日")
                views.setTextViewText(R.id.widget_name, hero.theme.emoji + " " + hero.name)
                views.setTextColor(R.id.widget_name, Color.parseColor(hero.theme.accent))
                views.setTextViewText(R.id.widget_days, days.toString())
                views.setTextColor(R.id.widget_days, Color.parseColor(hero.theme.accent))
                views.setTextViewText(
                    R.id.widget_date,
                    hero.date.format(fmt) + if (days == 0L) " · 就是今天" else if (days == 1L) " · 明天" else "",
                )
                views.setTextViewText(R.id.widget_elements, hero.theme.elements)
                val rowIds = listOf(R.id.widget_row1, R.id.widget_row2, R.id.widget_row3)
                for (i in rowIds.indices) {
                    val r = listRows.getOrNull(i)
                    views.setTextViewText(
                        rowIds[i],
                        if (r == null) "" else {
                            val d = ChronoUnit.DAYS.between(today, r.date)
                            val pin = if (r.key in pins) "📌 " else ""
                            "$pin${r.name} · ${r.date.format(fmt)} · ${d}天后"
                        },
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                mgr.updateAppWidget(id, views)
            }
        }
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, mgr, ids)
        WidgetRefreshScheduler.scheduleDaily(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_REFRESH -> {
                refreshAll(context)
                WidgetRefreshScheduler.scheduleDaily(context)
            }
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> refreshAll(context)
        }
    }

    override fun onEnabled(context: Context) {
        WidgetRefreshScheduler.scheduleDaily(context)
    }
}

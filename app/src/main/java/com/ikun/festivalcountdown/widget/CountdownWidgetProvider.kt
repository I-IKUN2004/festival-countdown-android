package com.ikun.festivalcountdown.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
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

/** 每个桌面实例都可以独立选择样式和目标节日。所有天数仍由手机本机计算。 */
class CountdownWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_WIDGET_REFRESH = "com.ikun.festivalcountdown.ACTION_WIDGET_REFRESH"
        private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日")

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, appWidgetId: Int) {
            updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val today = LocalDate.now()
            val config = WidgetConfigStore.load(context, appWidgetId)
            val store = Store(context)
            val pins = store.loadPins()

            data class Row(
                val key: String,
                val name: String,
                val date: LocalDate,
                val theme: FestivalTheme,
                val category: String,
            )

            val rows = mutableListOf<Row>()
            upcomingFestivals(today).forEach { upcoming ->
                rows += Row(
                    key = upcoming.festival.key,
                    name = upcoming.festival.name,
                    date = upcoming.date,
                    theme = upcoming.festival.theme,
                    category = upcoming.festival.category.label,
                )
            }
            store.loadCustoms().forEach { custom ->
                val date = custom.nextDate(today)
                if (!custom.isPast(today)) {
                    rows += Row("custom-${custom.id}", custom.name, date, themeFor(custom.name), "自定义")
                }
            }
            rows.sortBy { it.date }

            val selected = rows.firstOrNull { it.key == config.targetKey }
            val hero = when (config.style) {
                STYLE_SPECIFIC -> selected ?: rows.firstOrNull()
                else -> rows.firstOrNull { it.key in pins } ?: rows.firstOrNull()
            }

            val openApp = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            if (config.style == STYLE_LIST) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_list)
                val firstTheme = hero?.theme ?: themeFor("节日")
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(firstTheme.bg))
                views.setTextColor(R.id.widget_title, Color.parseColor(firstTheme.accent))
                val list = (rows.filter { it.key in pins } + rows.filter { it.key !in pins })
                    .distinctBy { it.key }.take(4)
                val rowIds = listOf(R.id.widget_row1, R.id.widget_row2, R.id.widget_row3, R.id.widget_row4)
                rowIds.forEachIndexed { index, viewId ->
                    val row = list.getOrNull(index)
                    val text = row?.let {
                        val days = ChronoUnit.DAYS.between(today, it.date)
                        "${it.name} · ${if (days == 0L) "今天" else "${days}天后"}"
                    } ?: ""
                    views.setTextViewText(viewId, text)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            if (config.style == STYLE_COMPACT) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_compact)
                if (hero == null) {
                    views.setTextViewText(R.id.widget_title, "节日倒计时")
                    views.setTextViewText(R.id.widget_name, "暂无倒计时")
                    views.setTextViewText(R.id.widget_days, "—")
                    views.setTextViewText(R.id.widget_date, "添加一个节日或纪念日")
                } else {
                    val days = ChronoUnit.DAYS.between(today, hero.date)
                    views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(hero.theme.bg))
                    views.setTextColor(R.id.widget_name, Color.parseColor(hero.theme.accent))
                    views.setTextColor(R.id.widget_days, Color.parseColor(hero.theme.accent))
                    views.setTextViewText(
                        R.id.widget_title,
                        "下一个节日",
                    )
                    views.setTextViewText(R.id.widget_name, hero.name)
                    views.setTextViewText(R.id.widget_days, days.toString())
                    views.setTextViewText(
                        R.id.widget_date,
                        hero.date.format(DATE_FMT) + when (days) {
                            0L -> " · 就是今天"
                            1L -> " · 明天"
                            else -> ""
                        },
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            if (hero == null) {
                views.setTextViewText(R.id.widget_title, "节日倒计时")
                views.setTextViewText(R.id.widget_name, "暂无倒计时")
                views.setTextViewText(R.id.widget_days, "—")
                views.setTextViewText(R.id.widget_date, "添加一个节日或纪念日")
                views.setTextViewText(R.id.widget_elements, "")
                views.setTextViewText(R.id.widget_badge, "")
            } else {
                val days = ChronoUnit.DAYS.between(today, hero.date)
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(hero.theme.bg))
                views.setTextViewText(
                    R.id.widget_title,
                    if (config.style == STYLE_SPECIFIC) "指定倒计时 · ${hero.category}" else if (hero.key in pins) "置顶倒计时 · ${hero.category}" else "下一个节日 · ${hero.category}",
                )
                views.setTextViewText(
                    R.id.widget_badge,
                    when (days) {
                        0L -> "就是今天"
                        1L -> "明天"
                        else -> "还有 $days 天"
                    },
                )
                views.setInt(R.id.widget_badge, "setBackgroundColor", Color.parseColor(hero.theme.accent))
                views.setTextViewText(R.id.widget_name, hero.name)
                views.setTextColor(R.id.widget_name, Color.parseColor(hero.theme.accent))
                views.setTextViewText(R.id.widget_days, days.toString())
                views.setTextColor(R.id.widget_days, Color.parseColor(hero.theme.accent))
                views.setTextViewText(
                    R.id.widget_date,
                    hero.date.format(DATE_FMT) + when (days) {
                        0L -> " · 就是今天"
                        1L -> " · 明天"
                        else -> ""
                    },
                )
                views.setTextViewText(R.id.widget_elements, hero.theme.elements)
                val list = (rows.filter { it.key in pins && it.key != hero.key } +
                    rows.filter { it.key !in pins && it.key != hero.key })
                    .distinctBy { it.key }.take(3)
                val rowIds = listOf(R.id.widget_row1, R.id.widget_row2, R.id.widget_row3)
                rowIds.forEachIndexed { index, viewId ->
                    val row = list.getOrNull(index)
                    val text = row?.let {
                        val remaining = ChronoUnit.DAYS.between(today, it.date)
                        val pin = if (it.key in pins) "· 置顶" else ""
                        "${it.name} · ${remaining}天后$pin"
                    } ?: ""
                    views.setTextViewText(viewId, text)
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
        WidgetRefreshScheduler.scheduleDaily(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                refreshAll(context)
                WidgetRefreshScheduler.scheduleDaily(context)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore.delete(context, appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        WidgetRefreshScheduler.scheduleDaily(context)
    }
}

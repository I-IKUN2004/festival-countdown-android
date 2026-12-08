package com.ikun.festivalcountdown.widget

import android.content.Context

/** 每个桌面小组件实例独立保存配置，删除组件时一并清理。 */
data class WidgetConfig(
    val style: String = STYLE_HERO,
    val targetKey: String = "",
)

const val STYLE_HERO = "hero"
const val STYLE_COMPACT = "compact"
const val STYLE_LIST = "list"
const val STYLE_SPECIFIC = "specific"

object WidgetConfigStore {
    private const val PREFS = "countdown_widget_configs"

    fun load(context: Context, appWidgetId: Int): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetConfig(
            style = prefs.getString("style_$appWidgetId", STYLE_HERO) ?: STYLE_HERO,
            targetKey = prefs.getString("target_$appWidgetId", "") ?: "",
        )
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("style_$appWidgetId", config.style)
            .putString("target_$appWidgetId", config.targetKey)
            .apply()
    }

    fun delete(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { id ->
            editor.remove("style_$id")
            editor.remove("target_$id")
        }
        editor.apply()
    }
}

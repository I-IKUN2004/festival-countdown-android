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
            // 兜底：同时记一份“最近一次用过的配置”，删了重加的新实例可以继承它
            .putString("last_style", config.style)
            .putString("last_target", config.targetKey)
            .apply()
    }

    /** 最近一次保存过的组件配置，没有就返回默认配置。 */
    fun lastUsed(context: Context): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetConfig(
            style = prefs.getString("last_style", STYLE_HERO) ?: STYLE_HERO,
            targetKey = prefs.getString("last_target", "") ?: "",
        )
    }

    /** 优先用本实例自己的配置，没有（删了重加的新实例）就用最近一次的配置兜底。 */
    fun loadOrLastUsed(context: Context, appWidgetId: Int): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return if (prefs.contains("style_$appWidgetId")) load(context, appWidgetId) else lastUsed(context)
    }

    /** 只记一份“最近一次用过的样式”，供组件页选择新组件默认样式。 */
    fun saveLastUsed(context: Context, style: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("last_style", style)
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

package com.ikun.festivalcountdown.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 本地存储：SharedPreferences + JSON。所有数据只存在手机上，
 * 不上传、不联网。倒计时、小组件、提醒都读这份本地数据。
 */
data class CustomCountdown(
    val id: Long,
    val name: String,
    val note: String,
    /** 公历日期 yyyy-MM-dd（农历生日存的是换算后的第一次公历日期） */
    val date: String,
    val repeatYearly: Boolean,
    val isLunar: Boolean,
    val lunarMonth: Int? = null,
    val lunarDay: Int? = null,
    val lunarLeap: Boolean = false,
) {
    /** 下一次发生的公历日期（今天起算）。 */
    fun nextDate(today: LocalDate = LocalDate.now()): LocalDate {
        if (isLunar && lunarMonth != null && lunarDay != null) {
            for (y in today.year - 1..today.year + 2) {
                val cand = LunarCalendar.lunarToSolarLenient(y, lunarMonth, lunarDay, lunarLeap)
                if (cand != null && !cand.isBefore(today)) {
                    return if (repeatYearly) cand else cand
                }
            }
            // 没找到（不应发生）：退回存的日期
        }
        var d = LocalDate.parse(date)
        if (d.isBefore(today)) {
            if (repeatYearly) {
                while (d.isBefore(today)) d = d.plusYears(1)
            }
        }
        return d
    }

    fun isPast(today: LocalDate = LocalDate.now()): Boolean =
        !repeatYearly && nextDate(today).isBefore(today)

    fun subLabel(): String = when {
        isLunar && lunarMonth != null && lunarDay != null ->
            LunarCalendar.lunarLabel(lunarMonth, lunarDay, lunarLeap) + if (repeatYearly) " · 每年" else ""
        repeatYearly -> "每年重复"
        else -> "我添加的"
    }
}

class Store(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("festival_countdown", Context.MODE_PRIVATE)

    // ---- 自定义倒计时 ----
    fun loadCustoms(): List<CustomCountdown> {
        val arr = try {
            JSONArray(prefs.getString("customs", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
        val out = mutableListOf<CustomCountdown>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += CustomCountdown(
                id = o.optLong("id", System.currentTimeMillis()),
                name = o.optString("name"),
                note = o.optString("note"),
                date = o.optString("date"),
                repeatYearly = o.optBoolean("repeatYearly", true),
                isLunar = o.optBoolean("isLunar", false),
                lunarMonth = if (o.has("lunarMonth")) o.optInt("lunarMonth") else null,
                lunarDay = if (o.has("lunarDay")) o.optInt("lunarDay") else null,
                lunarLeap = o.optBoolean("lunarLeap", false),
            )
        }
        return out
    }

    fun saveCustoms(list: List<CustomCountdown>) {
        val arr = JSONArray()
        for (c in list) {
            val o = JSONObject()
            o.put("id", c.id)
            o.put("name", c.name)
            o.put("note", c.note)
            o.put("date", c.date)
            o.put("repeatYearly", c.repeatYearly)
            o.put("isLunar", c.isLunar)
            c.lunarMonth?.let { o.put("lunarMonth", it) }
            c.lunarDay?.let { o.put("lunarDay", it) }
            o.put("lunarLeap", c.lunarLeap)
            arr.put(o)
        }
        prefs.edit().putString("customs", arr.toString()).apply()
    }

    fun addCustom(c: CustomCountdown) = saveCustoms(loadCustoms() + c)
    fun updateCustom(c: CustomCountdown) =
        saveCustoms(loadCustoms().map { if (it.id == c.id) c else it })
    fun deleteCustom(id: Long) = saveCustoms(loadCustoms().filter { it.id != id })

    // ---- 置顶（节日 key 或 custom-<id>，多个） ----
    fun loadPins(): Set<String> = prefs.getStringSet("pins", emptySet()) ?: emptySet()
    fun togglePin(key: String) {
        val pins = loadPins().toMutableSet()
        if (!pins.add(key)) pins.remove(key)
        prefs.edit().putStringSet("pins", pins).apply()
    }

    // ---- 准备清单勾选状态：key = 节日名或 custom-<id>，值是已勾选的条目 ----
    fun loadChecklist(key: String): Set<String> =
        prefs.getStringSet("checklist:$key", emptySet()) ?: emptySet()

    fun toggleChecklistItem(key: String, item: String) {
        val set = loadChecklist(key).toMutableSet()
        if (!set.add(item)) set.remove(item)
        prefs.edit().putStringSet("checklist:$key", set).apply()
    }

    fun addChecklistItem(key: String, item: String) {
        val set = loadChecklist(key).toMutableSet()
        set.add(item)
        prefs.edit().putStringSet("checklist:$key", set).apply()
    }

    /** 自定义清单新增条目（与默认清单分开存，合并展示）。 */
    fun loadExtraChecklistItems(key: String): List<String> {
        val arr = try {
            JSONArray(prefs.getString("extra_checklist:$key", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
        return List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }

    fun addExtraChecklistItem(key: String, item: String) {
        val items = loadExtraChecklistItems(key) + item
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString("extra_checklist:$key", arr.toString()).apply()
    }

    // ---- 提醒开关：只提前 3 天和 1 天两档 ----
    fun reminderEnabled(daysBefore: Int): Boolean =
        prefs.getBoolean("remind_$daysBefore", true)

    fun setReminderEnabled(daysBefore: Int, enabled: Boolean) {
        prefs.edit().putBoolean("remind_$daysBefore", enabled).apply()
    }
}

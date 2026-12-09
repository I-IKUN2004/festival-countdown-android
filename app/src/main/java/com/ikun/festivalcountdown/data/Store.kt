package com.ikun.festivalcountdown.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 本地存储：SharedPreferences + JSON。倒计时、小组件、提醒都读本机数据；
 * 只有用户主动同步时，才会把本地备份加密后交给云端。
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


    /**
     * 导出 APP 自己使用的本地偏好数据。桌面组件配置与云同步连接信息不包含在内。
     * StringSet 会转成 JSON 数组，导入时再恢复成 Set。
     */
    fun exportBackup(): JSONObject {
        val values = JSONObject()
        prefs.all.forEach { (key, value) ->
            when (value) {
                is String -> values.put(key, value)
                is Boolean -> values.put(key, value)
                is Int -> values.put(key, value)
                is Long -> values.put(key, value)
                is Float -> values.put(key, value.toDouble())
                is Set<*> -> {
                    val array = JSONArray()
                    value.filterIsInstance<String>().forEach { array.put(it) }
                    values.put(key, array)
                }
            }
        }
        return JSONObject()
            .put("schemaVersion", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("values", values)
    }

    /** 备份内容摘要：导入前给用户预览确认用。 */
    data class BackupSummary(
        val customs: Int,
        val pins: Int,
        val checklistItems: Int,
        val exportedAt: Long,
    )

    fun summarizeBackup(backup: JSONObject): BackupSummary {
        val values = backup.optJSONObject("values") ?: JSONObject()
        var customs = 0
        try {
            customs = JSONArray(values.optString("customs", "[]")).length()
        } catch (e: Exception) {
        }
        val pins = values.optJSONArray("pins")?.length() ?: 0
        var checklistItems = 0
        val keys = values.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            when {
                key.startsWith("checklist:") -> {
                    checklistItems += values.optJSONArray(key)?.length() ?: 0
                }
                key.startsWith("extra_checklist:") -> {
                    try {
                        checklistItems += JSONArray(values.optString(key, "[]")).length()
                    } catch (e: Exception) {
                    }
                }
            }
        }
        return BackupSummary(customs, pins, checklistItems, backup.optLong("exportedAt", 0L))
    }

    /**
     * 合并导入备份：绝不删除用户已有数据。
     * 自定义倒计时按 id 去重追加（已有 id 不动）、置顶取并集、清单取并集、
     * 额外清单取并集、提醒开关只补没有的键、已确认提醒取并集、主题覆盖只补没有的键。
     */
    fun importBackup(backup: JSONObject) {
        require(backup.optInt("schemaVersion", -1) == 1) { "备份版本不受支持" }
        val values = backup.optJSONObject("values") ?: throw IllegalArgumentException("备份内容不完整")
        val editor = prefs.edit()
        val keys = values.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            when {
                key == "customs" -> {
                    val incoming = try {
                        JSONArray(values.optString("customs", "[]"))
                    } catch (e: Exception) {
                        JSONArray()
                    }
                    val existing = loadCustoms()
                    val existingIds = existing.map { it.id }.toSet()
                    val merged = existing.toMutableList()
                    for (i in 0 until incoming.length()) {
                        val o = incoming.optJSONObject(i) ?: continue
                        val id = o.optLong("id", -1L)
                        if (id == -1L || id in existingIds) continue
                        merged += CustomCountdown(
                            id = id,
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
                    saveCustoms(merged)
                }
                key == "pins" -> {
                    val arr = values.optJSONArray(key) ?: continue
                    val set = loadPins().toMutableSet()
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotBlank()) set.add(s)
                    }
                    editor.putStringSet("pins", set)
                }
                key.startsWith("checklist:") -> {
                    val arr = values.optJSONArray(key) ?: continue
                    val set = loadChecklist(key.removePrefix("checklist:")).toMutableSet()
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotBlank()) set.add(s)
                    }
                    editor.putStringSet(key, set)
                }
                key.startsWith("extra_checklist:") -> {
                    val incoming = try {
                        JSONArray(values.optString(key, "[]"))
                    } catch (e: Exception) {
                        JSONArray()
                    }
                    val subKey = key.removePrefix("extra_checklist:")
                    val merged = (loadExtraChecklistItems(subKey) + List(incoming.length()) { incoming.optString(it) })
                        .filter { it.isNotBlank() }.distinct()
                    val arr = JSONArray()
                    merged.forEach { arr.put(it) }
                    editor.putString(key, arr.toString())
                }
                key == "remind_3" || key == "remind_1" -> {
                    if (!prefs.contains(key)) editor.putBoolean(key, values.optBoolean(key, true))
                }
                key == "acked_reminders" -> {
                    val arr = values.optJSONArray(key) ?: continue
                    val set = (prefs.getStringSet("acked_reminders", emptySet()) ?: emptySet()).toMutableSet()
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotBlank()) set.add(s)
                    }
                    editor.putStringSet("acked_reminders", set)
                }
                key == "theme_override" -> {
                    if (!prefs.contains(key)) editor.putString(key, values.optString(key, ""))
                }
            }
        }
        editor.apply()
    }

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

    fun removeExtraChecklistItem(key: String, item: String) {
        val items = loadExtraChecklistItems(key) - item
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

    // ---- 通知权限：是否已经自动问过一次（问过就不再自动打扰） ----
    fun hasAskedNotificationPermission(): Boolean =
        prefs.getBoolean("asked_notification_permission", false)

    fun setAskedNotificationPermission() {
        prefs.edit().putBoolean("asked_notification_permission", true).apply()
    }

    // ---- “知道了”已确认的提醒（key|daysBefore），只在本年周期内有效 ----
    fun isReminderAcked(key: String, daysBefore: Int): Boolean =
        (prefs.getStringSet("acked_reminders", emptySet()) ?: emptySet())
            .contains("$key|$daysBefore")

    fun ackReminder(key: String, daysBefore: Int) {
        val set = (prefs.getStringSet("acked_reminders", emptySet()) ?: emptySet()).toMutableSet()
        set.add("$key|$daysBefore")
        prefs.edit().putStringSet("acked_reminders", set).apply()
    }

    // ---- 主题覆盖："" 表示跟随英雄节日，否则固定用该节日的主题 ----
    fun loadThemeOverride(): String = prefs.getString("theme_override", "") ?: ""

    fun setThemeOverride(name: String) {
        prefs.edit().putString("theme_override", name).apply()
    }
}

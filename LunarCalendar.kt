package com.ikun.festivalcountdown.data

import java.time.LocalDate

/**
 * 农历换算（1900–2099 年标准农历数据表）。
 * 只用于两件事：① 2030 年之后、已核对表之外的农历节日换算；
 * ② 用户自己添加的农历生日 / 纪念日，每年换算成公历日期。
 * 内置节日在 2026–2030 年内一律用 Festivals.kt 里已核对的日期表，
 * 不经过这里，避免算法误差影响主列表。
 *
 * 闰月生日：在没有闰月的年份按同月同日算；小月没有三十按廿九算。
 */
object LunarCalendar {

    // 每年农历数据：低 4 位是闰月月份（0 表示无闰月），
    // 第 16 位起是闰月天数，其余位是各月大小（1=30 天，0=29 天）。
    // 标准 1900–2099 农历表。
    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5d0, 0x14573, 0x052d0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b5a0, 0x195a6,
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0,
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
        0x05aa0, 0x076a3, 0x096d0, 0x04bd7, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0,
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4,
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0,
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160,
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252,
        0x0d520,
    )

    private fun leapMonth(year: Int): Int = LUNAR_INFO[year - 1900] and 0xf

    private fun leapDays(year: Int): Int {
        val lm = leapMonth(year)
        if (lm == 0) return 0
        return if ((LUNAR_INFO[year - 1900] and 0x10000) != 0) 30 else 29
    }

    private fun monthDays(year: Int, month: Int): Int {
        // month 1..12，非闰月
        return if ((LUNAR_INFO[year - 1900] and (0x10000 shr month)) != 0) 30 else 29
    }

    private fun yearDays(year: Int): Int {
        var sum = 0
        for (m in 1..12) sum += monthDays(year, m)
        return sum + leapDays(year)
    }

    /** 农历某年某月某日 → 公历日期；不存在（如小月没有三十）返回 null。 */
    fun lunarToSolar(year: Int, month: Int, day: Int, leap: Boolean): LocalDate? {
        if (year !in 1900..2099 || month !in 1..12 || day !in 1..30) return null
        if (leap && leapMonth(year) != month) return null
        if (!leap && day > monthDays(year, month)) return null
        if (leap && day > leapDays(year)) return null
        // 从 1900-01-31（农历 1900 年正月初一）开始累计天数
        var offset = 0
        for (y in 1900 until year) offset += yearDays(y)
        val lm = leapMonth(year)
        for (m in 1 until month) {
            offset += monthDays(year, m)
            if (m == lm) offset += leapDays(year)
        }
        if (leap) offset += monthDays(year, month)
        offset += day - 1
        return LocalDate.of(1900, 1, 31).plusDays(offset.toLong())
    }

    /** 带容错的换算：闰月生日在无闰月年份按同月算；小月三十按廿九算。 */
    fun lunarToSolarLenient(year: Int, month: Int, day: Int, leap: Boolean): LocalDate? {
        return lunarToSolar(year, month, day, leap)
            ?: (if (leap) lunarToSolar(year, month, day, false) else null)
            ?: (if (day == 30) lunarToSolar(year, month, 29, leap) ?: lunarToSolar(year, month, 29, false) else null)
    }

    val LUNAR_MONTH_NAMES = listOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月",
    )
    private val LUNAR_DAY_NAMES = listOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
    )

    fun lunarLabel(month: Int, day: Int, leap: Boolean): String =
        "农历${if (leap) "闰" else ""}${LUNAR_MONTH_NAMES.getOrNull(month - 1) ?: month}" +
            "${LUNAR_DAY_NAMES.getOrNull(day - 1) ?: day}"
}

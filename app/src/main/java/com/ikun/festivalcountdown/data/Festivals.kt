package com.ikun.festivalcountdown.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 内置节日数据。农历 / 节气节日的公历日期是已核对的表
 * （2026 年来自空间 DATA-PLAN，2027–2028 年同前，
 *  2029–2030 年经网上核对：春节 2029-02-13 / 2030-02-03，
 *  端午 2029-06-16 / 2030-06-05，中秋 2029-09-22 / 2030-09-12，
 *  清明 2029-04-04 / 2030-04-05，冬至 2029-12-21 / 2030-12-22）。
 * 公历固定节日按月日每年滚动；母亲节 / 父亲节按第 n 个周日算。
 * 表只覆盖到 2030 年：超过表范围的农历节日，App 用 LunarCalendar
 * （1900–2100 农历表）按农历月日换算，固定节日继续按月日滚动。
 */
enum class Category(val label: String) {
    STATUTORY("法定假日"), TRADITIONAL("传统节日"), SOLAR("公历节日"), CUSTOM("我的倒计时")
}

data class FestivalTheme(
    val emoji: String,
    val elements: String,
    /** 主色 / 第二色 / 第三色 / 浅底色 / 深底色（#RRGGBB） */
    val accent: String,
    val accent2: String,
    val accent3: String,
    val bg: String,
    val surface: String,
)

data class Festival(
    val key: String,
    val name: String,
    val category: Category,
    val sub: String,          // 农历 / 日期说明
    val desc: String,
    val theme: FestivalTheme,
    /** 农历月 / 日（农历节日才有；用于 2030 年之后的换算） */
    val lunarMonth: Int? = null,
    val lunarDay: Int? = null,
)

private fun t(
    emoji: String, elements: String, accent: String, accent2: String,
    accent3: String, bg: String, surface: String,
) = FestivalTheme(emoji, elements, accent, accent2, accent3, bg, surface)

private val THEMES = mapOf(
    "春节" to t("🧧", "福字 · 灯笼 · 鞭炮 · 烟花", "#C2260F", "#D9A441", "#8F1505", "#FFF3E4", "#FFFAF3"),
    "除夕" to t("🥟", "年夜饭 · 饺子 · 红包 · 守岁", "#B91C1C", "#E3B341", "#7F1D1D", "#FDEEE6", "#FFF8F3"),
    "元宵节" to t("🏮", "花灯 · 汤圆 · 灯会暖光", "#C2410C", "#E8A317", "#B91C1C", "#FFF6DF", "#FFFAF0"),
    "龙抬头" to t("🐉", "春龙 · 祥云 · 新芽", "#1F7A45", "#D9A441", "#2563EB", "#E8F5EA", "#F4FBF5"),
    "上巳节" to t("🌸", "祓禊 · 踏青 · 曲水流觞", "#C2436B", "#7FB069", "#E8A317", "#FDEEF2", "#FFF7F9"),
    "清明节" to t("🌿", "柳枝 · 细雨 · 青山 · 燕子", "#3F7A52", "#7FB069", "#5B8E7D", "#F2F7EE", "#F8FBF6"),
    "端午节" to t("🐲", "粽子 · 龙舟 · 艾草 · 五彩绳", "#0B6E5D", "#65A30D", "#DC2626", "#E4F4EC", "#F2FAF6"),
    "七夕" to t("🌌", "星空 · 鹊桥 · 银河", "#7C3AED", "#EC4899", "#F59E0B", "#F1EAFD", "#FAF6FF"),
    "中元节" to t("🏮", "河灯 · 莲花 · 追思", "#5B5F97", "#C9A86A", "#7FB3B0", "#ECECF5", "#F7F7FC"),
    "中秋节" to t("🌕", "圆月 · 月饼 · 桂花 · 玉兔", "#92600F", "#33406E", "#E08A3C", "#FDF3D3", "#FFFAF0"),
    "重阳节" to t("🌼", "菊花 · 登高 · 茱萸", "#B45309", "#D97706", "#7C2D12", "#FDF0DD", "#FFF8EC"),
    "腊八节" to t("🥣", "腊八粥 · 五谷 · 腊八蒜", "#8A5A1E", "#5F8F3E", "#C49A5C", "#F6EFE0", "#FBF7EE"),
    "冬至" to t("❄️", "饺子 · 雪花 · 冰蓝冬日", "#256D94", "#7FB3D5", "#E8F4FB", "#E8F3FA", "#F5F9FC"),
    "元旦" to t("🎆", "烟花 · 新年第一缕阳光", "#1D4ED8", "#E11D48", "#F59E0B", "#E8F0FE", "#F5F8FF"),
    "劳动节" to t("🌾", "齿轮 · 麦穗 · 劳动光荣", "#C2410C", "#E9A13B", "#78716C", "#FDEEE2", "#FFF7F2"),
    "国庆节" to t("🇨🇳", "红旗 · 中国红 · 金色", "#C81E1E", "#D9A441", "#8F1010", "#FDE8E4", "#FFF5F2"),
    "情人节" to t("🌹", "玫瑰 · 爱心 · 巧克力", "#BE185D", "#F472B6", "#881337", "#FDE9F1", "#FFF5F8"),
    "妇女节" to t("💐", "含羞草 · 花束 · 柔光", "#7E3FA3", "#E08BB0", "#F2C14E", "#F4EAFD", "#FAF6FF"),
    "植树节" to t("🌱", "树苗 · 阳光 · 新绿", "#3F7A1E", "#65A30D", "#8A5A2B", "#EAF5E0", "#F6FBF3"),
    "愚人节" to t("🤡", "小丑帽 · 五彩纸屑", "#B45309", "#06B6D4", "#EC4899", "#FFF7D6", "#FFFBE8"),
    "青年节" to t("🔥", "火炬 · 朝阳 · 青春", "#C2410C", "#F59E0B", "#DC2626", "#FFECE0", "#FFF6F2"),
    "儿童节" to t("🎡", "风车 · 风筝 · 气球 · 彩虹", "#0284C7", "#F59E0B", "#EC4899", "#E6F6FD", "#F2FBFF"),
    "建党节" to t("⭐", "红旗 · 金星 · 朝阳", "#B91C1C", "#D9A441", "#7F1D1D", "#FBEAEA", "#FFF6F6"),
    "建军节" to t("🎖️", "军徽星 · 橄榄枝 · 军绿", "#3F5A34", "#C8B06A", "#B91C1C", "#EEF2E2", "#F7FAF2"),
    "教师节" to t("📚", "书本 · 粉笔 · 苹果 · 康乃馨", "#7A5C21", "#C49A5C", "#B91C1C", "#F3EFE2", "#FAF7F0"),
    "万圣节" to t("🎃", "南瓜灯 · 蝙蝠 · 月夜", "#C2410C", "#7C3AED", "#1C1917", "#FDEEE0", "#FFF7EE"),
    "平安夜" to t("🍎", "平安果 · 铃铛 · 蜡烛 · 雪花", "#A16207", "#1E7A46", "#C62F1D", "#F2F4E2", "#F9FAF2"),
    "圣诞节" to t("🎄", "圣诞树 · 礼物 · 雪花", "#166534", "#C62F1D", "#D9A441", "#E7F5EA", "#F4FAF5"),
    "跨年夜" to t("🕛", "倒计时钟 · 烟花 · 纸屑", "#4F46E5", "#E3B341", "#EC4899", "#E9E9F8", "#F5F5FB"),
    "母亲节" to t("🌸", "康乃馨 · 温柔暖光", "#C2436B", "#F2A7BB", "#E8A317", "#FDEEF2", "#FFF7F9"),
    "父亲节" to t("👔", "领带 · 衬衫 · 沉稳蓝", "#2F5D8A", "#8AA8C4", "#B45309", "#E8EEF4", "#F4F7FA"),
)

private val CUSTOM_THEME = t("📅", "我的日子", "#C62F1D", "#B9822E", "#4A7C59", "#FAF3E8", "#FFFDF8")

fun themeFor(name: String): FestivalTheme = THEMES[name] ?: CUSTOM_THEME

/** 每节日对应的线条图标 motif（对标空间 decor.tsx 的 MotifIcon）。 */
fun motifFor(name: String): String = when (name) {
    "春节" -> "fu"
    "除夕" -> "dumpling"
    "元宵节" -> "lantern"
    "龙抬头" -> "dragon"
    "上巳节" -> "flower"
    "清明节" -> "willow"
    "端午节" -> "boat"
    "七夕" -> "stars"
    "中元节" -> "riverlantern"
    "中秋节" -> "moon"
    "重阳节" -> "chrysanthemum"
    "腊八节" -> "bowl"
    "冬至" -> "snow"
    "元旦" -> "firework"
    "劳动节" -> "gear"
    "国庆节" -> "flag"
    "情人节" -> "rose"
    "妇女节" -> "flower"
    "植树节" -> "sprout"
    "愚人节" -> "jester"
    "青年节" -> "torch"
    "儿童节" -> "pinwheel"
    "建党节" -> "star"
    "建军节" -> "shield"
    "教师节" -> "book"
    "万圣节" -> "pumpkin"
    "平安夜" -> "apple"
    "圣诞节" -> "tree"
    "跨年夜" -> "clock"
    "母亲节" -> "carnation"
    "父亲节" -> "tie"
    else -> "calendar"
}

/** 每节日对应的场景插画 scene（对标空间 decor.tsx 的 SceneArt）。
 *  注意：上巳节在空间里没有专属场景，走 default/custom（日历场景），与空间一致。 */
fun sceneFor(name: String): String = when (name) {
    "春节" -> "spring"
    "除夕" -> "chuxi"
    "元宵节" -> "yuanxiao"
    "龙抬头" -> "dragonhead"
    "上巳节" -> "custom"
    "清明节" -> "qingming"
    "端午节" -> "duanwu"
    "七夕" -> "qixi"
    "中元节" -> "zhongyuan"
    "中秋节" -> "zhongqiu"
    "重阳节" -> "chongyang"
    "腊八节" -> "laba"
    "冬至" -> "dongzhi"
    "元旦" -> "yuandan"
    "情人节" -> "valentine"
    "妇女节" -> "women"
    "植树节" -> "treeplanting"
    "愚人节" -> "fools"
    "劳动节" -> "labor"
    "青年节" -> "youth"
    "儿童节" -> "children"
    "建党节" -> "party"
    "建军节" -> "army"
    "教师节" -> "teacher"
    "国庆节" -> "national"
    "万圣节" -> "halloween"
    "平安夜" -> "christmaseve"
    "圣诞节" -> "christmas"
    "跨年夜" -> "newyearseve"
    "母亲节" -> "mother"
    "父亲节" -> "father"
    else -> "custom"
}

private data class FixedDef(val name: String, val month: Int, val day: Int, val category: Category, val desc: String)

private val FIXED = listOf(
    FixedDef("元旦", 1, 1, Category.STATUTORY, "公历新年的第一天"),
    FixedDef("情人节", 2, 14, Category.SOLAR, "送花与巧克力的日子"),
    FixedDef("妇女节", 3, 8, Category.SOLAR, "国际劳动妇女节"),
    FixedDef("植树节", 3, 12, Category.SOLAR, "种下一棵树"),
    FixedDef("愚人节", 4, 1, Category.SOLAR, "开玩笑要适度"),
    FixedDef("劳动节", 5, 1, Category.STATUTORY, "五一假期，适合出游"),
    FixedDef("青年节", 5, 4, Category.SOLAR, "五四青年节"),
    FixedDef("儿童节", 6, 1, Category.SOLAR, "六一国际儿童节"),
    FixedDef("建党节", 7, 1, Category.SOLAR, "中国共产党成立纪念日"),
    FixedDef("建军节", 8, 1, Category.SOLAR, "八一建军节"),
    FixedDef("教师节", 9, 10, Category.SOLAR, "向老师道一声感谢"),
    FixedDef("国庆节", 10, 1, Category.STATUTORY, "十一黄金周"),
    FixedDef("万圣节", 10, 31, Category.SOLAR, "不给糖就捣蛋"),
    FixedDef("平安夜", 12, 24, Category.SOLAR, "圣诞前夜，吃个苹果"),
    FixedDef("圣诞节", 12, 25, Category.SOLAR, "圣诞快乐"),
    FixedDef("跨年夜", 12, 31, Category.SOLAR, "和今年说再见"),
)

private data class LunarDef(
    val name: String, val category: Category, val lunarLabel: String, val desc: String,
    val dates: List<LocalDate>, val lunarMonth: Int, val lunarDay: Int,
)

private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

private val LUNAR = listOf(
    LunarDef("腊八节", Category.TRADITIONAL, "农历腊月初八", "喝一碗腊八粥，年味渐浓",
        listOf(d(2027, 1, 15), d(2028, 1, 4), d(2029, 1, 22), d(2030, 1, 11)), 12, 8),
    LunarDef("除夕", Category.TRADITIONAL, "农历腊月最后一天", "年夜饭与守岁",
        listOf(d(2026, 2, 16), d(2027, 2, 5), d(2028, 1, 25), d(2029, 2, 12), d(2030, 2, 2)), 12, 29),
    LunarDef("春节", Category.STATUTORY, "农历正月初一", "中国最重要的传统节日",
        listOf(d(2026, 2, 17), d(2027, 2, 6), d(2028, 1, 26), d(2029, 2, 13), d(2030, 2, 3)), 1, 1),
    LunarDef("元宵节", Category.TRADITIONAL, "农历正月十五", "赏花灯，吃汤圆",
        listOf(d(2026, 3, 3), d(2027, 2, 20), d(2028, 2, 9), d(2029, 2, 27), d(2030, 2, 17)), 1, 15),
    LunarDef("龙抬头", Category.TRADITIONAL, "农历二月初二", "春龙节，宜理发",
        listOf(d(2027, 3, 9), d(2028, 2, 26), d(2029, 3, 16), d(2030, 3, 5)), 2, 2),
    LunarDef("上巳节", Category.TRADITIONAL, "农历三月初三", "祓禊踏青，曲水流觞",
        listOf(d(2028, 3, 28), d(2029, 4, 16), d(2030, 4, 5)), 3, 3),
    LunarDef("清明节", Category.STATUTORY, "清明节气", "扫墓祭祖，踏青出游",
        listOf(d(2026, 4, 5), d(2027, 4, 5), d(2028, 4, 4), d(2029, 4, 4), d(2030, 4, 5)), 0, 0),
    LunarDef("端午节", Category.STATUTORY, "农历五月初五", "吃粽子，赛龙舟",
        listOf(d(2026, 6, 19), d(2027, 6, 9), d(2028, 5, 28), d(2029, 6, 16), d(2030, 6, 5)), 5, 5),
    LunarDef("七夕", Category.TRADITIONAL, "农历七月初七", "中国传统情人节",
        listOf(d(2026, 8, 19), d(2027, 8, 8), d(2028, 8, 26), d(2029, 8, 16), d(2030, 8, 5)), 7, 7),
    LunarDef("中元节", Category.TRADITIONAL, "农历七月十五", "祭祖追思",
        listOf(d(2026, 8, 27), d(2027, 8, 16), d(2028, 9, 3), d(2029, 8, 24), d(2030, 8, 13)), 7, 15),
    LunarDef("中秋节", Category.STATUTORY, "农历八月十五", "赏月，吃月饼，盼团圆",
        listOf(d(2026, 9, 25), d(2027, 9, 15), d(2028, 10, 3), d(2029, 9, 22), d(2030, 9, 12)), 8, 15),
    LunarDef("重阳节", Category.TRADITIONAL, "农历九月初九", "敬老节，登高望远",
        listOf(d(2026, 10, 18), d(2027, 10, 8), d(2028, 10, 26), d(2029, 10, 16), d(2030, 10, 5)), 9, 9),
    LunarDef("冬至", Category.TRADITIONAL, "冬至节气", "北方吃饺子，南方吃汤圆",
        listOf(d(2026, 12, 22), d(2027, 12, 22), d(2028, 12, 21), d(2029, 12, 21), d(2030, 12, 22)), 0, 0),
)

data class UpcomingFestival(val festival: Festival, val date: LocalDate) {
    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
}

private fun nthSunday(year: Int, month: Int, n: Int): LocalDate {
    var date = LocalDate.of(year, month, 1)
    while (date.dayOfWeek.value != 7) date = date.plusDays(1)
    return date.plusWeeks((n - 1).toLong())
}

/** 今天起的下一个节日列表（内置节日，含固定、浮动、农历），按日期排序。 */
fun upcomingFestivals(today: LocalDate = LocalDate.now()): List<UpcomingFestival> {
    val out = mutableListOf<UpcomingFestival>()
    for (f in FIXED) {
        var date = LocalDate.of(today.year, f.month, f.day)
        if (date.isBefore(today)) date = date.plusYears(1)
        out += UpcomingFestival(
            Festival("fixed-${f.name}", f.name, f.category, "每年${f.month}月${f.day}日", f.desc, themeFor(f.name)),
            date,
        )
    }
    val floating = listOf(
        Triple("母亲节", "5月第二个周日", "给妈妈准备一份心意") to { y: Int -> nthSunday(y, 5, 2) },
        Triple("父亲节", "6月第三个周日", "给爸爸准备一份心意") to { y: Int -> nthSunday(y, 6, 3) },
    )
    for ((info, make) in floating) {
        var date = make(today.year)
        if (date.isBefore(today)) date = make(today.year + 1)
        out += UpcomingFestival(
            Festival("float-${info.first}", info.first, Category.SOLAR, info.second, info.third, themeFor(info.first)),
            date,
        )
    }
    for (l in LUNAR) {
        val next = l.dates.firstOrNull { !it.isBefore(today) }
            ?: l.dates.lastOrNull()?.let { last ->
                // 超出已核对表范围：农历节日按农历月日换算下一年；
                // 清明 / 冬至是节气，按表里最后一次的月日（4 月 5 日 / 12 月 22 日附近）滚动。
                if (l.lunarMonth == 0) LocalDate.of(last.year + 1, last.monthValue, last.dayOfMonth)
                else LunarCalendar.lunarToSolar(last.year + 1, l.lunarMonth, l.lunarDay, false)
            }
        if (next != null) {
            out += UpcomingFestival(
                Festival("lunar-${l.name}", l.name, l.category, l.lunarLabel, l.desc, themeFor(l.name), l.lunarMonth, l.lunarDay),
                next,
            )
        }
    }
    return out.sortedBy { it.date }
}

/** 提醒文案：只提前 3 天和 1 天，没有 7 天。 */
val REMINDERS_3_AND_1 = listOf(3, 1)

fun reminderText(name: String, daysBefore: Int): String = when (name to daysBefore) {
    "春节" to 3 -> "春节还有3天：买齐年货和春联，准备红包"
    "春节" to 1 -> "明天就是春节：贴春联、挂灯笼，早点休息迎新年"
    "除夕" to 3 -> "除夕还有3天：买齐年夜饭食材，准备饺子馅"
    "除夕" to 1 -> "明天就是除夕：包饺子、贴春联，陪家人守岁"
    "元宵节" to 3 -> "元宵节还有3天：买汤圆或元宵，约人一起赏灯"
    "元宵节" to 1 -> "明天就是元宵节：煮汤圆、赏花灯，猜个灯谜"
    "龙抬头" to 3 -> "龙抬头还有3天：预约理发店，准备吃面条或饺子"
    "龙抬头" to 1 -> "明天龙抬头：理个发，讨个好彩头"
    "上巳节" to 3 -> "上巳节还有3天：约人踏青，备好春游的东西"
    "上巳节" to 1 -> "明天上巳节：出门踏青，赏花拍照"
    "清明节" to 3 -> "清明节还有3天：准备祭扫用品，看看天气"
    "清明节" to 1 -> "明天清明节：备好青团和鲜花，早点出发避开人流"
    "端午节" to 3 -> "端午节还有3天：包粽子，买艾草和五彩绳"
    "端午节" to 1 -> "明天就是端午节：煮粽子、挂艾草，系五彩绳"
    "七夕" to 3 -> "七夕还有3天：订餐厅或安排约会，礼物备好"
    "七夕" to 1 -> "明天就是七夕：确认约会安排，准备惊喜"
    "中元节" to 3 -> "中元节还有3天：备好供品，安排祭祀时间"
    "中元节" to 1 -> "明天中元节：祭祖追思，早点回家"
    "中秋节" to 3 -> "中秋节还有3天：备好月饼和柚子，约家人团圆"
    "中秋节" to 1 -> "明天就是中秋节：赏月安排好，给远方家人打个电话"
    "重阳节" to 3 -> "重阳节还有3天：约长辈登高或吃饭，买菊花糕"
    "重阳节" to 1 -> "明天重阳节：陪长辈登高望远，送上祝福"
    "腊八节" to 3 -> "腊八节还有3天：泡腊八蒜，买齐粥料"
    "腊八节" to 1 -> "明天腊八节：早起熬一锅腊八粥"
    "冬至" to 3 -> "冬至还有3天：买饺子馅或汤圆，约家人一起吃"
    "冬至" to 1 -> "明天冬至：包饺子或煮汤圆，记得吃一碗"
    "元旦" to 3 -> "元旦还有3天：准备新年礼物和祝福名单"
    "元旦" to 1 -> "明天就是元旦：给亲友发新年祝福"
    "劳动节" to 3 -> "劳动节还有3天：确认行程，收拾行李"
    "劳动节" to 1 -> "明天劳动节假期：检查证件和行李，早点休息"
    "国庆节" to 3 -> "国庆节还有3天：确认行程，准备行李和证件"
    "国庆节" to 1 -> "明天就是国庆节：挂国旗，假期安排确认好"
    "情人节" to 3 -> "情人节还有3天：订餐厅，礼物和卡片备好"
    "情人节" to 1 -> "明天就是情人节：确认约会时间和地点"
    "妇女节" to 3 -> "妇女节还有3天：订花或礼物，写好祝福"
    "妇女节" to 1 -> "明天妇女节：送上花和祝福"
    "植树节" to 3 -> "植树节还有3天：准备树苗和工具"
    "植树节" to 1 -> "明天植树节：种下一棵树或一盆绿植"
    "愚人节" to 3 -> "愚人节还有3天：玩笑别过火，适可而止"
    "愚人节" to 1 -> "明天愚人节：小心被整，也别整过头"
    "青年节" to 3 -> "青年节还有3天：约朋友聚聚或运动一场"
    "青年节" to 1 -> "明天青年节：做件有朝气的事"
    "儿童节" to 3 -> "儿童节还有3天：订蛋糕或安排游玩"
    "儿童节" to 1 -> "明天儿童节：陪孩子好好玩一天"
    "建党节" to 3 -> "建党节还有3天：准备参加纪念活动"
    "建党节" to 1 -> "明天建党节：送上祝福"
    "建军节" to 3 -> "建军节还有3天：备好慰问心意"
    "建军节" to 1 -> "明天建军节：向军人致敬，送上祝福"
    "教师节" to 3 -> "教师节还有3天：订花，写好感谢的话"
    "教师节" to 1 -> "明天教师节：把祝福送到老师手里"
    "万圣节" to 3 -> "万圣节还有3天：买糖果，确认派对安排"
    "万圣节" to 1 -> "明天万圣节：装扮好，不给糖就捣蛋"
    "平安夜" to 3 -> "平安夜还有3天：备好苹果和礼物"
    "平安夜" to 1 -> "明天平安夜：送平安果，祝平安喜乐"
    "圣诞节" to 3 -> "圣诞节还有3天：礼物包装好，安排聚餐"
    "圣诞节" to 1 -> "明天就是圣诞节：挂好袜子，准备惊喜"
    "跨年夜" to 3 -> "跨年夜还有3天：确认倒计时活动，备好保暖衣物"
    "跨年夜" to 1 -> "明天跨年夜：和重要的人一起倒数迎新年"
    "母亲节" to 3 -> "母亲节还有3天：安排陪妈妈吃饭，写好卡片"
    "母亲节" to 1 -> "明天母亲节：给妈妈打个电话，送上祝福"
    "父亲节" to 3 -> "父亲节还有3天：安排陪爸爸吃饭或活动"
    "父亲节" to 1 -> "明天父亲节：给爸爸打个电话，送上祝福"
    else -> if (daysBefore == 3) "$name 还有3天：确认安排，礼物和祝福备好" else "明天就是 $name：确认时间地点，早点休息"
}

fun checklistFor(name: String): List<String> = when (name) {
    "春节" -> listOf("买年货", "春联和福字", "红包", "新衣服", "给长辈的礼物", "回家的车票")
    "除夕" -> listOf("年夜饭食材", "饺子皮和馅", "春联", "红包", "烟花爆竹（按当地规定）")
    "元宵节" -> listOf("汤圆或元宵", "花灯", "灯会安排", "给家人的祝福")
    "龙抬头" -> listOf("预约理发", "面条或饺子", "春饼食材")
    "上巳节" -> listOf("踏青安排", "春游零食", "相机", "野餐垫")
    "清明节" -> listOf("鲜花", "祭扫用品", "青团", "踏青安排", "查看天气")
    "端午节" -> listOf("粽子或包粽子材料", "艾草", "五彩绳", "咸鸭蛋", "雄黄酒（可选）")
    "七夕" -> listOf("礼物", "鲜花", "餐厅预订", "约会安排")
    "中元节" -> listOf("祭祖用品", "供品", "河灯（可选）")
    "中秋节" -> listOf("月饼", "柚子", "桂花酒或茶", "给家人的礼物", "赏月地点")
    "重阳节" -> listOf("给长辈的礼物", "菊花糕", "登高安排", "茱萸（可选）")
    "腊八节" -> listOf("五谷杂粮", "红枣桂圆", "大蒜（泡腊八蒜）", "冰糖")
    "冬至" -> listOf("饺子或汤圆", "羊肉汤食材（可选）", "保暖衣物")
    "元旦" -> listOf("新年计划", "祝福名单", "跨年安排", "台历或手账")
    "劳动节" -> listOf("车票或机票", "酒店预订", "行李清单", "证件")
    "国庆节" -> listOf("车票或机票", "酒店预订", "行李清单", "证件", "国旗")
    "情人节" -> listOf("玫瑰", "巧克力", "礼物", "餐厅预订", "卡片")
    "妇女节" -> listOf("鲜花", "礼物", "祝福卡片")
    "植树节" -> listOf("树苗或绿植", "铲子和水壶", "活动报名")
    "愚人节" -> listOf("小玩笑点子", "分寸感")
    "青年节" -> listOf("青春小目标", "朋友聚会安排")
    "儿童节" -> listOf("礼物", "蛋糕", "游玩安排", "零食")
    "建党节" -> listOf("活动安排", "祝福")
    "建军节" -> listOf("祝福", "慰问心意")
    "教师节" -> listOf("鲜花", "感谢卡片", "小礼物")
    "万圣节" -> listOf("装扮", "南瓜灯", "糖果", "派对安排")
    "平安夜" -> listOf("平安果", "礼物", "聚会安排")
    "圣诞节" -> listOf("圣诞树装饰", "礼物", "圣诞袜", "聚餐安排", "姜饼")
    "跨年夜" -> listOf("跨年地点", "同行伙伴", "保暖衣物", "新年愿望")
    "母亲节" -> listOf("康乃馨", "礼物", "卡片", "陪妈妈吃饭")
    "父亲节" -> listOf("礼物", "卡片", "陪爸爸吃饭")
    else -> listOf("礼物或心意", "祝福", "时间地点确认")
}

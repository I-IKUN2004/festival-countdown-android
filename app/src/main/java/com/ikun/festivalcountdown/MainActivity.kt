package com.ikun.festivalcountdown

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikun.festivalcountdown.data.Category
import com.ikun.festivalcountdown.data.CustomCountdown
import com.ikun.festivalcountdown.data.LunarCalendar
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.UpcomingFestival
import com.ikun.festivalcountdown.data.checklistFor
import com.ikun.festivalcountdown.data.motifFor
import com.ikun.festivalcountdown.data.reminderText
import com.ikun.festivalcountdown.data.sceneFor
import com.ikun.festivalcountdown.data.themeFor
import com.ikun.festivalcountdown.data.upcomingFestivals
import com.ikun.festivalcountdown.widget.CountdownWidgetProvider
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.delay

fun hex(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
private val DATE_WEEK_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)
private val TODAY_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)
private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
private val GOLD = Color(0xFFD9A441)

/** 列表里的一行：内置节日或自己添加的倒计时。 */
sealed class UiEntry {
    abstract val key: String
    abstract val name: String
    abstract val date: LocalDate
    abstract val sub: String
    abstract val desc: String
    abstract val motif: String
    abstract val themeAccent: String
    abstract val themeAccent2: String
    abstract val themeAccent3: String
    abstract val themeBg: String
    abstract val themeSurface: String
    abstract val elements: String
    abstract val category: Category
    abstract val isCustom: Boolean

    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)

    data class BuiltIn(val u: UpcomingFestival) : UiEntry() {
        override val key get() = u.festival.key
        override val name get() = u.festival.name
        override val date get() = u.date
        override val sub get() = u.festival.sub
        override val desc get() = u.festival.desc
        override val motif get() = motifFor(u.festival.name)
        override val themeAccent get() = u.festival.theme.accent
        override val themeAccent2 get() = u.festival.theme.accent2
        override val themeAccent3 get() = u.festival.theme.accent3
        override val themeBg get() = u.festival.theme.bg
        override val themeSurface get() = u.festival.theme.surface
        override val elements get() = u.festival.theme.elements
        override val category get() = u.festival.category
        override val isCustom get() = false
    }

    data class Custom(val c: CustomCountdown, override val date: LocalDate) : UiEntry() {
        override val key get() = "custom-${c.id}"
        override val name get() = c.name
        override val sub get() = c.subLabel()
        override val desc get() = c.note
        override val motif get() = "calendar"
        override val themeAccent get() = themeFor(c.name).accent
        override val themeAccent2 get() = themeFor(c.name).accent2
        override val themeAccent3 get() = themeFor(c.name).accent3
        override val themeBg get() = themeFor(c.name).bg
        override val themeSurface get() = themeFor(c.name).surface
        override val elements get() = "我的日子"
        override val category get() = Category.CUSTOM
        override val isCustom get() = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderReceiver.ensureChannel(this)
        ReminderReceiver.scheduleAll(this)
        CountdownWidgetProvider.refreshAll(this)
        setContent { MaterialTheme { FestivalApp() } }
    }
}

@Composable
fun FestivalApp() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var refreshTick by remember { mutableStateOf(0) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var selected by remember { mutableStateOf<UiEntry?>(null) }
    var editing by remember { mutableStateOf<CustomCountdown?>(null) }

    fun refreshAll() {
        refreshTick++
        CountdownWidgetProvider.refreshAll(context)
        ReminderReceiver.scheduleAll(context)
    }

    val today = LocalDate.now()
    // refreshTick 变化时重算列表；每秒重算一次英雄倒计时
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalDateTime.now()
        }
    }
    val entries: List<UiEntry> = remember(refreshTick) {
        val list = mutableListOf<UiEntry>()
        list += upcomingFestivals(today).map { UiEntry.BuiltIn(it) }
        for (c in store.loadCustoms()) {
            if (!c.isPast(today)) list += UiEntry.Custom(c, c.nextDate(today))
        }
        val pins = store.loadPins()
        list.sortedWith(
            compareByDescending<UiEntry> { it.key in pins }
                .thenBy { it.date },
        )
    }
    val pins = remember(refreshTick) { store.loadPins() }
    // 英雄区规则（和空间一致）：置顶优先 —— 第一个置顶项，否则下一个节日
    val hero = entries.firstOrNull { it.key in pins } ?: entries.firstOrNull()

    when (val s = screen) {
        is Screen.List -> ListScreen(
            entries = entries,
            pins = pins,
            hero = hero,
            now = now,
            today = today,
            store = store,
            onSelect = { selected = it; screen = Screen.Detail },
            onAdd = { editing = null; screen = Screen.Edit },
            onTogglePin = { key ->
                store.togglePin(key)
                refreshAll()
            },
            onRefresh = { refreshAll() },
        )
        is Screen.Detail -> {
            val e = selected
            if (e == null) {
                // 详情页没有选中项时回到列表（用 LaunchedEffect，避免在组合期间写状态）
                LaunchedEffect(Unit) { screen = Screen.List }
            } else {
                DetailScreen(
                    entry = e,
                    store = store,
                    onBack = { screen = Screen.List },
                    onEdit = {
                        if (e is UiEntry.Custom) {
                            editing = e.c
                            screen = Screen.Edit
                        }
                    },
                    onDelete = {
                        if (e is UiEntry.Custom) {
                            store.deleteCustom(e.c.id)
                            refreshAll()
                            screen = Screen.List
                        }
                    },
                    onChanged = { refreshAll() },
                )
            }
        }
        is Screen.Edit -> EditScreen(
            existing = editing,
            store = store,
            onDone = { refreshAll(); screen = Screen.List },
            onCancel = { screen = Screen.List },
        )
    }
}

sealed class Screen {
    object List : Screen()
    object Detail : Screen()
    object Edit : Screen()
}

/** 下一条提醒的完整句子（空间同款），没有符合条件的提醒时返回 null。 */
fun nextReminderText(entry: UiEntry, today: LocalDate, store: Store): String? {
    val days = entry.daysFrom(today)
    if (days > 3 && store.reminderEnabled(3)) {
        val d = entry.date.minusDays(3)
        return "下一条提醒：${d.format(SHORT_DATE_FMT)}提醒你${entry.name}（提前3天）——${reminderText(entry.name, 3)}"
    }
    if (days >= 1 && store.reminderEnabled(1)) {
        val d = entry.date.minusDays(1)
        return "下一条提醒：${d.format(SHORT_DATE_FMT)}提醒你${entry.name}（提前1天）——${reminderText(entry.name, 1)}"
    }
    if (days == 0L) return "就是今天：${reminderText(entry.name, 1)}"
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    entries: List<UiEntry>,
    pins: Set<String>,
    hero: UiEntry?,
    now: LocalDateTime,
    today: LocalDate,
    store: Store,
    onSelect: (UiEntry) -> Unit,
    onAdd: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var remind3 by remember { mutableStateOf(store.reminderEnabled(3)) }
    var remind1 by remember { mutableStateOf(store.reminderEnabled(1)) }
    var checklistTick by remember { mutableStateOf(0) }
    val filtered = entries.filter {
        (query.isBlank() || it.name.contains(query)) &&
            (category == null || it.category.label == category)
    }

    // 整页背景：跟英雄节日主题走的 165 度渐变（空间同款），不再是白底
    val accent = hero?.let { hex(it.themeAccent) } ?: Color(0xFFC2260F)
    val accent2 = hero?.let { hex(it.themeAccent2) } ?: GOLD
    val accent3 = hero?.let { hex(it.themeAccent3) } ?: accent2
    val bg = hero?.let { hex(it.themeBg) } ?: Color.White
    val surface = hero?.let { hex(it.themeSurface) } ?: Color.White
    val pageBrush = Brush.linearGradient(listOf(bg, surface, Color.White))

    Scaffold(
        containerColor = Color.Transparent,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBrush)
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 空间没有标题栏，第一行是今天的日期
            item {
                Text(
                    "今天是 ${today.format(TODAY_FMT)}",
                    color = Color.DarkGray, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            // (1) 大圆角英雄卡片
            if (hero != null) {
                item {
                    HeroCard(
                        hero = hero,
                        now = now,
                        pinned = hero.key in pins,
                        onTogglePin = { onTogglePin(hero.key) },
                        onShare = {
                            shareCard(context, hero, hero.daysFrom(today))
                            Toast.makeText(context, "分享卡片已保存到相册", Toast.LENGTH_SHORT).show()
                        },
                        onClick = { onSelect(hero) },
                    )
                }
                // (2) 提醒卡片：药丸式开关 + 下一条提醒完整句子
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("提前提醒", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillToggle(
                                    label = "提前3天",
                                    checked = remind3,
                                    accent = accent,
                                    onClick = {
                                        remind3 = !remind3
                                        store.setReminderEnabled(3, remind3)
                                        onRefresh()
                                    },
                                )
                                PillToggle(
                                    label = "提前1天",
                                    checked = remind1,
                                    accent = accent,
                                    onClick = {
                                        remind1 = !remind1
                                        store.setReminderEnabled(1, remind1)
                                        onRefresh()
                                    },
                                )
                            }
                            val next = nextReminderText(hero, today, store)
                            if (next != null) {
                                Text(next, color = Color.DarkGray, fontSize = 13.sp)
                            } else {
                                Text("提醒已关闭，或已到节日当天。", color = Color.Gray, fontSize = 13.sp)
                            }
                            Text("提醒是本地通知，到点由手机自己弹出，不用联网。", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
                // (3) 准备清单卡片：进度条 + 按节日定制的清单 + 自加项 + 提醒计划
                item {
                    val checklistKey = if (hero.isCustom) hero.key else hero.name
                    val defaultItems = checklistFor(hero.name)
                    val allItems = remember(checklistTick) { defaultItems + store.loadExtraChecklistItems(checklistKey) }
                    val checked = store.loadChecklist(checklistKey)
                    val done = allItems.count { it in checked }
                    var newItem by remember { mutableStateOf("") }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("准备清单（$done/${allItems.size}）", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            LinearProgressIndicator(
                                progress = if (allItems.isEmpty()) 0f else done.toFloat() / allItems.size,
                                modifier = Modifier.fillMaxWidth(),
                                color = accent,
                                trackColor = hex(hero.themeBg),
                            )
                            for (item in allItems) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = item in checked,
                                        onCheckedChange = {
                                            store.toggleChecklistItem(checklistKey, item)
                                            checklistTick++
                                            onRefresh()
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = accent),
                                    )
                                    Text(item)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newItem,
                                    onValueChange = { newItem = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("加一项…") },
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = accent, cursorColor = accent,
                                        focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                                    ),
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (newItem.isNotBlank()) {
                                            store.addExtraChecklistItem(checklistKey, newItem.trim())
                                            newItem = ""
                                            checklistTick++
                                            onRefresh()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                ) { Text("添加") }
                            }
                            Text("提醒计划", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("提前 3 天：${reminderText(hero.name, 3)}", color = Color.DarkGray, fontSize = 13.sp)
                            Text("提前 1 天：${reminderText(hero.name, 1)}", color = Color.DarkGray, fontSize = 13.sp)
                        }
                    }
                }
            }
            // (4) 搜索 + 添加倒计时（药丸按钮，没有悬浮 + 按钮）
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("搜索节日…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = accent,
                            focusedLabelColor = accent,
                            cursorColor = accent,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                        ),
                    )
                    Button(
                        onClick = onAdd,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("添加倒计时")
                    }
                }
            }
            // (5) 分类药丸：换行排列，选中填主色，未选中白底灰字，不横向滚动
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (cat in listOf<String?>(null, "法定假日", "传统节日")) {
                            CategoryPill(cat, category, accent) { category = cat }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (cat in listOf<String?>("公历节日", "我的倒计时")) {
                            CategoryPill(cat, category, accent) { category = cat }
                        }
                    }
                }
            }
            // (6) 透明分隔行列表（不是白卡片）
            items(filtered, key = { it.key }) { e ->
                FestivalRow(
                    entry = e,
                    pinned = e.key in pins,
                    onSelect = { onSelect(e) },
                    onTogglePin = { onTogglePin(e.key) },
                )
            }
            item {
                Text(
                    "共 ${filtered.size} 个倒计时 · 农历节日日期已核对到 2030 年",
                    color = Color.Gray, fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
            }
        }
    }
}

@Composable
fun CategoryPill(cat: String?, selected: String?, accent: Color, onClick: () -> Unit) {
    val label = cat ?: "全部"
    val isSelected = selected == cat
    OutlinedButton(
        onClick = onClick,
        border = if (isSelected) null else BorderStroke(1.dp, Color.LightGray),
        colors = if (isSelected) ButtonDefaults.outlinedButtonColors(
            containerColor = accent, contentColor = Color.White,
        ) else ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White, contentColor = Color.DarkGray,
        ),
        shape = RoundedCornerShape(24.dp),
    ) { Text(label) }
}

/** 药丸式提醒开关：开启时填节日主色（空间同款）。 */
@Composable
fun PillToggle(label: String, checked: Boolean, accent: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = if (checked) null else BorderStroke(1.dp, Color.LightGray),
        colors = if (checked) ButtonDefaults.outlinedButtonColors(
            containerColor = accent, contentColor = Color.White,
        ) else ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White, contentColor = Color.DarkGray,
        ),
        shape = RoundedCornerShape(24.dp),
    ) { Text(label) }
}

/** 空间同款英雄卡片：徽章 + 衬线大标题 + 元素胶囊 + 场景插画 + 四格倒计时 + 两个药丸按钮。 */
@Composable
fun HeroCard(hero: UiEntry, now: LocalDateTime, pinned: Boolean, onTogglePin: () -> Unit, onShare: () -> Unit, onClick: () -> Unit) {
    val accent = hex(hero.themeAccent)
    val accent2 = hex(hero.themeAccent2)
    val accent3 = hex(hero.themeAccent3)
    val surface = hex(hero.themeSurface)
    val target = hero.date.atStartOfDay()
    val seconds = java.time.Duration.between(now, target).seconds.coerceAtLeast(0)
    val d = seconds / 86400
    val h = (seconds % 86400) / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val days = hero.daysFrom(LocalDate.now())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = surface),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("下一个节日 · ${hero.category.label}", color = Color.Gray, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .background(accent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        when {
                            days == 0L -> "就是今天"
                            days == 1L -> "明天"
                            else -> "还有 $days 天"
                        },
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                MotifIcon(hero.motif, accent, 44.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    hero.name,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = accent,
                    maxLines = 1,
                )
            }
            Text(
                "${hero.date.format(DATE_WEEK_FMT)} · ${hero.sub} · ${hero.desc}",
                color = Color.DarkGray, fontSize = 14.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (part in hero.elements.split(" · ")) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, accent2, RoundedCornerShape(12.dp))
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text(part, color = accent, fontSize = 12.sp) }
                }
            }
            // 专属场景插画
            SceneIllustration(
                scene = sceneFor(hero.name),
                accent = accent,
                accent2 = accent2,
                accent3 = accent3,
                bg = hex(hero.themeBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(340f / 230f)
                    .background(
                        Brush.linearGradient(listOf(hex(hero.themeBg), surface)),
                        RoundedCornerShape(16.dp),
                    ),
            )
            // 四格倒计时，每格带金色顶边
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((num, label) in listOf(d to "天", h to "小时", m to "分钟", s to "秒")) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(GOLD, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                        )
                        Text("$num", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = accent)
                        Text(label, color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTogglePin,
                    modifier = Modifier.fillMaxWidth(),
                    border = if (pinned) null else BorderStroke(1.dp, accent),
                    colors = if (pinned) ButtonDefaults.outlinedButtonColors(
                        containerColor = accent, contentColor = Color.White,
                    ) else ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White, contentColor = accent,
                    ),
                    shape = RoundedCornerShape(24.dp),
                ) { Text(if (pinned) "已置顶" else "置顶这个节日", maxLines = 1) }
                Button(
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("生成分享卡片", maxLines = 1)
                }
            }
        }
    }
}

/** 透明分隔行：日期方块 + 图标徽章 + 分类标签 + 右侧「N / 天后」+ 箭头。 */
@Composable
fun FestivalRow(entry: UiEntry, pinned: Boolean, onSelect: () -> Unit, onTogglePin: () -> Unit) {
    val accent = hex(entry.themeAccent)
    val days = entry.daysFrom(LocalDate.now())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 日期方块：数字靠左，图标徽章挂在右上角外面，绝不挡住数字
            Box {
                Column(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, hex(entry.themeBg), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("${entry.date.dayOfMonth}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text("${entry.date.monthValue}月", color = Color.Gray, fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(accent, CircleShape)
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .padding(3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MotifIcon(entry.motif, Color.White, 14.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        entry.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        fontFamily = FontFamily.Serif,
                        color = accent,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(hex(entry.themeBg), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) { Text(entry.category.label, color = Color.DarkGray, fontSize = 11.sp) }
                    if (pinned) {
                        Spacer(Modifier.width(6.dp))
                        Text("置顶", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "${entry.date.format(DATE_FMT)} · ${entry.sub}",
                    color = Color.Gray, fontSize = 13.sp,
                )
                Text(
                    entry.desc,
                    color = Color.Gray, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when {
                        days == 0L -> "今天"
                        days == 1L -> "明天"
                        else -> "$days"
                    },
                    fontWeight = FontWeight.Bold, color = accent, fontSize = 20.sp,
                )
                if (days > 1L) Text("天后", color = Color.Gray, fontSize = 11.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
            IconButton(onClick = onTogglePin) {
                Icon(
                    Icons.Default.PushPin,
                    contentDescription = if (pinned) "取消置顶" else "置顶",
                    tint = if (pinned) accent else Color.LightGray,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    entry: UiEntry,
    store: Store,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val days = entry.daysFrom(LocalDate.now())
    val accent = hex(entry.themeAccent)
    val checklistKey = if (entry.isCustom) entry.key else entry.name
    val defaultItems = checklistFor(entry.name)
    val extraItems = store.loadExtraChecklistItems(checklistKey)
    var checked by remember { mutableStateOf(store.loadChecklist(checklistKey)) }
    var newItem by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    val allItems = remember(refresh) { defaultItems + store.loadExtraChecklistItems(checklistKey) }
    val done = allItems.count { it in checked }

    Scaffold(
        containerColor = hex(entry.themeBg),
        topBar = {
            TopAppBar(
                title = { Text(entry.name, color = accent, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    OutlinedButton(onClick = onBack) { Text("‹ 返回") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = hex(entry.themeBg)),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.linearGradient(listOf(hex(entry.themeBg), hex(entry.themeSurface))),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MotifIcon(entry.motif, accent, 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(entry.name, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = accent)
                        }
                        Text(
                            when {
                                days == 0L -> "就是今天！"
                                days == 1L -> "明天，还有 1 天"
                                else -> "还有 $days 天"
                            },
                            fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        )
                        Text("${entry.date.format(DATE_WEEK_FMT)} · ${entry.sub}")
                        Text(entry.desc, color = Color.DarkGray)
                        Text("代表元素：${entry.elements}", color = Color.Gray)
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("提前提醒", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("提前 3 天：${reminderText(entry.name, 3)}")
                        Text("提前 1 天：${reminderText(entry.name, 1)}")
                        Text("提醒在 App 里开关，到点由手机本地通知弹出。", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("准备清单（$done/${allItems.size}）", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        LinearProgressIndicator(
                            progress = if (allItems.isEmpty()) 0f else done.toFloat() / allItems.size,
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                            trackColor = hex(entry.themeBg),
                        )
                        for (item in allItems) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item in checked,
                                    onCheckedChange = {
                                        store.toggleChecklistItem(checklistKey, item)
                                        checked = store.loadChecklist(checklistKey)
                                        onChanged()
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = accent),
                                )
                                Text(item)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newItem,
                                onValueChange = { newItem = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("加一项…") },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedIndicatorColor = accent, cursorColor = accent,
                                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                                ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newItem.isNotBlank()) {
                                        store.addExtraChecklistItem(checklistKey, newItem.trim())
                                        newItem = ""
                                        refresh++
                                        onChanged()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                            ) { Text("添加") }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            shareCard(context, entry, days)
                            Toast.makeText(context, "分享卡片已保存到相册", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("生成分享卡片")
                    }
                    if (entry.isCustom) {
                        OutlinedButton(onClick = onEdit) { Text("编辑") }
                        OutlinedButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Text("删除")
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** 生成 1080×1920 分享卡片，保存到相册并分享。 */
fun shareCard(context: Context, entry: UiEntry, days: Long) {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bg = android.graphics.Color.parseColor(entry.themeBg)
    canvas.drawColor(bg)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = android.graphics.Color.parseColor(entry.themeAccent)
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textSize = 120f
    canvas.drawText(entry.name, 90f, 480f, paint)
    paint.textSize = 220f
    canvas.drawText(if (days == 0L) "今天" else "还有 $days 天", 90f, 760f, paint)
    paint.textSize = 56f
    paint.color = android.graphics.Color.DKGRAY
    canvas.drawText(entry.date.format(DATE_FMT), 90f, 880f, paint)
    canvas.drawText(entry.elements, 90f, 980f, paint)
    paint.textSize = 48f
    paint.color = android.graphics.Color.GRAY
    canvas.drawText("节日倒计时", 90f, 1780f, paint)

    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "节日倒计时_${entry.name}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/节日倒计时")
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
    resolver.openOutputStream(uri)?.use { out ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
    }
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "分享 ${entry.name} 倒计时"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    existing: CustomCountdown?,
    store: Store,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableStateOf(existing?.let { LocalDate.parse(it.date) } ?: LocalDate.now()) }
    var repeat by remember { mutableStateOf(existing?.repeatYearly ?: true) }
    var isLunar by remember { mutableStateOf(existing?.isLunar ?: false) }
    var lunarMonth by remember { mutableStateOf(existing?.lunarMonth ?: 1) }
    var lunarDay by remember { mutableStateOf(existing?.lunarDay ?: 1) }
    var lunarLeap by remember { mutableStateOf(existing?.lunarLeap ?: false) }
    var monthMenu by remember { mutableStateOf(false) }
    var dayMenu by remember { mutableStateOf(false) }
    val accent = Color(0xFFC2260F)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(if (existing == null) "添加倒计时" else "编辑倒计时") })
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("名字（比如：妈妈生日、去旅行）") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("备注（可选）") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("每年重复")
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = repeat, onCheckedChange = { repeat = it })
                    Spacer(Modifier.width(16.dp))
                    Text("农历日期")
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = isLunar, onCheckedChange = { isLunar = it })
                }
                if (isLunar) {
                    Text("农历生日每年会自动换算成当年的公历日期。")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            OutlinedButton(onClick = { monthMenu = true }) {
                                Text(LunarCalendar.LUNAR_MONTH_NAMES[lunarMonth - 1])
                            }
                            DropdownMenu(expanded = monthMenu, onDismissRequest = { monthMenu = false }) {
                                LunarCalendar.LUNAR_MONTH_NAMES.forEachIndexed { i, label ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = { lunarMonth = i + 1; monthMenu = false },
                                    )
                                }
                            }
                        }
                        Box {
                            OutlinedButton(onClick = { dayMenu = true }) {
                                Text("$lunarDay 日")
                            }
                            DropdownMenu(expanded = dayMenu, onDismissRequest = { dayMenu = false }) {
                                (1..30).forEach { d ->
                                    DropdownMenuItem(
                                        text = { Text("$d 日") },
                                        onClick = { lunarDay = d; dayMenu = false },
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("闰月")
                            Switch(checked = lunarLeap, onCheckedChange = { lunarLeap = it })
                        }
                    }
                } else {
                    OutlinedButton(onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                            date.year, date.monthValue - 1, date.dayOfMonth,
                        ).show()
                    }) { Text("选择日期：${date.format(DATE_FMT)}") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            val solarDate = if (isLunar) {
                                LunarCalendar.lunarToSolarLenient(date.year, lunarMonth, lunarDay, lunarLeap)
                                    ?: date
                            } else date
                            val c = CustomCountdown(
                                id = existing?.id ?: System.currentTimeMillis(),
                                name = name.trim(),
                                note = note.trim(),
                                date = solarDate.toString(),
                                repeatYearly = repeat,
                                isLunar = isLunar,
                                lunarMonth = if (isLunar) lunarMonth else null,
                                lunarDay = if (isLunar) lunarDay else null,
                                lunarLeap = lunarLeap,
                            )
                            if (existing == null) store.addCustom(c) else store.updateCustom(c)
                            onDone()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                    ) { Text("保存") }
                    OutlinedButton(onClick = onCancel) { Text("取消") }
                }
            }
        }
    }
}

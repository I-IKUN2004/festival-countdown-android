package com.ikun.festivalcountdown

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import kotlinx.coroutines.launch

fun hex(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
private val DATE_WEEK_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)
private val TODAY_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)
private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
private val GOLD = Color(0xFFD9A441)
/** 空间 light 主题的正文 / dim 色（theme.css）。 */
private val TEXT = Color(0xFF1F1B16)
private val DIM = Color(0xFF8A7F70)

/** accent+38（1px 边框，透明度 0x38）。 */
private fun Color.border() = copy(alpha = 0x38 / 255f)

/** 列表行/提醒行用的各自节日主题色（浅色用 accent）。 */
private fun UiEntry.ea(): Color = hex(themeAccent)

/** 列表行：名字长度分档（空间 h1 规则）。 */
private fun titleSizeFor(name: String) = when {
    name.length <= 3 -> 48.sp
    name.length <= 5 -> 34.sp
    name.length <= 8 -> 28.sp
    else -> 24.sp
}

private fun titleIconSizeFor(name: String) = when {
    name.length <= 3 -> 42.dp
    name.length <= 5 -> 32.dp
    else -> 28.dp
}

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
    var selected by remember { mutableStateOf<UiEntry?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomCountdown?>(null) }
    var shareTarget by remember { mutableStateOf<Pair<UiEntry, Bitmap>?>(null) }
    var deleteTarget by remember { mutableStateOf<UiEntry?>(null) }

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
    val pastCustoms: List<Pair<CustomCountdown, LocalDate>> = remember(refreshTick) {
        store.loadCustoms().filter { it.isPast(today) }
            .map { it to it.nextDate(today) }
            .sortedBy { it.second }
    }
    val pins = remember(refreshTick) { store.loadPins() }
    // 英雄区规则（和空间一致）：选中的 > 第一个置顶项 > 下一个节日
    val defaultHero = entries.firstOrNull { it.key in pins } ?: entries.firstOrNull()
    val hero = selected?.takeIf { s -> entries.any { it.key == s.key } } ?: defaultHero
    // 弹窗配色随英雄主题走（空间 surface/bg/accent）
    val dialogSurface = hero?.let { hex(it.themeSurface) } ?: Color(0xFFFFFDF8)
    val dialogBg = hero?.let { hex(it.themeBg) } ?: Color(0xFFFAF6EF)
    val dialogAccent = hero?.let { hex(it.themeAccent) } ?: Color(0xFFC2260F)

    ListScreen(
        entries = entries,
        pins = pins,
        hero = hero,
        defaultHero = defaultHero,
        pastCustoms = pastCustoms,
        now = now,
        today = today,
        store = store,
        onPickHero = { selected = it },
        onClearSelection = { selected = null },
        onAdd = { showAdd = true },
        onEditCustom = { editing = it },
        onDeleteCustom = { deleteTarget = it },
        onTogglePin = { key ->
            store.togglePin(key)
            refreshAll()
        },
        onRefresh = { refreshAll() },
        onShare = { e -> shareTarget = e to makeShareBitmap(e, e.daysFrom(today)) },
    )

    if (showAdd || editing != null) {
        EditDialog(
            existing = editing,
            store = store,
            surface = dialogSurface,
            bg = dialogBg,
            accent = dialogAccent,
            onDone = { showAdd = false; editing = null; refreshAll() },
            onDismiss = { showAdd = false; editing = null },
        )
    }
    val st = shareTarget
    if (st != null) {
        SharePreviewDialog(
            entry = st.first,
            bitmap = st.second,
            surface = dialogSurface,
            accent = dialogAccent,
            onDismiss = { shareTarget = null },
            onShare = {
                val uri = saveShareBitmap(context, st.second, st.first.name)
                if (uri != null) shareBitmapUri(context, uri)
            },
            onDownload = {
                val uri = saveShareBitmap(context, st.second, st.first.name)
                if (uri != null) Toast.makeText(context, "已保存到相册", Toast.LENGTH_SHORT).show()
            },
        )
    }
    val dt = deleteTarget
    if (dt != null && dt is UiEntry.Custom) {
        DeleteConfirmDialog(
            entry = dt,
            surface = dialogSurface,
            accent = dialogAccent,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                store.deleteCustom(dt.c.id)
                deleteTarget = null
                refreshAll()
            },
        )
    }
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    entries: List<UiEntry>,
    pins: Set<String>,
    hero: UiEntry?,
    defaultHero: UiEntry?,
    pastCustoms: List<Pair<CustomCountdown, LocalDate>>,
    now: LocalDateTime,
    today: LocalDate,
    store: Store,
    onPickHero: (UiEntry) -> Unit,
    onClearSelection: () -> Unit,
    onAdd: () -> Unit,
    onEditCustom: (CustomCountdown) -> Unit,
    onDeleteCustom: (UiEntry) -> Unit,
    onTogglePin: (String) -> Unit,
    onRefresh: () -> Unit,
    onShare: (UiEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var remind3 by remember { mutableStateOf(store.reminderEnabled(3)) }
    var remind1 by remember { mutableStateOf(store.reminderEnabled(1)) }
    val filtered = entries.filter {
        (query.isBlank() || it.name.contains(query)) &&
            (category == null || it.category.label == category)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    // 整页背景：165 度渐变 bg → bg2（58%）→ bg（空间同款）；App 主题表没有 bg2，用 bg 向 accent 靠 22% 近似
    val accent = hero?.let { hex(it.themeAccent) } ?: Color(0xFFC2260F)
    val accent2 = hero?.let { hex(it.themeAccent2) } ?: GOLD
    val accent3 = hero?.let { hex(it.themeAccent3) } ?: accent2
    val bg = hero?.let { hex(it.themeBg) } ?: Color.White
    val surface = hero?.let { hex(it.themeSurface) } ?: Color.White
    val bg2 = lerp(bg, accent, 0.22f)
    val pageBrush = Brush.linearGradient(
        0f to bg,
        0.58f to bg2,
        1f to bg,
        start = Offset(0f, 0f),
        end = Offset(0f, Float.POSITIVE_INFINITY),
    )
    val pickHero = { e: UiEntry ->
        onPickHero(e)
        scope.launch { listState.animateScrollToItem(0) }
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(pageBrush)
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 64.dp),
        ) {
            // 今天日期行：上边距 20dp、14sp dim
            item {
                Text(
                    "今天是 ${today.format(TODAY_FMT)}",
                    color = DIM, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
            // (1) 英雄卡片
            if (hero != null) {
                item {
                    Box(Modifier.padding(top = 12.dp)) {
                        HeroCard(
                            hero = hero,
                            pinned = hero.key in pins,
                            isDefaultHero = hero == defaultHero,
                            defaultIsPinned = defaultHero?.key in pins,
                            now = now,
                            onTogglePin = { onTogglePin(hero.key) },
                            onShare = { onShare(hero) },
                            onBackToDefault = {
                                onClearSelection()
                                scope.launch { listState.animateScrollToItem(0) }
                            },
                        )
                    }
                }
                // (2) 提醒卡片
                item {
                    Box(Modifier.padding(top = 16.dp)) {
                        ReminderCard(
                            entries = entries,
                            hero = hero,
                            today = today,
                            store = store,
                            accent = accent,
                            surface = surface,
                            remind3 = remind3,
                            remind1 = remind1,
                            onToggle3 = {
                                remind3 = !remind3
                                store.setReminderEnabled(3, remind3)
                                onRefresh()
                            },
                            onToggle1 = {
                                remind1 = !remind1
                                store.setReminderEnabled(1, remind1)
                                onRefresh()
                            },
                            onAck = { onRefresh() },
                        )
                    }
                }
                // (3) 准备清单卡片
                item {
                    Box(Modifier.padding(top = 16.dp)) {
                        ChecklistCard(
                            hero = hero,
                            today = today,
                            store = store,
                            accent = accent,
                            surface = surface,
                            bg = bg,
                            onRefresh = onRefresh,
                        )
                    }
                }
            }
            // (4) 搜索 + 添加倒计时
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, accent.border(), RoundedCornerShape(50))
                            .background(surface, RoundedCornerShape(50)),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, color = TEXT),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        decorationBox = { inner ->
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = DIM, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.weight(1f)) {
                                    if (query.isEmpty()) Text("搜索节日，比如：春节", fontSize = 16.sp, color = DIM)
                                    inner()
                                }
                            }
                        },
                    )
                    Button(
                        onClick = onAdd,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("添加倒计时", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
            // (5) 分类 pills：5 个换行排列
            item {
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (cat in listOf<String?>(null, "法定假日", "传统节日", "公历节日", "我的倒计时")) {
                        val isSelected = category == cat
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) accent else surface, RoundedCornerShape(50))
                                .border(1.dp, if (isSelected) Color.Transparent else accent.border(), RoundedCornerShape(50))
                                .clickable { category = cat }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                cat ?: "全部",
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Color.White else DIM,
                            )
                        }
                    }
                }
            }
            // (6) 节日列表
            if (filtered.isEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("这里还没有倒计时", fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT)
                        Text(
                            if (category == "我的倒计时") "还没有添加过倒计时" else "换个分类或搜索词试试",
                            fontSize = 14.sp, color = DIM,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        if (category == "我的倒计时") {
                            Button(
                                onClick = onAdd,
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                modifier = Modifier.padding(top = 16.dp),
                            ) {
                                Text("添加我的倒计时", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, e -> e.key }) { index, e ->
                    Box(Modifier.padding(top = if (index == 0) 8.dp else 0.dp)) {
                        FestivalRow(
                            entry = e,
                            pinned = e.key in pins,
                            isHero = e.key == hero?.key,
                            screenWidthDp = screenWidthDp,
                            pageAccent = accent,
                            pageBg = bg,
                            onSelect = { pickHero(e) },
                            onTogglePin = { onTogglePin(e.key) },
                            onEdit = if (e is UiEntry.Custom) ({ onEditCustom(e.c) }) else null,
                            onDelete = if (e.isCustom) ({ onDeleteCustom(e) }) else null,
                        )
                    }
                }
            }
            // (7) 已过自定义区：仅有已过项且分类为全部/我的倒计时时出现
            if (pastCustoms.isNotEmpty() && (category == null || category == Category.CUSTOM.label)) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 32.dp)) {
                        Text("已经过啦", fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = DIM)
                        Column(Modifier.padding(top = 4.dp).alpha(0.7f)) {
                            for ((index, pair) in pastCustoms.withIndex()) {
                                val (c, pastDate) = pair
                                val daysPast = ChronoUnit.DAYS.between(pastDate, today)
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT)
                                    Text(
                                        "${pastDate.format(DATE_FMT)} · 已过 $daysPast 天",
                                        fontSize = 14.sp, color = DIM,
                                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                                    )
                                    IconButton(onClick = { onEditCustom(c) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = DIM, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteCustom(UiEntry.Custom(c, pastDate)) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "删除", tint = DIM, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (index < pastCustoms.lastIndex) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(accent.border()))
                                }
                            }
                        }
                    }
                }
            }
            // (8) 页脚
            item {
                Text(
                    "农历节日日期按 2026–2028 年历法核对；法定假日指节日当天，具体放假与调休以当年官方安排为准。",
                    fontSize = 12.sp, color = DIM, lineHeight = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }
        }
    }
}

/** 提醒开关药丸：12sp、左右 12dp 上下 4dp、全圆角。 */
@Composable
fun ReminderToggle(label: String, checked: Boolean, accent: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = if (checked) null else BorderStroke(1.dp, accent.border()),
        colors = if (checked) ButtonDefaults.outlinedButtonColors(
            containerColor = accent, contentColor = Color.White,
        ) else ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White, contentColor = DIM,
        ),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(label, fontSize = 12.sp, fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** 提醒卡片：标题 + Bell + 两个开关 + 进行中列表 / 下一条提醒文案。 */
@Composable
fun ReminderCard(
    entries: List<UiEntry>,
    hero: UiEntry,
    today: LocalDate,
    store: Store,
    accent: Color,
    surface: Color,
    remind3: Boolean,
    remind1: Boolean,
    onToggle3: () -> Unit,
    onToggle1: () -> Unit,
    onAck: () -> Unit,
) {
    // 进行中：仅 days≤3 的节日，days≤1 按提前1天档、否则按提前3天档，且未 ack、开关开启
    val active = entries.filter { e ->
        val d = e.daysFrom(today)
        if (d !in 0..3) false
        else {
            val m = if (d <= 1) 1 else 3
            store.reminderEnabled(m) && !store.isReminderAcked(e.key, m)
        }
    }.sortedBy { it.date }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.border()),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("提前提醒", fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderToggle(label = "提前3天", checked = remind3, accent = accent, onClick = onToggle3)
                    ReminderToggle(label = "提前1天", checked = remind1, accent = accent, onClick = onToggle1)
                }
            }
            if (active.isEmpty()) {
                val next = nextReminderText(hero, today, store)
                Text(
                    next ?: "提醒已全部关闭，打开上面的开关就会在节日临近时提醒你。",
                    color = DIM, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (e in active) {
                        val d = e.daysFrom(today)
                        val m = if (d <= 1) 1 else 3
                        val ea = e.ea()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ea.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(32.dp).background(ea, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                MotifIcon(e.motif, Color.White, 17.dp)
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${e.name}${when {
                                            d == 0L -> "就是今天"
                                            d == 1L -> "就是明天"
                                            else -> "还有 $d 天"
                                        }}",
                                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ea,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text("提前${m}天提醒", fontSize = 12.sp, color = DIM)
                                }
                                Text(
                                    reminderText(e.name, m),
                                    fontSize = 14.sp, color = TEXT,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = { store.ackReminder(e.key, m); onAck() },
                                border = BorderStroke(1.dp, accent.border()),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = surface, contentColor = TEXT,
                                ),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text("知道了", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 准备清单卡片：标题 + 计数 + 进度条 + 清单行 + 添加行 + 提醒计划。 */
@Composable
fun ChecklistCard(
    hero: UiEntry,
    today: LocalDate,
    store: Store,
    accent: Color,
    surface: Color,
    bg: Color,
    onRefresh: () -> Unit,
) {
    val checklistKey = if (hero.isCustom) hero.key else hero.name
    val defaultItems = checklistFor(hero.name)
    var tick by remember { mutableStateOf(0) }
    val extraItems = remember(tick) { store.loadExtraChecklistItems(checklistKey) }
    val allItems = defaultItems + extraItems
    val checked = store.loadChecklist(checklistKey)
    val done = allItems.count { it in checked }
    var newItem by remember { mutableStateOf("") }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.border()),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "${hero.name}准备清单",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT,
                    modifier = Modifier.weight(1f),
                )
                Text("已完成 $done/${allItems.size}", fontSize = 14.sp, color = DIM)
            }
            LinearProgressIndicator(
                progress = { if (allItems.isEmpty()) 0f else done.toFloat() / allItems.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = accent.copy(alpha = 0.22f),
            )
            Column(Modifier.padding(top = 12.dp)) {
                for ((index, item) in allItems.withIndex()) {
                    val isDone = item in checked
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                store.toggleChecklistItem(checklistKey, item)
                                tick++
                                onRefresh()
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .border(2.dp, if (isDone) accent else accent.copy(alpha = 0.66f), CircleShape)
                                .background(if (isDone) accent else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDone) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            item,
                            fontSize = 16.sp,
                            color = if (isDone) DIM else TEXT,
                            modifier = Modifier.weight(1f),
                            style = if (isDone) TextStyle(textDecoration = TextDecoration.LineThrough) else TextStyle.Default,
                        )
                        if (item in extraItems) {
                            IconButton(
                                onClick = { store.removeExtraChecklistItem(checklistKey, item); tick++; onRefresh() },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = DIM, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (index < allItems.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(accent.border()))
                    }
                }
            }
            Row(
                Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = newItem,
                    onValueChange = { newItem = it },
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, accent.border(), RoundedCornerShape(50))
                        .background(bg, RoundedCornerShape(50)),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 16.sp, color = TEXT),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    decorationBox = { inner ->
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (newItem.isEmpty()) Text("再加一样要准备的…", fontSize = 16.sp, color = DIM)
                            inner()
                        }
                    },
                )
                Button(
                    onClick = {
                        if (newItem.isNotBlank()) {
                            store.addExtraChecklistItem(checklistKey, newItem.trim())
                            newItem = ""
                            tick++
                            onRefresh()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
            // 提醒计划
            Column(Modifier.padding(top = 16.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(accent.border()))
                Column(Modifier.padding(top = 12.dp)) {
                    Text("提醒计划", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DIM)
                    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (m in listOf(3, 1)) {
                            val remDate = hero.date.minusDays(m.toLong())
                            val passed = remDate.isBefore(today)
                            val closed = !store.reminderEnabled(m)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "提前${m}天",
                                    fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                    color = if (passed) DIM else accent,
                                    style = if (passed) TextStyle(textDecoration = TextDecoration.LineThrough) else TextStyle.Default,
                                )
                                Text(
                                    "（${remDate.format(SHORT_DATE_FMT)}${if (closed) "，已关闭" else ""}）${reminderText(hero.name, m)}",
                                    fontSize = 14.sp, color = DIM,
                                    modifier = Modifier.padding(start = 2.dp),
                                    style = if (passed) TextStyle(textDecoration = TextDecoration.LineThrough) else TextStyle.Default,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 列表行：日期方块 + 图标徽章（贴在方块外角，绝不挡数字）+ 中间列 + 右侧倒计时 + 外侧按钮。 */
@Composable
fun FestivalRow(
    entry: UiEntry,
    pinned: Boolean,
    isHero: Boolean,
    screenWidthDp: Int,
    pageAccent: Color,
    pageBg: Color,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val ea = entry.ea()
    val days = entry.daysFrom(LocalDate.now())
    val large = screenWidthDp >= 640
    val wide = screenWidthDp >= 420
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 主按钮：100° 渐变（英雄 ea26% / 普通 ea12% → 72% 处透明），英雄另加 1.5dp 内描边
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to ea.copy(alpha = if (isHero) 0.26f else 0.12f),
                                0.72f to Color.Transparent,
                            ),
                        ),
                        RoundedCornerShape(16.dp),
                    )
                    .then(
                        if (isHero) Modifier.border(1.5.dp, ea.copy(alpha = 0.66f), RoundedCornerShape(16.dp))
                        else Modifier,
                    )
                    .clickable { onSelect() }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 日期方块：48dp（大屏 56dp）、圆角 16dp、ea 11% 底
                    Box {
                        Column(
                            modifier = Modifier
                                .size(if (large) 56.dp else 48.dp)
                                .background(ea.copy(alpha = 0.11f), RoundedCornerShape(16.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                "${entry.date.dayOfMonth}",
                                fontSize = if (large) 24.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                color = ea,
                                lineHeight = if (large) 24.sp else 20.sp,
                            )
                            Text(
                                "${entry.date.monthValue}月",
                                fontSize = 12.sp, color = DIM,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        // motif 徽章：24dp 圆、向右上各超出 6dp、2dp 页面底色描边
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(ea, CircleShape)
                                .border(2.dp, pageBg, CircleShape)
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-6).dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            MotifIcon(entry.motif, Color.White, 14.dp)
                        }
                    }
                    // 中间列
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                entry.name,
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = ea,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Box(
                                Modifier
                                    .background(ea.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(entry.category.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ea)
                            }
                            if (pinned) {
                                Row(
                                    Modifier
                                        .background(pageAccent, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("置顶", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                            if (wide) {
                                Text(
                                    entry.elements,
                                    fontSize = 12.sp, color = DIM,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            if (entry.isCustom && entry is UiEntry.Custom && entry.c.repeatYearly) {
                                Icon(Icons.Filled.Repeat, contentDescription = "每年重复", tint = DIM, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            "${entry.date.format(DATE_FMT)} · ${entry.sub}${if (entry.desc.isNotBlank()) " · ${entry.desc}" else ""}",
                            fontSize = 14.sp, color = DIM,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        if (!wide) {
                            Text(
                                entry.elements,
                                fontSize = 12.sp, color = DIM,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    // 右侧倒计时
                    Column(horizontalAlignment = Alignment.End) {
                        if (days == 0L || days == 1L) {
                            Text(
                                if (days == 0L) "今天" else "明天",
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = pageAccent,
                            )
                        } else {
                            Text(
                                "$days",
                                fontSize = if (large) 24.sp else 20.sp,
                                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = ea,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Text("天后", fontSize = 12.sp, color = DIM)
                        }
                    }
                    if (large) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = DIM, modifier = Modifier.size(16.dp))
                    }
                }
            }
            // 外侧按钮：置顶（已置顶 ea 实心、否则 dim 空心），仅自定义有编辑/删除
            IconButton(onClick = onTogglePin, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (pinned) "取消置顶" else "置顶",
                    tint = if (pinned) ea else DIM,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = DIM, modifier = Modifier.size(16.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除", tint = DIM, modifier = Modifier.size(16.dp))
                }
            }
        }
        // 行间 1px accent38 分隔线
        Box(Modifier.fillMaxWidth().height(1.dp).background(pageAccent.border()))
    }
}

/** 空间同款英雄卡片：眉标 + 角标 + 衬线大标题 + 元素胶囊 + 场景插画 + 四格倒计时 + 按钮。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroCard(
    hero: UiEntry,
    pinned: Boolean,
    isDefaultHero: Boolean,
    defaultIsPinned: Boolean?,
    now: LocalDateTime,
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onBackToDefault: () -> Unit,
) {
    val accent = hex(hero.themeAccent)
    val accent2 = hex(hero.themeAccent2)
    val accent3 = hex(hero.themeAccent3)
    val surface = hex(hero.themeSurface)
    val bg = hex(hero.themeBg)
    val target = hero.date.atStartOfDay()
    val seconds = java.time.Duration.between(now, target).seconds.coerceAtLeast(0)
    val d = seconds / 86400
    val h = (seconds % 86400) / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val days = hero.daysFrom(LocalDate.now())
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.border()),
    ) {
        Box {
            // 两层径向光晕（空间同款）：右上 accent 18%、左下 accent2 15%，65% 处淡出
            Box(
                Modifier.matchParentSize().drawBehind {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        Brush.radialGradient(
                            colorStops = arrayOf(0f to accent.copy(alpha = 0.18f), 0.65f to Color.Transparent),
                            center = Offset(w * 0.88f, h * 0.08f),
                            radius = (w * 0.70f + h * 0.90f) / 2f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            colorStops = arrayOf(0f to accent2.copy(alpha = 0.15f), 0.65f to Color.Transparent),
                            center = Offset(w * 0.04f, h * 1.05f),
                            radius = (w * 0.55f + h * 0.70f) / 2f,
                        ),
                    )
                },
            )
            Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                // 顶部行：眉标 + 右上角角标（顺时针转 3°）
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "${when {
                            pinned -> "置顶 · 正在倒数"
                            isDefaultHero -> "下一个节日"
                            else -> "正在倒数"
                        }} · ${hero.category.label}",
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent,
                        modifier = Modifier.weight(1f).padding(top = 8.dp),
                    )
                    Box(
                        Modifier
                            .rotate(3f)
                            .background(accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when {
                                days == 0L -> "就是\n今天"
                                days == 1L -> "就是\n明天"
                                else -> "还有\n$days 天"
                            },
                            fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 18.sp,
                        )
                    }
                }
                // 标题：按名字长度分档
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    MotifIcon(hero.motif, accent, titleIconSizeFor(hero.name))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        hero.name,
                        fontSize = titleSizeFor(hero.name),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
                // 日期行
                Text(
                    "${hero.date.format(DATE_WEEK_FMT)} · ${hero.sub}${if (hero.desc.isNotBlank()) " · ${hero.desc}" else ""}",
                    color = DIM, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
                // 元素标签
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (part in hero.elements.split(" · ")) {
                        Box(
                            Modifier
                                .background(accent.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(part, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                // 专属场景插画：mt 8dp、居中、最大宽 430dp
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    SceneIllustration(
                        scene = sceneFor(hero.name),
                        accent = accent,
                        accent2 = accent2,
                        accent3 = accent3,
                        bg = bg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 430.dp)
                            .aspectRatio(340f / 230f)
                            .background(
                                Brush.linearGradient(listOf(bg, surface)),
                                RoundedCornerShape(16.dp),
                            ),
                    )
                }
                // 四格倒计时；0 天时改显示“{名}快乐！”
                if (days == 0L) {
                    Text(
                        "${hero.name}快乐！",
                        fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = accent,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for ((num, label) in listOf(d to "天", h to "小时", m to "分钟", s to "秒")) {
                            Box(Modifier.weight(1f)) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(listOf(surface, accent.copy(alpha = 0.14f))),
                                            RoundedCornerShape(14.dp),
                                        )
                                        .border(1.dp, accent.border(), RoundedCornerShape(14.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .background(accent2, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                                    )
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-6).dp)
                                                .alpha(0.15f),
                                        ) {
                                            MotifIcon(hero.motif, accent, 30.dp)
                                        }
                                        Column(
                                            Modifier.padding(vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                num.toString().padStart(2, '0'),
                                                fontSize = 36.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = accent,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                            )
                                            Text(
                                                label, fontSize = 12.sp, color = DIM,
                                                modifier = Modifier.padding(top = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // 提示横条（仅 heroDays 为 10/3/1 时出现）
                if (days == 10L || days == 3L || days == 1L) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .background(accent.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${hero.name}只剩 $days 天啦，生成一张主题卡片分享给朋友或设成壁纸吧",
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = accent,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                // 按钮行
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (pinned) {
                        Button(
                            onClick = onTogglePin,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("已置顶", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onTogglePin,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, accent.border()),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = surface, contentColor = accent),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text("置顶这个节日", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, accent.border()),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = surface, contentColor = accent),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("生成分享卡片", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent, maxLines = 1)
                    }
                }
                // 回跳按钮：仅当选中的不是默认英雄时出现
                if (!isDefaultHero) {
                    Text(
                        if (defaultIsPinned == true) "回到置顶节日" else "回到下一个节日",
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent,
                        modifier = Modifier.padding(top = 12.dp).clickable { onBackToDefault() },
                    )
                }
            }
        }
    }
}

/** 弹窗外壳：遮罩全屏黑（表单 45% / 分享 55%），手机贴底、大屏居中，容器最大宽 448dp、圆角 24dp、内边距 20dp。 */
@Composable
fun SpecDialog(
    dimAlpha: Float,
    surface: Color,
    onDismiss: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val wide = LocalConfiguration.current.screenWidthDp >= 640
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.92f).dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) { onDismiss() }
                .navigationBarsPadding(),
            contentAlignment = if (wide) Alignment.Center else Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 448.dp)
                    .heightIn(max = maxH)
                    .background(
                        surface,
                        if (wide) RoundedCornerShape(24.dp)
                        else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    )
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) { }
                    .padding(20.dp),
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()), content = content)
            }
        }
    }
}

/** 添加/编辑表单弹窗。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDialog(
    existing: CustomCountdown?,
    store: Store,
    surface: Color,
    bg: Color,
    accent: Color,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableStateOf(existing?.let { LocalDate.parse(it.date) } ?: today) }
    var repeat by remember { mutableStateOf(existing?.repeatYearly ?: true) }
    var isLunar by remember { mutableStateOf(existing?.isLunar ?: false) }
    var lunarMonth by remember { mutableStateOf(existing?.lunarMonth ?: 1) }
    var lunarDay by remember { mutableStateOf(existing?.lunarDay ?: 1) }
    var lunarLeap by remember { mutableStateOf(existing?.lunarLeap ?: false) }
    var year by remember { mutableStateOf(existing?.let { LocalDate.parse(it.date).year } ?: today.year) }
    var yearText by remember { mutableStateOf(year.toString()) }
    var monthMenu by remember { mutableStateOf(false) }
    var dayMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    @Composable
    fun FieldLabel(text: String) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TEXT, modifier = Modifier.padding(top = 16.dp))
    }

    @Composable
    fun FieldBox(content: @Composable () -> Unit) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .border(1.dp, accent.border(), RoundedCornerShape(12.dp))
                .background(bg, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) { content() }
    }

    @Composable
    fun CheckLine(checked: Boolean, label: String, onToggle: () -> Unit) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(20.dp)
                    .border(2.dp, if (checked) accent else DIM.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .background(if (checked) accent else Color.Transparent, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 14.sp, color = TEXT)
        }
    }

    SpecDialog(dimAlpha = 0.45f, surface = surface, onDismiss = onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (existing == null) "添加倒计时" else "编辑倒计时",
                fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT,
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = DIM, modifier = Modifier.size(20.dp))
            }
        }
        FieldLabel("名字")
        FieldBox {
            BasicTextField(
                value = name,
                onValueChange = { name = it; error = null },
                singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp, color = TEXT),
                decorationBox = { inner ->
                    Box {
                        if (name.isEmpty()) Text("比如：妈妈生日、去成都旅行", fontSize = 16.sp, color = DIM)
                        inner()
                    }
                },
            )
        }
        FieldLabel("备注")
        FieldBox {
            BasicTextField(
                value = note,
                onValueChange = { note = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp, color = TEXT),
                decorationBox = { inner ->
                    Box {
                        if (note.isEmpty()) Text("比如：提前订蛋糕", fontSize = 16.sp, color = DIM)
                        inner()
                    }
                },
            )
        }
        // 日期类型切换
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((lunar, label) in listOf(false to "公历日期", true to "农历生日/纪念日")) {
                val sel = isLunar == lunar
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) accent else Color.Transparent, RoundedCornerShape(50))
                        .border(1.dp, if (sel) Color.Transparent else accent.border(), RoundedCornerShape(50))
                        .clickable {
                            isLunar = lunar
                            if (lunar && existing == null) repeat = true
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 14.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (sel) Color.White else DIM,
                    )
                }
            }
        }
        if (isLunar) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    FieldBox {
                        Box(Modifier.fillMaxWidth().clickable { monthMenu = true }) {
                            Text(LunarCalendar.LUNAR_MONTH_NAMES[lunarMonth - 1], fontSize = 16.sp, color = TEXT)
                        }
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
                Box(Modifier.weight(1f)) {
                    FieldBox {
                        Box(Modifier.fillMaxWidth().clickable { dayMenu = true }) {
                            Text("$lunarDay 日", fontSize = 16.sp, color = TEXT)
                        }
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
            }
            CheckLine(checked = lunarLeap, label = "是闰月（没有闰月的年份按同月算）") { lunarLeap = !lunarLeap }
            if (!repeat) {
                FieldLabel("年份")
                FieldBox {
                    BasicTextField(
                        value = yearText,
                        onValueChange = { v ->
                            yearText = v.filter { it.isDigit() }.take(4)
                            yearText.toIntOrNull()?.let { if (it in 1900..2100) year = it }
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, color = TEXT),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }
            Text(
                "农历日期每年对应的公历日子不同，会自动换算并往后推。",
                fontSize = 12.sp, color = DIM,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            FieldBox {
                Box(
                    Modifier.fillMaxWidth().clickable {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                            date.year, date.monthValue - 1, date.dayOfMonth,
                        ).show()
                    },
                ) {
                    Text(date.format(DATE_FMT), fontSize = 16.sp, color = TEXT)
                }
            }
        }
        CheckLine(checked = repeat, label = "每年重复（生日、纪念日选这个）") { repeat = !repeat }
        val err = error
        if (err != null) {
            Text(err, fontSize = 14.sp, color = accent, modifier = Modifier.padding(top = 12.dp))
        }
        Button(
            onClick = {
                if (name.isBlank()) {
                    error = "请先填写名字"
                    return@Button
                }
                val solarDate = if (isLunar) {
                    LunarCalendar.lunarToSolarLenient(year, lunarMonth, lunarDay, lunarLeap) ?: date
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
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        ) {
            Text("保存", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

/** 分享卡片预览弹窗。 */
@Composable
fun SharePreviewDialog(
    entry: UiEntry,
    bitmap: Bitmap,
    surface: Color,
    accent: Color,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
) {
    SpecDialog(dimAlpha = 0.55f, surface = surface, onDismiss = onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${entry.name}分享卡片",
                fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT,
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = DIM, modifier = Modifier.size(20.dp))
            }
        }
        Image(
            bitmap.asImageBitmap(),
            contentDescription = "${entry.name}分享卡片",
            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
                .heightIn(max = 460.dp)
                .aspectRatio(1080f / 1920f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, accent.border(), RoundedCornerShape(16.dp)),
        )
        Text(
            "1080×1920，可以分享给朋友，也可以下载后设成手机壁纸。",
            fontSize = 12.sp, color = DIM,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onShare,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("分享", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            OutlinedButton(
                onClick = onDownload,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, accent.border()),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = surface, contentColor = TEXT),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, tint = TEXT, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("下载图片", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TEXT)
            }
        }
    }
}

/** 删除确认弹窗。 */
@Composable
fun DeleteConfirmDialog(
    entry: UiEntry,
    surface: Color,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpecDialog(dimAlpha = 0.45f, surface = surface, onDismiss = onDismiss) {
        Text("删除倒计时？", fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, color = TEXT)
        Text(
            "删除后将无法恢复，确定要删除「${entry.name}」吗？",
            fontSize = 14.sp, color = DIM,
            modifier = Modifier.padding(top = 12.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, accent.border()),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = surface, contentColor = TEXT),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Text("取消", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TEXT)
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Text("删除", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

/** 分享卡片：1080×1920 PNG，始终 dark 配色，绝对坐标（shareCard.ts 规范）。 */
fun makeShareBitmap(entry: UiEntry, days: Long): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val accentInt = android.graphics.Color.parseColor(entry.themeAccent)
    val accent2Int = android.graphics.Color.parseColor(entry.themeAccent2)
    val accent3Int = android.graphics.Color.parseColor(entry.themeAccent3)
    val goldInt = android.graphics.Color.parseColor("#D9A441")
    // App 主题表没有 dark 配色：按 dark 方向推算（主色提亮 50% 当 accentDark，底色压暗）
    val darkAccent = androidx.core.graphics.ColorUtils.blendARGB(accentInt, android.graphics.Color.WHITE, 0.5f)
    val darkBg = androidx.core.graphics.ColorUtils.blendARGB(accentInt, android.graphics.Color.BLACK, 0.88f)
    val darkBg2 = androidx.core.graphics.ColorUtils.blendARGB(accentInt, android.graphics.Color.BLACK, 0.78f)
    val cream = android.graphics.Color.parseColor("#FFF8EC")
    val sand = android.graphics.Color.parseColor("#E8DCC4")
    val subGray = android.graphics.Color.parseColor("#CBBFA5")

    // 背景：linearGradient(0,0 → W*0.3,H)：bg2 → bg（55%）→ bg2
    val bgPaint = Paint().apply {
        shader = LinearGradient(0f, 0f, w * 0.3f, h.toFloat(), intArrayOf(darkBg2, darkBg, darkBg2), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    // 顶部光晕：圆心 (540,560)、半径 620，gold+55 → 透明
    val haloPaint = Paint().apply {
        shader = RadialGradient(
            540f, 560f, 620f,
            intArrayOf(withAlpha(goldInt, 0x55), android.graphics.Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), haloPaint)
    // r=300 圆 gold+26 填充、gold+88 3px 描边；r=268 圆 accent+66 2px 描边
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(goldInt, 0x26); style = Paint.Style.FILL }
    canvas.drawCircle(540f, 560f, 300f, ringPaint)
    ringPaint.style = Paint.Style.STROKE
    ringPaint.color = withAlpha(goldInt, 0x88)
    ringPaint.strokeWidth = 3f
    canvas.drawCircle(540f, 560f, 300f, ringPaint)
    ringPaint.color = withAlpha(darkAccent, 0x66)
    ringPaint.strokeWidth = 2f
    canvas.drawCircle(540f, 560f, 268f, ringPaint)

    // 左右灯笼串 4 个
    drawShareLantern(canvas, 150f, 240f, 78f, darkAccent, goldInt)
    drawShareLantern(canvas, 930f, 320f, 64f, darkAccent, goldInt)
    drawShareLantern(canvas, 150f, 560f, 52f, accent3Int, goldInt)
    drawShareLantern(canvas, 930f, 620f, 46f, accent3Int, goldInt)

    // 130 个纸屑/星点（seed 42 确定性伪随机）
    val random = java.util.Random(42)
    val confettiColors = intArrayOf(darkAccent, goldInt, accent3Int, android.graphics.Color.WHITE)
    for (i in 0 until 130) {
        val cx = random.nextFloat() * w
        val cy = random.nextFloat() * h
        val cr = 2f + random.nextFloat() * 4f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = confettiColors[i % confettiColors.size]
            alpha = ((0.25f + random.nextFloat() * 0.55f) * 255f).toInt()
        }
        canvas.drawCircle(cx, cy, cr, paint)
    }

    // 文字全部居中、serif
    val cx = 540f
    shareText(canvas, entry.elements, cx, 300f, 44f, goldInt, bold = true)
    val nameSize = when {
        entry.name.length <= 3 -> 240f
        entry.name.length <= 5 -> 190f
        else -> 150f
    }
    shareText(canvas, entry.name, cx, 660f, nameSize, cream, bold = true)
    if (days == 0L) {
        shareText(canvas, "就是今天", cx, 1020f, 150f, darkAccent, bold = true)
        shareText(canvas, "${entry.name}快乐！", cx, 1160f, 84f, cream, bold = true)
    } else {
        shareText(canvas, "距离它还有", cx, 930f, 56f, sand, bold = false)
        shareText(canvas, "$days", cx, 1260f, 330f, darkAccent, bold = true)
        shareText(canvas, if (days == 1L) "天 · 就是明天" else "天", cx, 1370f, 64f, sand, bold = false)
    }
    shareText(canvas, entry.date.format(DATE_WEEK_FMT), cx, 1540f, 58f, cream, bold = true)
    val subDesc = entry.sub + if (entry.desc.isNotBlank()) " · ${entry.desc}" else ""
    shareText(canvas, subDesc, cx, 1630f, 46f, subGray, bold = false)

    // 底部印章：accent 实底 roundRect(390,1688,300,104,18)，白字 52px
    val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkAccent }
    canvas.drawRoundRect(RectF(390f, 1688f, 690f, 1792f), 18f, 18f, sealPaint)
    shareText(canvas, "节日倒计时", cx, 1759f, 52f, android.graphics.Color.WHITE, bold = true)
    return bmp
}

private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

private fun drawShareLantern(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, gold: Int) {
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = gold; strokeWidth = 3f }
    canvas.drawLine(x, 0f, x, y - r, linePaint)
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    canvas.drawOval(RectF(x - r * 0.82f, y - r, x + r * 0.82f, y + r), bodyPaint)
    val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = gold }
    canvas.drawRect(RectF(x - r * 0.5f, y - r - 7f, x + r * 0.5f, y - r + 7f), capPaint)
    canvas.drawRect(RectF(x - r * 0.5f, y + r - 7f, x + r * 0.5f, y + r + 7f), capPaint)
    for (dx in listOf(-12f, 0f, 12f)) {
        canvas.drawLine(x + dx, y + r + 7f, x + dx, y + r + 74f, linePaint)
    }
}

private fun shareText(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SERIF
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(text, x, y, paint)
}

/** 保存分享卡片 PNG 到相册，返回 Uri。 */
fun saveShareBitmap(context: Context, bmp: Bitmap, name: String): android.net.Uri? {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "${name}倒计时.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/节日倒计时")
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    resolver.openOutputStream(uri)?.use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return uri
}

fun shareBitmapUri(context: Context, uri: android.net.Uri) {
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "分享倒计时卡片"))
}

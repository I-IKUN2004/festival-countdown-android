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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikun.festivalcountdown.data.Category
import com.ikun.festivalcountdown.data.CustomCountdown
import com.ikun.festivalcountdown.data.LunarCalendar
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.UpcomingFestival
import com.ikun.festivalcountdown.data.checklistFor
import com.ikun.festivalcountdown.data.reminderText
import com.ikun.festivalcountdown.data.themeFor
import com.ikun.festivalcountdown.data.upcomingFestivals
import com.ikun.festivalcountdown.widget.CountdownWidgetProvider
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

fun hex(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日")

/** 列表里的一行：内置节日或自己添加的倒计时。 */
sealed class UiEntry {
    abstract val key: String
    abstract val name: String
    abstract val date: LocalDate
    abstract val sub: String
    abstract val desc: String
    abstract val emoji: String
    abstract val themeAccent: String
    abstract val themeBg: String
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
        override val emoji get() = u.festival.theme.emoji
        override val themeAccent get() = u.festival.theme.accent
        override val themeBg get() = u.festival.theme.bg
        override val elements get() = u.festival.theme.elements
        override val category get() = u.festival.category
        override val isCustom get() = false
    }

    data class Custom(val c: CustomCountdown, override val date: LocalDate) : UiEntry() {
        override val key get() = "custom-${c.id}"
        override val name get() = c.name
        override val sub get() = c.subLabel()
        override val desc get() = c.note
        override val emoji get() = "📅"
        override val themeAccent get() = themeFor(c.name).accent
        override val themeBg get() = themeFor(c.name).bg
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
    val hero = entries.firstOrNull()

    when (val s = screen) {
        is Screen.List -> ListScreen(
            entries = entries,
            pins = pins,
            hero = hero,
            now = now,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    entries: List<UiEntry>,
    pins: Set<String>,
    hero: UiEntry?,
    now: LocalDateTime,
    store: Store,
    onSelect: (UiEntry) -> Unit,
    onAdd: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var remind3 by remember { mutableStateOf(store.reminderEnabled(3)) }
    var remind1 by remember { mutableStateOf(store.reminderEnabled(1)) }
    val filtered = entries.filter {
        (query.isBlank() || it.name.contains(query)) &&
            (category == null || it.category.label == category)
    }

    // 改回原来的样式：整屏跟下一个节日的主题走，不再是默认白底 + 紫色 Material 配色，
    // 顶部也不再挂“组件 / 云同步”两个按钮。
    val accent = hero?.let { hex(it.themeAccent) } ?: Color(0xFFC2260F)
    val bg = hero?.let { hex(it.themeBg) } ?: Color.White
    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text("🎉 节日倒计时", fontWeight = FontWeight.Bold, color = accent) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bg,
                    titleContentColor = accent,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = accent,
                contentColor = Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加倒计时")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 下一个节日：实时倒计时，每秒跳动
            if (hero != null) {
                item {
                    val target = hero.date.atStartOfDay()
                    val seconds = java.time.Duration.between(now, target).seconds.coerceAtLeast(0)
                    val d = seconds / 86400
                    val h = (seconds % 86400) / 3600
                    val m = (seconds % 3600) / 60
                    val s = seconds % 60
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(hero) },
                        colors = CardDefaults.cardColors(containerColor = hex(hero.themeBg)),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text("下一个节日", color = Color.Gray, fontSize = 13.sp)
                            Text(
                                "${hero.emoji} ${hero.name}",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = hex(hero.themeAccent),
                            )
                            Text(
                                "${d}天 ${h}时 ${m}分 ${s}秒",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = hex(hero.themeAccent),
                            )
                            Text(hero.date.format(DATE_FMT) + " · " + hero.sub, color = Color.DarkGray)
                            Text(hero.elements, color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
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
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (cat in listOf<String?>(null, "法定假日", "传统节日", "公历节日", "我的倒计时")) {
                        val label = cat ?: "全部"
                        OutlinedButton(
                            onClick = { category = cat },
                            colors = if (category == cat) ButtonDefaults.outlinedButtonColors(
                                containerColor = accent,
                                contentColor = Color.White,
                            ) else ButtonDefaults.outlinedButtonColors(),
                        ) { Text(label) }
                    }
                }
            }
            item {
                Column {
                    Text("提前提醒（只提前 3 天和 1 天）", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("提前 3 天提醒")
                        Spacer(Modifier.width(8.dp))
                        Switch(
                        checked = remind3,
                        onCheckedChange = {
                            remind3 = it
                            store.setReminderEnabled(3, it)
                            onRefresh()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent),
                    )
                        Spacer(Modifier.width(16.dp))
                        Text("提前 1 天提醒")
                        Spacer(Modifier.width(8.dp))
                        Switch(
                        checked = remind1,
                        onCheckedChange = {
                            remind1 = it
                            store.setReminderEnabled(1, it)
                            onRefresh()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent),
                    )
                    }
                    Text(
                        "提醒是本地通知，到点由手机自己弹出，不用联网。",
                        color = Color.Gray, fontSize = 12.sp,
                    )
                }
            }
            items(filtered, key = { it.key }) { e ->
                val days = e.daysFrom(LocalDate.now())
                val pinned = e.key in pins
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(e) },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(e.emoji, fontSize = 28.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(e.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                if (pinned) Text(" 📌置顶", color = hex(e.themeAccent), fontSize = 13.sp)
                            }
                            Text("${e.date.format(DATE_FMT)} · ${e.sub}", color = Color.Gray, fontSize = 13.sp)
                            Text(e.elements, color = Color.Gray, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                when {
                                    days == 0L -> "今天"
                                    days == 1L -> "明天"
                                    else -> "${days}天后"
                                },
                                fontWeight = FontWeight.Bold,
                                color = hex(e.themeAccent),
                                fontSize = 16.sp,
                            )
                            Text(e.category.label, color = Color.Gray, fontSize = 12.sp)
                        }
                        IconButton(onClick = { onTogglePin(e.key) }) {
                            Text(if (pinned) "📌" else "📍", fontSize = 18.sp)
                        }
                    }
                }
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
    val checklistKey = if (entry.isCustom) entry.key else entry.name
    val defaultItems = checklistFor(entry.name)
    val extraItems = store.loadExtraChecklistItems(checklistKey)
    var checked by remember { mutableStateOf(store.loadChecklist(checklistKey)) }
    var newItem by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    val allItems = remember(refresh) { defaultItems + store.loadExtraChecklistItems(checklistKey) }
    val done = allItems.count { it in checked }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(entry.name) },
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
                .background(hex(entry.themeBg))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(20.dp)) {
                        Text("${entry.emoji} ${entry.name}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = hex(entry.themeAccent))
                        Text(
                            when {
                                days == 0L -> "就是今天！"
                                days == 1L -> "明天，还有 1 天"
                                else -> "还有 $days 天"
                            },
                            fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        )
                        Text(entry.date.format(DATE_FMT) + " · " + entry.sub)
                        Text(entry.desc, color = Color.DarkGray)
                        Spacer(Modifier.height(8.dp))
                        Text("代表元素：${entry.elements}", color = Color.Gray)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("提前提醒", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("提前 3 天：${reminderText(entry.name, 3)}")
                        Text("提前 1 天：${reminderText(entry.name, 1)}")
                        Text("提醒在 App 里开关，到点由手机本地通知弹出。", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("准备清单（$done/${allItems.size}）", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        for (item in allItems) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item in checked,
                                    onCheckedChange = {
                                        store.toggleChecklistItem(checklistKey, item)
                                        checked = store.loadChecklist(checklistKey)
                                        onChanged()
                                    },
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
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                if (newItem.isNotBlank()) {
                                    store.addExtraChecklistItem(checklistKey, newItem.trim())
                                    newItem = ""
                                    refresh++
                                    onChanged()
                                }
                            }) { Text("添加") }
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
                        colors = ButtonDefaults.buttonColors(containerColor = hex(entry.themeAccent)),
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
    paint.textSize = 150f
    canvas.drawText(entry.emoji, 90f, 320f, paint)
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
                    ) { Text("保存") }
                    OutlinedButton(onClick = onCancel) { Text("取消") }
                }
            }
        }
    }
}

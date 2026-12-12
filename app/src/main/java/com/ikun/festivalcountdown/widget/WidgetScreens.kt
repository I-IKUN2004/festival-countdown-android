package com.ikun.festivalcountdown.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.ComponentName
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.upcomingFestivals
import java.time.LocalDate

private data class WidgetTarget(val key: String, val label: String)

private data class WidgetStyleOption(
    val key: String,
    val title: String,
    val description: String,
    val preview: String,
)

private val styleOptions = listOf(
    WidgetStyleOption(STYLE_HERO, "主题倒计时", "大卡片展示节日主题、日期、剩余天数和实时时分秒", "圣诞节     17 天后 · 还有 17 天 10:23:45"),
    WidgetStyleOption(STYLE_COMPACT, "极简倒计时", "横向布局，带实时时分秒，适合放在桌面窄位置", "圣诞节     17 · 还有 17 天 10:23:45"),
    WidgetStyleOption(STYLE_LIST, "节日清单", "同时显示最近的 4 个节日或置顶事件", "春节 · 60天后   元宵 · 75天后"),
    WidgetStyleOption(STYLE_SPECIFIC, "指定倒计时", "固定显示你选中的生日、纪念日或节日", "纪念日     32 天后 · 还有 32 天 10:23:45"),
)

private fun widgetTargets(context: Context): List<WidgetTarget> {
    val today = LocalDate.now()
    val items = upcomingFestivals(today).map {
        WidgetTarget(it.festival.key, "${it.festival.name}")
    }.toMutableList()
    Store(context).loadCustoms().forEach { custom ->
        if (!custom.isPast(today)) {
            items += WidgetTarget("custom-${custom.id}", "${custom.name}")
        }
    }
    return items
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigureScreen(
    initial: WidgetConfig,
    onSave: (WidgetConfig) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val targets = remember { widgetTargets(context) }
    var selectedStyle by remember { mutableStateOf(initial.style) }
    var selectedKey by remember {
        mutableStateOf(initial.targetKey.ifBlank { targets.firstOrNull()?.key.orEmpty() })
    }
    var targetMenu by remember { mutableStateOf(false) }
    val selectedTarget = targets.firstOrNull { it.key == selectedKey }

    Scaffold(topBar = { TopAppBar(title = { Text("设置桌面组件") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("选择组件样式", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("同一个 APP 可以添加多个组件，每个组件都能单独配置。", color = Color.Gray, fontSize = 13.sp)
            }
            items(styleOptions.size) { index ->
                val option = styleOptions[index]
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedStyle = option.key },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedStyle == option.key) Color(0xFFFFF1E9) else Color.White,
                    ),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selectedStyle == option.key, onClick = { selectedStyle = option.key })
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(option.title, fontWeight = FontWeight.Bold)
                            Text(option.description, color = Color.Gray, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(option.preview, color = Color(0xFF8A563A), fontSize = 13.sp)
                        }
                    }
                }
            }
            if (selectedStyle == STYLE_SPECIFIC) {
                item {
                    Text("指定显示内容", fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { targetMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedTarget?.label ?: "选择一个倒计时")
                    }
                    DropdownMenu(expanded = targetMenu, onDismissRequest = { targetMenu = false }) {
                        targets.forEach { target ->
                            DropdownMenuItem(
                                text = { Text(target.label) },
                                onClick = { selectedKey = target.key; targetMenu = false },
                            )
                        }
                    }
                    if (targets.isEmpty()) Text("当前还没有可选项目，请先在 APP 中添加倒计时。", color = Color.Gray, fontSize = 12.sp)
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = selectedStyle != STYLE_SPECIFIC || selectedKey.isNotBlank(),
                        onClick = { onSave(WidgetConfig(selectedStyle, selectedKey)) },
                        modifier = Modifier.weight(1f),
                    ) { Text("保存组件") }
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("取消") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val component = remember { ComponentName(context, CountdownWidgetProvider::class.java) }
    val existingCount = remember {
        manager.getAppWidgetIds(component).size
    }
    val canPin = manager.isRequestPinAppWidgetSupported

    Scaffold(topBar = { TopAppBar(title = { Text("桌面组件") }, navigationIcon = {
        OutlinedButton(onClick = onBack) { Text("‹ 返回") }
    }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E8))) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("把节日倒计时放到桌面", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("当前已添加 $existingCount 个组件。每个组件可以独立选择样式和显示内容。", color = Color.DarkGray, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            enabled = canPin,
                            onClick = {
                                val requested = manager.requestPinAppWidget(component, null, null)
                                Toast.makeText(
                                    context,
                                    if (requested) "已向桌面发送添加请求，请在桌面确认" else "当前桌面不支持快速添加，请从桌面小组件列表添加",
                                    Toast.LENGTH_LONG,
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("添加到桌面") }
                    }
                }
            }
            item {
                Text("可添加的组件", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            items(styleOptions.size) { index ->
                val option = styleOptions[index]
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp)) {
                        Text(option.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(option.description, color = Color.Gray, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(option.preview, color = Color(0xFF8A563A))
                    }
                }
            }
            item {
                Text(
                    "也可以在手机桌面长按空白处 → 小组件 → 节日倒计时，拖动到桌面后选择样式。支持多次添加。",
                    color = Color.Gray,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

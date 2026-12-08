package com.ikun.festivalcountdown.sync

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikun.festivalcountdown.data.Store

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncScreen(
    store: Store,
    onBack: () -> Unit,
    onSynced: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsStore = remember(context) { CloudSyncSettingsStore(context) }
    val initial = remember { settingsStore.load() }
    var endpoint by remember { mutableStateOf(initial.endpoint) }
    var secret by remember { mutableStateOf(initial.secret) }
    var status by remember { mutableStateOf("尚未同步。保存连接信息后即可手动备份或恢复。") }
    var busy by remember { mutableStateOf(false) }
    var askRestore by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun saveSettings(): Boolean {
        val cleanEndpoint = endpoint.trim()
        if (!cleanEndpoint.startsWith("https://", ignoreCase = true)) {
            status = "同步地址必须以 https:// 开头。"
            return false
        }
        if (secret.length < 16) {
            status = "同步密钥至少 16 个字符，建议使用随机生成的长密码。"
            return false
        }
        settingsStore.save(cleanEndpoint, secret)
        endpoint = cleanEndpoint
        status = "连接配置已安全保存在本机。"
        return true
    }

    fun runSync(isUpload: Boolean) {
        if (busy || !saveSettings()) return
        busy = true
        status = if (isUpload) "正在加密并上传备份…" else "正在下载并解密备份…"
        val endpointValue = endpoint.trim()
        val secretValue = secret
        Thread {
            val result = runCatching {
                val client = NetlifySyncClient()
                if (isUpload) {
                    client.upload(endpointValue, secretValue, store.exportBackup())
                } else {
                    val backup = client.download(endpointValue, secretValue)
                    store.importBackup(backup)
                    "恢复完成，本机倒计时和清单已更新。"
                }
            }
            mainHandler.post {
                busy = false
                status = result.fold(
                    onSuccess = { it },
                    onFailure = { it.message ?: "同步失败，请检查连接配置。" },
                )
                if (result.isSuccess && !isUpload) onSynced()
            }
        }.start()
    }

    if (askRestore) {
        AlertDialog(
            onDismissRequest = { askRestore = false },
            title = { Text("恢复云端备份？") },
            text = { Text("恢复会覆盖本机现有的自定义倒计时、置顶和准备清单。建议先上传一次当前数据。") },
            confirmButton = {
                TextButton(onClick = { askRestore = false; runSync(false) }) { Text("下载并覆盖") }
            },
            dismissButton = {
                TextButton(onClick = { askRestore = false }) { Text("取消") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Netlify / GitHub 同步") },
                navigationIcon = { OutlinedButton(onClick = onBack) { Text("‹ 返回") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF5FF)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("加密云备份", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "备份在手机上先用 AES-256-GCM 加密，再经 Netlify Function 保存到 GitHub。GitHub 仓库里不会出现可直接阅读的生日、纪念日或清单内容。",
                        color = Color.DarkGray,
                        fontSize = 13.sp,
                    )
                }
            }

            OutlinedTextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Netlify Function 地址") },
                placeholder = { Text("https://你的站点.netlify.app/.netlify/functions/countdown-sync") },
                singleLine = true,
            )
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("同步密钥") },
                placeholder = { Text("与 Netlify 环境变量 SYNC_SECRET 相同") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { saveSettings() },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) { Text("保存连接") }
                OutlinedButton(
                    onClick = { settingsStore.clear(); endpoint = ""; secret = ""; status = "已清除本机连接配置。" },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) { Text("清除配置") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { runSync(true) },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) { Text("上传备份") }
                OutlinedButton(
                    onClick = { askRestore = true },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) { Text("恢复备份") }
            }
            if (busy) Text("正在处理，请保持 APP 在前台…", color = Color(0xFF8A563A), fontSize = 12.sp)
            Text(status, color = if (status.contains("失败") || status.contains("必须") || status.contains("至少")) Color(0xFFB42318) else Color(0xFF42634A), fontSize = 13.sp)
            Spacer(Modifier.height(2.dp))
            Text("Netlify 端配置", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(
                "把项目仓库连接到 Netlify 后，添加以下环境变量并重新部署：\n\n" +
                    "GITHUB_TOKEN：有 Contents 读写权限的 GitHub Token（只放 Netlify，不放 APP）\n" +
                    "GITHUB_OWNER：I-IKUN2004\n" +
                    "GITHUB_REPO：festival-countdown-android\n" +
                    "GITHUB_BRANCH：countdown-backups（首次上传时自动创建）\n" +
                    "SYNC_SECRET：你自己设置的至少 16 位随机密钥\n\n" +
                    "部署后，将函数地址填入上方输入框。云同步是手动触发的，原有本地倒计时和桌面组件不依赖网络。",
                color = Color.Gray,
                fontSize = 12.sp,
            )
        }
    }
}

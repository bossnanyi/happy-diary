package com.java.myapplication.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.java.myapplication.data.settings.ThemeMode
import com.java.myapplication.ui.MainViewModel
import com.java.myapplication.ui.common.SectionTitle
import com.java.myapplication.ui.common.ShiftChip
import com.java.myapplication.util.DateUtils
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val savedConfig by viewModel.webDavConfig.collectAsState()
    val busy by viewModel.busy.collectAsState()
    viewModel.shiftVersion.collectAsState()
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "4.0"
    }

    // WebDAV 表单（显式保存，不再每敲一个字就写偏好）
    var serverUrl by remember(savedConfig) { mutableStateOf(savedConfig.serverUrl) }
    var username by remember(savedConfig) { mutableStateOf(savedConfig.username) }
    var password by remember(savedConfig) { mutableStateOf(savedConfig.password) }
    var folder by remember(savedConfig) { mutableStateOf(savedConfig.folder) }
    var fileName by remember(savedConfig) { mutableStateOf(savedConfig.backupFileName) }
    var autoSync by remember(savedConfig) { mutableStateOf(savedConfig.autoSync) }
    var passwordVisible by remember { mutableStateOf(false) }
    val formConfig = savedConfig.copy(
        serverUrl = serverUrl, username = username, password = password,
        folder = folder, backupFileName = fileName, autoSync = autoSync
    )
    val formDirty = formConfig != savedConfig

    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var confirmClearShift by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportTo(uri, csv = false) }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportTo(uri, csv = true) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.requestImport(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("设置", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "数据只保存在本机，备份由你决定",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (busy) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }

        // ---------- 外观 ----------
        item {
            SettingsCard {
                SectionTitle("外观", "薄荷绿品牌色，或跟随壁纸的动态取色")
                Spacer(Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                        ) { Text(mode.label) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("动态取色", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Android 12+ 按壁纸生成配色（关闭则用薄荷绿）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.dynamicColor,
                        onCheckedChange = { viewModel.setDynamicColor(it) }
                    )
                }
            }
        }

        // ---------- 倒班 ----------
        item {
            val shiftManager = viewModel.shiftManager
            val start = shiftManager.startDate
            val end = shiftManager.endDate
            val todayShift = shiftManager.shiftOf(LocalDate.now())
            val nextChange = shiftManager.nextChange()
            SettingsCard {
                SectionTitle("倒班", "每 4 周（28 天）白班 / 晚班轮换，向前向后自动推算")
                Spacer(Modifier.height(12.dp))
                if (todayShift != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("今天是 ", style = MaterialTheme.typography.bodyMedium)
                        ShiftChip(todayShift)
                        if (nextChange != null) {
                            Text(
                                "，${nextChange.format(DateUtils.displayFormatter)} 换班",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(start?.format(DateUtils.dateFormatter) ?: "选择开始日期")
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        enabled = start != null,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(end?.format(DateUtils.dateFormatter) ?: "结束日期（可选）")
                    }
                }
                Text(
                    "开始日期起 4 周白班、再 4 周晚班循环。结束日期留空则一直轮换；填写后到期停止标注（已过期会自动继续轮换）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (start != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (end != null) {
                            TextButton(onClick = { viewModel.setShift(start, null) }) {
                                Text("清除结束日期")
                            }
                        }
                        TextButton(onClick = { confirmClearShift = true }) {
                            Text("清除倒班设置", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // ---------- 数据 ----------
        item {
            SettingsCard {
                SectionTitle("数据备份与导出", viewModel.localBackupInfo())
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.localBackup() },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text("本地备份") }
                    OutlinedButton(
                        onClick = { viewModel.requestLocalRestore() },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text("本地恢复") }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportJsonLauncher.launch("快乐备份.json") },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp)); Text("导出 JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp)); Text("导入备份")
                    }
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("快乐记录.csv") },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp)); Text("导出 CSV")
                    }
                }
                Text(
                    "恢复/导入前会先校验文件并让你确认，当前数据会自动保存为内部快照。导出位置由系统文件选择器决定，可存到任意文件夹或云盘。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- WebDAV ----------
        item {
            SettingsCard {
                SectionTitle("WebDAV 云备份", "坚果云等支持 WebDAV 的服务；密码加密保存在本机")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = serverUrl.contains("jianguoyun"),
                        onClick = { serverUrl = "https://dav.jianguoyun.com/dav/" },
                        label = { Text("坚果云") }
                    )
                    FilterChip(
                        selected = serverUrl.isBlank(),
                        onClick = { serverUrl = "" },
                        label = { Text("自定义") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("服务器地址（https）") },
                    placeholder = { Text("https://dav.jianguoyun.com/dav/") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("账号") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("应用密码（坚果云需在网页端单独生成）") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Filled.VisibilityOff
                                else Icons.Filled.Visibility,
                                contentDescription = if (passwordVisible) "隐藏密码" else "显示密码"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text("备份目录") },
                        placeholder = { Text("happy") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("备份文件名") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("自动备份", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "打开 App 时检查，距上次超过 7 天自动备份 · ${viewModel.lastBackupText()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.saveWebDavConfig(formConfig) },
                    enabled = formDirty && !busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (formDirty) "保存 WebDAV 设置" else "已保存") }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.saveWebDavConfig(formConfig, showMessage = false)
                            viewModel.webDavRemoteInfo()
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text("检查远程") }
                    Button(
                        onClick = {
                            viewModel.saveWebDavConfig(formConfig, showMessage = false)
                            viewModel.webDavBackup()
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp)); Text("备份")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.saveWebDavConfig(formConfig, showMessage = false)
                            viewModel.requestWebDavRestore()
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp)); Text("恢复")
                    }
                }
                Text(
                    "坚果云提示：备份目录需先在坚果云网页端建好（如 happy），应用密码与登录密码不同。换机后密码需重新填写。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsCard {
                SectionTitle("关于", "快乐 v$versionName · 本地优先的习惯与倒班记录")
                Spacer(Modifier.height(6.dp))
                Text(
                    "无账号、无广告、无统计上报。除你主动配置的 WebDAV 备份外，App 不联网。数据保存在手机本地，覆盖安装新版不会丢失。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (pickingStart) {
        ShiftDatePicker(
            initial = viewModel.shiftManager.startDate ?: LocalDate.now(),
            onDismiss = { pickingStart = false },
            onPick = { date ->
                pickingStart = false
                viewModel.setShift(date, viewModel.shiftManager.endDate)
            }
        )
    }
    if (pickingEnd) {
        ShiftDatePicker(
            initial = viewModel.shiftManager.endDate
                ?: (viewModel.shiftManager.startDate ?: LocalDate.now()).plusMonths(2),
            onDismiss = { pickingEnd = false },
            onPick = { date ->
                pickingEnd = false
                viewModel.setShift(viewModel.shiftManager.startDate, date)
            }
        )
    }
    if (confirmClearShift) {
        AlertDialog(
            onDismissRequest = { confirmClearShift = false },
            title = { Text("清除倒班设置？") },
            text = { Text("日历将不再标注白班/晚班，习惯记录不受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearShift = false
                    viewModel.setShift(null, null)
                }) { Text("清除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearShift = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftDatePicker(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * 86_400_000L
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) onPick(LocalDate.ofEpochDay(millis / 86_400_000L))
                    else onDismiss()
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}

package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrandBlue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.ReminderSettings
import com.example.data.WebDavClient
import com.example.data.WebDavConfig
import com.example.data.WebDavStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.model.Coupon
import com.example.model.LEAD_DAY_OPTIONS
import com.example.reminder.ReminderScheduler
import com.example.ui.components.EqualChipGrid
import com.example.ui.components.SegmentedTrack
import com.example.ui.components.SelectOption
import com.example.util.DateUtils

private val PRESET_TIMES = listOf(
    8 to 30,
    9 to 0,
    12 to 0,
    18 to 0,
    20 to 30
)

/**
 * Settings (v3.2.5): the old reminders tab was settings on top and
 * a duplicate of the home expiry list below, so the tab is gone.
 * Reminder settings, test reminder, export/import and version all
 * live here, reached from the top-bar gear.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: ReminderSettings,
    totalCount: Int,
    onUpdateSettings: (ReminderSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onExportJson: () -> String,
    onParseImport: (String) -> List<Coupon>?,
    onImportCoupons: (List<Coupon>) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    var pendingImport by remember { mutableStateOf<List<Coupon>?>(null) }

    // Re-check system permission whenever the page resumes (user may have
    // toggled it in system settings).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ReminderScheduler.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) onSendTestNotification()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
                onShowMessage("已导出 $totalCount 张卡券")
            } catch (_: Exception) {
                onShowMessage("导出失败，请重试")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                val parsed = text?.let(onParseImport)
                if (parsed.isNullOrEmpty()) {
                    onShowMessage("文件里没有可导入的卡券")
                } else {
                    pendingImport = parsed
                }
            } catch (_: Exception) {
                onShowMessage("读取文件失败，请确认是导出的备份文件")
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                // v3.2.7: extra 12dp breathing room below status bar.
                modifier = Modifier.padding(top = 12.dp),
                expandedHeight = 44.dp,
                title = {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // System permission state first: in-app switch must not hide it.
            item(key = "permission_state") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (hasPermission) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (hasPermission) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (hasPermission) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasPermission) "系统通知已开启" else "系统通知未开启",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (hasPermission) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                            Text(
                                text = if (hasPermission) {
                                    "到期提醒可以正常送达"
                                } else {
                                    "提醒开关开着也不会送达，券可能过期"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasPermission) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                        if (!hasPermission) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        openAppNotificationSettings(context)
                                    }
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("enable_notification_button")
                            ) {
                                Text("开启")
                            }
                        }
                    }
                }
                if (!hasPermission) {
                    TextButton(
                        onClick = { openAppNotificationSettings(context) },
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text("去系统设置里开启")
                    }
                }
            }

            // Reminder settings group
            item(key = "settings_group") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "每日到期提醒",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "每天 ${DateUtils.formatTime(settings.reminderHour, settings.reminderMinute)} 检查临期卡券",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.dailyEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(settings.copy(dailyEnabled = enabled))
                                    if (enabled && !hasPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = BrandBlue, checkedThumbColor = Color.White, checkedBorderColor = BrandBlue),
                                modifier = Modifier.scale(0.85f).testTag("daily_reminder_switch")
                            )
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "提醒时间",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SegmentedTrack(
                                options = PRESET_TIMES.map { (hour, minute) ->
                                    SelectOption(
                                        label = DateUtils.formatTime(hour, minute),
                                        selected = settings.reminderHour == hour &&
                                            settings.reminderMinute == minute,
                                        onClick = {
                                            onUpdateSettings(
                                                settings.copy(
                                                    reminderHour = hour,
                                                    reminderMinute = minute
                                                )
                                            )
                                        }
                                    )
                                }
                            )
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "新增卡券默认提前提醒",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            EqualChipGrid(
                                options = LEAD_DAY_OPTIONS.map { days ->
                                    SelectOption(
                                        label = if (days == 0) "当天" else "提前 $days 天",
                                        selected = settings.defaultLeadDays == days,
                                        onClick = {
                                            onUpdateSettings(settings.copy(defaultLeadDays = days))
                                        }
                                    )
                                },
                                columns = 3
                            )
                        }
                    }
                }
            }

            item(key = "test_notification") {
                OutlinedButton(
                    onClick = {
                        if (hasPermission) {
                            onSendTestNotification()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppNotificationSettings(context)
                        }
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("test_notification_button")
                ) {
                    Text(
                        text = "发送一次测试提醒",
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }


            // WebDAV backup (v3.2.9): Jianguoyun default, app password
            // encrypted locally, never inside the backup file.
            item(key = "webdav_header") {
                Text(
                    text = "云备份（WebDAV）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item(key = "webdav") {
                WebDavSection(
                    onExportJson = onExportJson,
                    onParseImport = onParseImport,
                    onImportCoupons = onImportCoupons,
                    onShowMessage = onShowMessage
                )
            }

            // Data & about: export/import, local storage, version.
            // Moved here from the stats page (v3.2.5), not duplicated.
            item(key = "data_about_header") {
                Text(
                    text = "数据与关于",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item(key = "data_about") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsActionRow(
                            title = "导出卡券数据",
                            subtitle = "保存为备份文件，换机或换包名时导入恢复",
                            actionText = "导出",
                            testTag = "export_button",
                            onClick = { exportLauncher.launch("coupon-backup.json") }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            title = "导入卡券数据",
                            subtitle = "从备份文件恢复，相同卡券会被覆盖更新",
                            actionText = "导入",
                            testTag = "import_button",
                            onClick = {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            }
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "本地存储",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "卡券与提醒只保存在这台设备上，无需登录。卸载应用或清除应用数据会删除本地记录，重要卡券请先导出备份。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "版本",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    val pending = pendingImport
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("导入 ${pending.size} 张卡券？") },
            text = { Text("与现有相同 ID 的卡券会被备份内容覆盖更新，其余卡券不受影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportCoupons(pending)
                        pendingImport = null
                    },
                    modifier = Modifier.testTag("confirm_import_button")
                ) {
                    Text("确认导入")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text("取消")
                }
            }
        )
    }
}


@Composable
private fun WebDavSection(
    onExportJson: () -> String,
    onParseImport: (String) -> List<Coupon>?,
    onImportCoupons: (List<Coupon>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initial = remember { WebDavStore.load(context) }
    var server by remember { mutableStateOf(initial.first.server) }
    var account by remember { mutableStateOf(initial.first.account) }
    var password by remember { mutableStateOf(initial.second) }
    var auto by remember { mutableStateOf(initial.first.autoBackup) }
    var lastBackupAt by remember { mutableStateOf(initial.first.lastBackupAt) }
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<List<Coupon>, Long>?>(null) }

    fun persist(autoValue: Boolean = auto) = WebDavStore.save(
        context,
        WebDavConfig(server.trim(), account.trim(), autoValue, lastBackupAt),
        password
    )
    fun ready(): Boolean {
        if (server.isBlank() || account.isBlank() || password.isBlank()) {
            onShowMessage("请先填服务器、账号和应用密码")
            return false
        }
        persist()
        return true
    }
    fun run(block: suspend () -> String) {
        if (busy || !ready()) return
        busy = true
        scope.launch {
            try { onShowMessage(block()) }
            catch (e: Exception) { onShowMessage(e.message ?: "网络失败，请检查网络后重试") }
            finally { busy = false }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "备份到坚果云，换机时恢复。应用密码在坚果云网页版「账户信息-安全选项」里生成，只加密保存在本机。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = server, onValueChange = { server = it },
                label = { Text("服务器") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                modifier = Modifier.fillMaxWidth().testTag("webdav_server")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = account, onValueChange = { account = it },
                label = { Text("账号（邮箱）") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                modifier = Modifier.fillMaxWidth().testTag("webdav_account")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("应用密码") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                modifier = Modifier.fillMaxWidth().testTag("webdav_password")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { run { WebDavClient.test(server.trim(), account.trim(), password); "连接成功" } },
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("webdav_test")
                ) { Text("测试连接", maxLines = 1) }
                Button(
                    onClick = {
                        run {
                            WebDavClient.upload(server.trim(), account.trim(), password, onExportJson())
                            lastBackupAt = System.currentTimeMillis()
                            WebDavStore.markBackedUp(context, lastBackupAt)
                            "已备份到云端"
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("webdav_backup")
                ) { Text("立即备份", maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        if (busy || !ready()) return@OutlinedButton
                        busy = true
                        scope.launch {
                            try {
                                val remote = WebDavClient.download(server.trim(), account.trim(), password)
                                val parsed = onParseImport(remote.json)
                                if (parsed.isNullOrEmpty()) onShowMessage("云端备份里没有卡券")
                                else pendingRestore = parsed to remote.modifiedAt
                            } catch (e: Exception) {
                                onShowMessage(e.message ?: "下载失败，请检查网络后重试")
                            } finally { busy = false }
                        }
                    },
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("webdav_restore")
                ) { Text("从云恢复", maxLines = 1) }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自动备份", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (lastBackupAt > 0) {
                            "上次备份 " + SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA).format(Date(lastBackupAt))
                        } else "卡券变更后自动上传",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = auto,
                    onCheckedChange = { auto = it; persist(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = BrandBlue, checkedThumbColor = Color.White, checkedBorderColor = BrandBlue),
                    modifier = Modifier.scale(0.85f).testTag("webdav_auto")
                )
            }
        }
    }

    val pending = pendingRestore
    if (pending != null) {
        val remoteTime = if (pending.second > 0) {
            SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA).format(Date(pending.second))
        } else "未知时间"
        val newer = pending.second > lastBackupAt
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("从云端恢复 ${pending.first.size} 张卡券？") },
            text = {
                Text(
                    "云端备份时间：$remoteTime。" +
                        if (newer) "云端比本机上次备份更新。" else "注意：云端备份不比本机新，恢复可能覆盖较新的数据。" +
                        "相同 ID 的卡券会被云端内容覆盖。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportCoupons(pending.first)
                    pendingRestore = null
                }) { Text("确认恢复") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onClick, modifier = Modifier.testTag(testTag)) {
            Text(actionText, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun openAppNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(fallback)
    }
}

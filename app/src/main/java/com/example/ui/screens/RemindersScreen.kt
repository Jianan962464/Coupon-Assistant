package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import com.example.ui.components.WhiteCircleBackButton
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.appSwitchColors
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
    openWebDavInitially: Boolean = false,
    onClearAllCoupons: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    var pendingImport by remember { mutableStateOf<List<Coupon>?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var aboutExpanded by remember { mutableStateOf(false) }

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
                    WhiteCircleBackButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back")
                    )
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
            // Reminder settings group
            item(key = "settings_group") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // System permission as one small line atop the reminder group.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (hasPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (hasPermission) BrandBlue else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (hasPermission) "系统通知已开启，到期提醒可正常送达" else "系统通知未开启，提醒不会送达",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasPermission) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            if (!hasPermission) {
                                TextButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            openAppNotificationSettings(context)
                                        }
                                    },
                                    modifier = Modifier.testTag("enable_notification_button")
                                ) { Text("开启") }
                            }
                        }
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
                                colors = appSwitchColors(),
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
                                        label = if (days == 0) "当天" else "提前${days}天",
                                        selected = com.example.model.normalizeLeadDays(settings.defaultLeadDays) == days,
                                        onClick = {
                                            onUpdateSettings(settings.copy(defaultLeadDays = days))
                                        }
                                    )
                                },
                                columns = 4
                            )
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "测试提醒",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (hasPermission) {
                                        onSendTestNotification()
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        openAppNotificationSettings(context)
                                    }
                                },
                                modifier = Modifier.testTag("test_notification_button")
                            ) {
                                Text("发送一次", fontWeight = FontWeight.SemiBold, color = BrandBlue)
                            }
                        }
                    }
                }
            }

            // WebDAV backup (v3.2.9): Jianguoyun default, app password
            // encrypted locally, never inside the backup file.
            item(key = "webdav") {
                WebDavSection(
                    openInitially = openWebDavInitially,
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
                            subtitle = "保存为备份文件，换手机时导入恢复",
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
                                text = "数据存储",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "卡券保存在本机；开启云备份后同步到坚果云，换机可恢复。未开启云备份时，卸载或清除数据会删除本地记录。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showClearConfirm = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "清空全部卡券",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "删除全部 $totalCount 张卡券，不可恢复",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { aboutExpanded = !aboutExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "关于",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (aboutExpanded) "收起" else "展开",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (aboutExpanded) {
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
                            SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "作者",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Jianan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:jianan6868@outlook.com"))
                                            )
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "联系邮箱",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "jianan6868@outlook.com",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Jianan962464/Coupon-Assistant"))
                                            )
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "GitHub",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Jianan962464/Coupon-Assistant",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空全部卡券？") },
            text = { Text("将删除全部 $totalCount 张卡券，删除后不可恢复。") },
            confirmButton = {
                TextButton(onClick = { showClearConfirm = false; onClearAllCoupons() }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebDavSection(
    openInitially: Boolean = false,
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
    var showSheet by remember { mutableStateOf(openInitially) }
    var showPassword by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<List<Coupon>, Long>?>(null) }

    val configured = account.isNotBlank() && password.isNotBlank()
    fun persist(autoValue: Boolean = auto) = WebDavStore.save(
        context,
        WebDavConfig(server.trim(), account.trim(), autoValue, lastBackupAt),
        password
    )
    fun markSynced() {
        lastBackupAt = System.currentTimeMillis()
        WebDavStore.markBackedUp(context, lastBackupAt)
    }
    suspend fun doUpload(): String {
        WebDavClient.upload(server.trim(), account.trim(), password, onExportJson())
        markSynced(); return "已同步到云端"
    }
    suspend fun doDownload(): String {
        val remote = WebDavClient.download(server.trim(), account.trim(), password)
        val parsed = onParseImport(remote.json)
        if (parsed.isNullOrEmpty()) return "云端备份里没有卡券"
        pendingRestore = parsed to remote.modifiedAt
        return "已读取云端备份"
    }
    fun run(block: suspend () -> String) {
        if (busy || !configured) return
        persist(); busy = true
        scope.launch {
            try { onShowMessage(block()) }
            catch (e: Exception) { onShowMessage(e.message ?: "网络失败，请检查网络后重试") }
            finally { busy = false }
        }
    }
    // Entry row only; configuration lives in the bottom sheet.
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth().clickable { showSheet = true }.testTag("webdav_entry")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("云备份（WebDAV）", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = when {
                        !configured -> "未配置"
                        lastBackupAt > 0 -> "已配置 · 上次同步 " +
                            SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA).format(Date(lastBackupAt))
                        else -> "已配置"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { persist(); showSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("云备份（WebDAV）", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "支持坚果云、Nextcloud 等 WebDAV 服务。应用密码在坚果云网页版「账户信息-安全选项」里生成，只加密保存在本机。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("服务器配置", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = server, onValueChange = { server = it },
                    label = { Text("服务器地址") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Cloud, contentDescription = null) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                    modifier = Modifier.fillMaxWidth().testTag("webdav_server")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = account, onValueChange = { account = it },
                    label = { Text("用户名") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                    modifier = Modifier.fillMaxWidth().testTag("webdav_account")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("密码 / 授权码") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "隐藏密码" else "显示密码"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, focusedLabelColor = BrandBlue),
                    modifier = Modifier.fillMaxWidth().testTag("webdav_password")
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { run { WebDavClient.test(server.trim(), account.trim(), password); "连接成功" } },
                        enabled = !busy && configured,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("webdav_test")
                    ) { Text("测试连接", maxLines = 1) }
                    Button(
                        onClick = { persist(); onShowMessage("配置已保存") },
                        enabled = !busy && configured,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue, contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("webdav_save")
                    ) { Text("保存配置", maxLines = 1) }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text("备份操作", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                listOf(
                    Triple(Icons.Rounded.CloudUpload, "上传到 WebDAV", "把当前卡券覆盖上传到远端"),
                    Triple(Icons.Rounded.CloudDownload, "从 WebDAV 恢复", "读取远端备份并覆盖当前数据")
                ).forEachIndexed { index, (icon, title, subtitle) ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.background,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                            .clickable(enabled = !busy && configured) {
                                if (index == 0) run { doUpload() } else run { doDownload() }
                            }
                            .testTag(if (index == 0) "webdav_upload" else "webdav_download")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("自动同步", style = MaterialTheme.typography.titleSmall)
                        Text("卡券变更后自动上传", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = auto,
                        onCheckedChange = { auto = it; persist(it) },
                        colors = appSwitchColors(),
                        modifier = Modifier.scale(0.85f).testTag("webdav_auto")
                    )
                }
            }
        }
    }

    val pending = pendingRestore
    if (pending != null) {
        val remoteTime = if (pending.second > 0) {
            SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA).format(Date(pending.second))
        } else "未知时间"
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("从云端恢复 ${pending.first.size} 张卡券？") },
            text = { Text("云端备份时间：$remoteTime。相同 ID 的卡券会被云端内容覆盖。") },
            confirmButton = {
                TextButton(onClick = {
                    onImportCoupons(pending.first); markSynced(); pendingRestore = null
                }) { Text("确认恢复") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("取消") } }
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

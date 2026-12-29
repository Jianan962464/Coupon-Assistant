package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ReminderSettings
import com.example.model.Coupon
import com.example.model.LEAD_DAY_OPTIONS
import com.example.reminder.ReminderScheduler
import com.example.ui.components.EmptyWalletState
import com.example.ui.components.TicketCouponCard
import com.example.ui.state.ReminderTimelineGroups
import com.example.util.DateUtils

private val PRESET_TIMES = listOf(
    8 to 30,
    9 to 0,
    12 to 0,
    18 to 0,
    20 to 30
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    settings: ReminderSettings,
    timeline: ReminderTimelineGroups,
    onUpdateSettings: (ReminderSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onCouponClick: (Coupon) -> Unit,
    onToggleUsed: (Coupon) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }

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

    val upcoming = timeline.today + timeline.within3Days +
        timeline.within7Days + timeline.within30Days

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reminders_screen_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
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
                border = if (hasPermission) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else {
                    null
                },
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

        // Grouped settings list
        item(key = "settings_group") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            modifier = Modifier.scale(0.85f).testTag("daily_reminder_switch")
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = "提醒时间",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PRESET_TIMES.forEach { (hour, minute) ->
                                val selected = settings.reminderHour == hour &&
                                    settings.reminderMinute == minute
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(
                                            settings.copy(
                                                reminderHour = hour,
                                                reminderMinute = minute
                                            )
                                        )
                                    },
                                    label = {
                                        Text(
                                            DateUtils.formatTime(hour, minute),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1
                                        )
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = reminderChipColors(),
                                    border = reminderChipBorder(selected),
                                    modifier = Modifier.weight(1f).height(32.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = "新增卡券默认提前提醒",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LEAD_DAY_OPTIONS.forEach { days ->
                                val selected = settings.defaultLeadDays == days
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(settings.copy(defaultLeadDays = days))
                                    },
                                    label = {
                                        Text(if (days == 0) "当天" else "提前 $days 天")
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = reminderChipColors(),
                                    border = reminderChipBorder(selected)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "upcoming_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "未来 30 天到期",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${upcoming.size} 张",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (upcoming.isEmpty()) {
            item(key = "upcoming_empty") {
                EmptyWalletState(
                    title = "30 天内没有要到期的卡券",
                    subtitle = if (timeline.laterCount > 0) {
                        "另有 ${timeline.laterCount} 张更晚到期"
                    } else {
                        "有卡券进入提醒周期时会在这里出现"
                    }
                )
            }
        } else {
            items(upcoming, key = { it.id }) { coupon ->
                TicketCouponCard(
                    coupon = coupon,
                    onClick = { onCouponClick(coupon) },
                    onToggleUsed = { onToggleUsed(coupon) }
                )
            }
            if (timeline.laterCount > 0) {
                item(key = "later_count") {
                    Text(
                        text = "另有 ${timeline.laterCount} 张 30 天后到期",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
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

@Composable
private fun reminderChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun reminderChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = MaterialTheme.colorScheme.secondaryContainer
)

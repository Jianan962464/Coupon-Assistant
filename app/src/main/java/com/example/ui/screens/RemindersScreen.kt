package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ReminderSettings
import com.example.model.Coupon
import com.example.model.LEAD_DAY_OPTIONS
import com.example.reminder.ReminderScheduler
import com.example.ui.components.TicketCouponCard
import com.example.ui.state.ReminderTimelineGroups
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils

private val PRESET_TIMES = listOf(
    8 to 30,
    9 to 0,
    12 to 0,
    18 to 0,
    20 to 30
)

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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            onSendTestNotification()
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_reminders_banner_1798273088371)
    } else {
        null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reminders_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "banner") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = R.drawable.img_reminders_banner_1798273088371,
                    contentDescription = "到期提醒插画",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                )
            }
        }

        // Notification permission banner when denied on API 33+
        if (!hasPermission) {
            item(key = "permission_banner") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsPaused,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "尚未开启系统通知权限",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "授权通知权限后，我们才能在卡券临近到期时准时弹出提醒。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("request_notification_permission_button")
                        ) {
                            Text("立即开启通知权限")
                        }
                    }
                }
            }
        }

        // Daily reminder settings card
        item(key = "settings_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "每日到期提醒",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (settings.dailyEnabled) {
                                        "每天 ${DateUtils.formatTime(settings.reminderHour, settings.reminderMinute)} 检查临期卡券"
                                    } else {
                                        "已暂停自动推送提醒"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.dailyEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings(settings.copy(dailyEnabled = enabled))
                            },
                            modifier = Modifier.testTag("daily_reminder_switch")
                        )
                    }

                    // Daily time presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "提醒时间",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PRESET_TIMES.forEach { (h, m) ->
                                val selected = settings.reminderHour == h && settings.reminderMinute == m
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(settings.copy(reminderHour = h, reminderMinute = m, dailyEnabled = true))
                                    },
                                    label = { Text(DateUtils.formatTime(h, m)) },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }

                    // Default lead days
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "新增卡券默认提前提醒",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LEAD_DAY_OPTIONS.forEach { days ->
                                val selected = settings.defaultLeadDays == days
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(settings.copy(defaultLeadDays = days))
                                    },
                                    label = { Text(if (days == 0) "当天" else "提前${days}天") },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            hasPermission = ReminderScheduler.hasNotificationPermission(context)
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_reminder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("发送一次测试提醒")
                    }
                }
            }
        }

        // Timeline sections
        if (timeline.today.isNotEmpty()) {
            item(key = "hdr_today") {
                TimelineHeader("今天到期", timeline.today.size, UrgentRed)
            }
            items(timeline.today, key = { "today_${it.id}" }) { coupon ->
                TicketCouponCard(coupon, { onCouponClick(coupon) }, { onToggleUsed(coupon) })
            }
        }

        if (timeline.within3Days.isNotEmpty()) {
            item(key = "hdr_3d") {
                TimelineHeader("3 天内到期", timeline.within3Days.size, UrgentRed)
            }
            items(timeline.within3Days, key = { "d3_${it.id}" }) { coupon ->
                TicketCouponCard(coupon, { onCouponClick(coupon) }, { onToggleUsed(coupon) })
            }
        }

        if (timeline.within7Days.isNotEmpty()) {
            item(key = "hdr_7d") {
                TimelineHeader("7 天内到期", timeline.within7Days.size, WarningAmber)
            }
            items(timeline.within7Days, key = { "d7_${it.id}" }) { coupon ->
                TicketCouponCard(coupon, { onCouponClick(coupon) }, { onToggleUsed(coupon) })
            }
        }

        if (timeline.within30Days.isNotEmpty()) {
            item(key = "hdr_30d") {
                TimelineHeader("30 天内到期", timeline.within30Days.size, MaterialTheme.colorScheme.secondary)
            }
            items(timeline.within30Days, key = { "d30_${it.id}" }) { coupon ->
                TicketCouponCard(coupon, { onCouponClick(coupon) }, { onToggleUsed(coupon) })
            }
        }

        if (timeline.today.isEmpty() &&
            timeline.within3Days.isEmpty() &&
            timeline.within7Days.isEmpty() &&
            timeline.within30Days.isEmpty()
        ) {
            item(key = "no_upcoming") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "未来 30 天内暂无临期卡券",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (timeline.laterCount > 0) {
                                "另有 ${timeline.laterCount} 张卡券有效期超过 30 天，可以安心使用。"
                            } else {
                                "添加卡券并设置到期日后，这里会自动按紧急程度为你排好提醒时间线。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (timeline.laterCount > 0) {
            item(key = "later_hint") {
                Text(
                    text = "另有 ${timeline.laterCount} 张卡券有效期在 30 天以后",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TimelineHeader(
    title: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = accent.copy(alpha = 0.14f)
        ) {
            Text(
                text = "${count}张",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

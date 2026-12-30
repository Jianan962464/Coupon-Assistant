package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.model.Coupon
import com.example.model.CouponStatus
import com.example.model.LEAD_DAY_OPTIONS
import com.example.ui.components.UrgencyBadge
import com.example.ui.components.cashYuanNumber
import com.example.ui.components.fullReductionDisplay
import com.example.ui.components.formatMoney
import com.example.ui.components.urgencyColors
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.appSwitchColors
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CouponDetailScreen(
    coupon: Coupon,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    onUpdateReminder: (Boolean, Long) -> Unit,
    onDelete: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val today = DateUtils.todayEpochDay()
    val urgency = coupon.urgency(today)
    val days = coupon.daysRemaining(today)
    val (badgeFg, badgeBg) = urgencyColors(urgency)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("卡券详情", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    // Edit + delete in one white capsule (same style
                    // as the home gear capsule), hairline divider
                    // between them; share is gone.
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 0.dp,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("detail_edit_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "编辑卡券",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(50))
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.fillMaxSize()
                                ) {}
                            }
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("detail_delete_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "删除卡券",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header info sits directly on the page background
            // (v3.3.4), no big card around it.
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = coupon.merchant,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        UrgencyBadge(
                            text = if (coupon.parsedStatus == CouponStatus.USED) {
                                "已使用"
                            } else {
                                DateUtils.formatCountdown(days)
                            },
                            fg = badgeFg,
                            bg = badgeBg
                        )
                    }

                    val yuanNumber = cashYuanNumber(coupon)
                    if (yuanNumber != null) {
                        // Same rule as the card stub: cash/exchange +
                        // pure number shows "30元", 元 one step smaller,
                        // baseline aligned.
                        Text(
                            text = buildAnnotatedString {
                                append(yuanNumber)
                                withStyle(SpanStyle(fontSize = 22.sp)) {
                                    append("元")
                                }
                            },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (coupon.valueText.isNotBlank()) {
                        Text(
                            // Same rule as the card stub: full-reduction
                            // "70-30" shows as "70减30".
                            text = fullReductionDisplay(coupon) ?: coupon.valueText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (coupon.title.isNotBlank()) {
                        Text(
                            text = coupon.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = listOfNotNull(
                            coupon.parsedType?.label,
                            coupon.minSpendText.takeIf { it.isNotBlank() },
                            if (coupon.estimatedValue > 0.0 && coupon.valueText.isBlank() && yuanNumber == null) {
                                "面值 ${formatMoney(coupon.estimatedValue)}"
                            } else null,
                            "${DateUtils.formatEpochDay(coupon.expiryEpochDay)}到期"
                        ).joinToString(" · "),

                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
            }

            // Code / source / notes: plain rows on the background.
            // Expiry and status already live in the header, so the
            // old details card repeating them is gone (v3.3.4).
            if (coupon.code.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "券码 / 卡号",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = coupon.code,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("券码", coupon.code))
                            onShowMessage("券码已复制到剪贴板")
                        },
                        modifier = Modifier.testTag("copy_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("复制", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            if (coupon.source.isNotBlank()) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "来源渠道",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = coupon.source,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (coupon.notes.isNotBlank()) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "使用规则与备注",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = coupon.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Per-coupon reminder card
            if (coupon.parsedStatus == CouponStatus.ACTIVE) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "到期提醒",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Switch(
                                checked = coupon.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateReminder(enabled, coupon.reminderLeadDays)
                                },
                                colors = appSwitchColors(),
                                modifier = Modifier.scale(0.85f).testTag("detail_reminder_switch")
                            )
                        }
                        if (coupon.reminderEnabled) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LEAD_DAY_OPTIONS.forEach { d ->
                                    val selected = coupon.reminderLeadDays == d.toLong()
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onUpdateReminder(true, d.toLong()) }
                                    ) {
                                        Text(
                                            text = if (d == 0) "当天" else "提前${d}天",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else null,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(
                                                horizontal = 14.dp, vertical = 8.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary action button
            Button(
                onClick = onToggleStatus,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlue,
                    contentColor = androidx.compose.ui.graphics.Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("detail_toggle_status_button")
            ) {
                Icon(
                    imageVector = if (coupon.parsedStatus == CouponStatus.ACTIVE) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.Restore
                    },
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (coupon.parsedStatus == CouponStatus.ACTIVE) {
                        "标记为已使用"
                    } else {
                        "恢复为可用卡券"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这张卡券？") },
            text = { Text("确认删除「${coupon.merchant}${if (coupon.title.isNotBlank()) " - ${coupon.title}" else ""}」吗？删除后无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("确认删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}



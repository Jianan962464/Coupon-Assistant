package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CouponCategory
import com.example.model.CouponDraft
import com.example.model.LEAD_DAY_OPTIONS
import com.example.model.VoucherType
import com.example.ui.components.EqualChipGrid
import com.example.ui.components.ScrollableChipRow
import com.example.ui.components.SelectOption
import com.example.ui.components.icon
import com.example.ui.theme.BrandBlue
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


/** Scroll the focused field fully into view above the keyboard. */
@Composable
private fun Modifier.bringIntoViewOnFocus(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val revealJob = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent { state ->
            if (state.isFocused) {
                // Cancel any stale reveal so rapid field-hopping does
                // not queue competing scroll animations against the
                // IME inset animation.
                revealJob[0]?.cancel()
                revealJob[0] = scope.launch {
                    delay(200)
                    requester.bringIntoView()
                }
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CouponEditorScreen(
    initialDraft: CouponDraft,
    isSaving: Boolean,
    onSave: (CouponDraft) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var showDatePicker by remember { mutableStateOf(false) }
    // Code / source / notes fold into "更多信息（可选）"; expanded by
    // default when any of them already has content.
    var showMore by remember(initialDraft) {
        mutableStateOf(
            initialDraft.code.isNotBlank() ||
                initialDraft.source.isNotBlank() ||
                initialDraft.notes.isNotBlank()
        )
    }

    val isEditing = !draft.existingId.isNullOrBlank()
    val today = remember { DateUtils.todayEpochDay() }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "编辑卡券" else "添加卡券",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = { onSave(draft) },
                    enabled = !isSaving,
                    shape = MaterialTheme.shapes.small,
                    // Brand-blue primary save, white text.
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .height(50.dp)
                        .testTag("editor_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("保存中...")
                    } else {
                        Text(
                            text = if (isEditing) "保存修改" else "保存到卡券夹",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // Compact order: merchant, value, expiry (first screen, no
        // scroll), then type and category as one scrolling chip row
        // each. Code/source fold away below.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = draft.merchant,
                        onValueChange = { draft = draft.copy(merchant = it.take(60)) },
                        label = { Text("商户/品牌名称 *") },
                        placeholder = { Text("如：星巴克、山姆、滴滴出行") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bringIntoViewOnFocus()
                            .testTag("editor_merchant_input")
                    )
                    OutlinedTextField(
                        value = draft.valueText,
                        onValueChange = { draft = draft.copy(valueText = it.take(24)) },
                        label = { Text("面值/折扣（可选）") },
                        placeholder = { Text("30 / 70-30 / 买1送1") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bringIntoViewOnFocus()
                            .testTag("editor_value_input")
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("editor_date_picker_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        val days = DateUtils.daysRemaining(draft.expiryEpochDay, today)
                        Text(
                            text = "到期日：${DateUtils.formatEpochDay(draft.expiryEpochDay)}（${DateUtils.formatCountdown(days)}）"
                        )
                    }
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
                                text = "到期前提醒",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Switch(
                            checked = draft.reminderEnabled,
                            onCheckedChange = { draft = draft.copy(reminderEnabled = it) },
                            modifier = Modifier.scale(0.85f).testTag("editor_reminder_switch")
                        )
                    }
                }
            }

            // Type & category: one horizontally scrolling chip row
            // each, auto-scrolled to the selected chip.
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "卡券类型",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ScrollableChipRow(
                        options = VoucherType.entries.map { type ->
                            SelectOption(
                                label = type.label,
                                selected = draft.voucherType == type,
                                onClick = { draft = draft.copy(voucherType = type) }
                            )
                        }
                    )
                    Text(
                        text = "消费分类",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ScrollableChipRow(
                        options = CouponCategory.entries.map { cat ->
                            SelectOption(
                                label = cat.label,
                                selected = draft.category == cat,
                                icon = cat.icon(),
                                onClick = { draft = draft.copy(category = cat) }
                            )
                        }
                    )
                }
            }

            // More info (optional), folded by default.
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showMore = !showMore }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "更多信息（可选）",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (showMore) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = if (showMore) "收起" else "展开",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showMore) {
                        OutlinedTextField(
                            value = draft.code,
                            onValueChange = { draft = draft.copy(code = it.take(80)) },
                            label = { Text("券码 / 兑换码（可选）") },
                            placeholder = { Text("保存后详情页可一键复制") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            textStyle = MaterialTheme.typography.bodyMedium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .bringIntoViewOnFocus()
                                .testTag("editor_code_input")
                        )
                        OutlinedTextField(
                            value = draft.source,
                            onValueChange = { draft = draft.copy(source = it.take(40)) },
                            label = { Text("来源渠道（可选）") },
                            placeholder = { Text("如：美团、支付宝、微信卡包") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            textStyle = MaterialTheme.typography.bodyMedium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .bringIntoViewOnFocus()
                                .testTag("editor_source_input")
                        )
                        Text(
                            text = "提前提醒",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EqualChipGrid(
                            options = LEAD_DAY_OPTIONS.map { days ->
                                SelectOption(
                                    label = if (days == 0) "当天提醒" else "提前${days}天",
                                    selected = draft.reminderLeadDays == days,
                                    onClick = {
                                        draft = draft.copy(
                                            reminderLeadDays = days,
                                            reminderEnabled = true
                                        )
                                    }
                                )
                            },
                            columns = 3
                        )
                        OutlinedTextField(
                            value = draft.notes,
                            onValueChange = { draft = draft.copy(notes = it.take(500)) },
                            label = { Text("使用规则 / 备注") },
                            placeholder = { Text("如：周末不可用、限指定城市门店") },
                            minLines = 2,
                            maxLines = 4,
                            shape = MaterialTheme.shapes.small,
                            textStyle = MaterialTheme.typography.bodyMedium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .bringIntoViewOnFocus()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(draft.expiryEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            draft = draft.copy(expiryEpochDay = DateUtils.utcMillisToEpochDay(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

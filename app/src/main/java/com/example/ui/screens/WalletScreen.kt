package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.FilterTab
import com.example.model.SortOption
import com.example.ui.components.EmptyWalletState
import com.example.ui.components.TicketCouponCard
import com.example.ui.state.UiState
import com.example.ui.state.WalletFilterState
import com.example.ui.state.WalletSummary
import com.example.util.DateUtils

private const val HINT_PREFS = "coupon_ui_hints"
private const val KEY_USED_HINT_SEEN = "used_circle_hint_seen_v2"

@Composable
fun WalletScreen(
    couponsState: UiState<List<Coupon>>,
    filteredCoupons: List<Coupon>,
    summary: WalletSummary,
    filterState: WalletFilterState,
    onSearchChange: (String) -> Unit,
    onTabSelected: (FilterTab) -> Unit,
    onCategorySelected: (CouponCategory?) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onCouponClick: (Coupon) -> Unit,
    onToggleUsed: (Coupon) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sortExpanded by remember { mutableStateOf(false) }
    var hintSeen by remember {
        mutableStateOf(
            context.getSharedPreferences(HINT_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_USED_HINT_SEEN, false)
        )
    }
    val today = remember { DateUtils.todayEpochDay() }
    val grouped = filterState.activeTab == FilterTab.ACTIVE &&
        filterState.sortOption == SortOption.EXPIRY_ASC

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wallet_screen_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact summary: expiry first, no value hero.
        item(key = "summary_line") {
            val text = when {
                summary.activeCount == 0 -> "暂无可用卡券"
                summary.expiringWithin3Count > 0 ->
                    "共 ${summary.activeCount} 张可用 · ${summary.expiringWithin3Count} 张 3 天内到期"
                else -> "共 ${summary.activeCount} 张可用 · 近 3 天无到期"
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (summary.expiringWithin3Count > 0) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (summary.expiringWithin3Count > 0) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                },
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        // Search + sort
        item(key = "search_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("搜索商户或券名") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (filterState.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清除搜索")
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_search_input")
                )
                Box {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.size(52.dp)
                    ) {
                        IconButton(
                            onClick = { sortExpanded = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("wallet_sort_button")
                        ) {
                            Icon(
                                Icons.Rounded.Sort,
                                contentDescription = "排序：${filterState.sortOption.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sortExpanded,
                        onDismissRequest = { sortExpanded = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    onSortSelected(option)
                                    sortExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Two compact filter rows: status on top, categories below,
        // both visible without hunting through a merged scroll row.
        item(key = "filter_rows") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = filterState.activeTab == tab,
                            onClick = { onTabSelected(tab) },
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.bodySmall)
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = chipColors(),
                            border = chipBorder(filterState.activeTab == tab),
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = filterState.selectedCategory == null,
                        onClick = { onCategorySelected(null) },
                        label = {
                            Text("全部分类", style = MaterialTheme.typography.bodySmall)
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = chipColors(),
                        border = chipBorder(filterState.selectedCategory == null),
                        modifier = Modifier.height(32.dp)
                    )
                    CouponCategory.entries.forEach { category ->
                        FilterChip(
                            selected = filterState.selectedCategory == category,
                            onClick = { onCategorySelected(category) },
                            label = {
                                Text(category.label, style = MaterialTheme.typography.bodySmall)
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = chipColors(),
                            border = chipBorder(filterState.selectedCategory == category),
                            modifier = Modifier.height(32.dp)
                        )
                    }
                    // Trailing space so the last chip never sits flush
                    // against the screen edge while scrolling.
                    Spacer(modifier = Modifier.width(14.dp))
                }
            }
        }

        // First-use hint for the mark-used circle (once, dismissible).
        if (!hintSeen && filteredCoupons.isNotEmpty()) {
            item(key = "used_hint") {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "点卡片右侧圆圈，标记这张券已用",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            hintSeen = true
                            context.getSharedPreferences(HINT_PREFS, Context.MODE_PRIVATE)
                                .edit().putBoolean(KEY_USED_HINT_SEEN, true).apply()
                        }) {
                            Text("知道了")
                        }
                    }
                }
            }
        }

        when (couponsState) {
            is UiState.Loading -> item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
            is UiState.Error -> item(key = "error") {
                EmptyWalletState(
                    title = "读取失败",
                    subtitle = couponsState.message
                )
            }
            is UiState.Success -> {
                if (filteredCoupons.isEmpty()) {
                    item(key = "empty") {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyWalletState(
                                title = when {
                                    filterState.searchQuery.isNotBlank() -> "没有找到匹配的卡券"
                                    filterState.activeTab == FilterTab.EXPIRED -> "没有已过期的卡券"
                                    filterState.activeTab == FilterTab.USED -> "还没有使用记录"
                                    filterState.activeTab == FilterTab.EXPIRING_SOON -> "7 天内没有要到期的卡券"
                                    else -> "还没有卡券"
                                },
                                subtitle = "把奶茶券、咖啡券、外卖券收进来，到期前提醒你"
                            )
                            if (filterState.activeTab == FilterTab.ACTIVE &&
                                filterState.searchQuery.isBlank()
                            ) {
                                Button(
                                    onClick = onAddClick,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.testTag("empty_add_button")
                                ) {
                                    Text("添加第一张卡券")
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                } else if (grouped) {
                    val groups = listOf(
                        "今天到期" to filteredCoupons.filter { it.daysRemaining(today) == 0L },
                        "3 天内到期" to filteredCoupons.filter { it.daysRemaining(today) in 1L..3L },
                        "本周到期" to filteredCoupons.filter { it.daysRemaining(today) in 4L..7L },
                        "更晚到期" to filteredCoupons.filter { it.daysRemaining(today) > 7L }
                    )
                    groups.forEach { (label, coupons) ->
                        if (coupons.isNotEmpty()) {
                            item(key = "group_$label") {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (label == "今天到期" || label == "3 天内到期") {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                                )
                            }
                            items(coupons, key = { it.id }) { coupon ->
                                TicketCouponCard(
                                    coupon = coupon,
                                    onClick = { onCouponClick(coupon) },
                                    onToggleUsed = { onToggleUsed(coupon) }
                                )
                            }
                        }
                    }
                } else {
                    items(filteredCoupons, key = { it.id }) { coupon ->
                        TicketCouponCard(
                            coupon = coupon,
                            onClick = { onCouponClick(coupon) },
                            onToggleUsed = { onToggleUsed(coupon) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = MaterialTheme.colorScheme.secondaryContainer
)

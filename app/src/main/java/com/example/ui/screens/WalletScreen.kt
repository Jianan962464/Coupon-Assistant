package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.FilterTab
import com.example.model.SortOption
import com.example.ui.components.EmptyWalletState
import com.example.ui.components.TicketCouponCard
import com.example.ui.components.formatMoney
import com.example.ui.components.icon
import com.example.ui.state.UiState
import com.example.ui.state.WalletFilterState
import com.example.ui.state.WalletSummary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TerracottaDeep
import com.example.ui.theme.TerracottaPrimary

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
    var sortExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wallet_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Editorial summary card
        item(key = "summary_hero") {
            WalletHeroCard(
                summary = summary,
                onUrgentClick = { onTabSelected(FilterTab.EXPIRING_SOON) }
            )
        }

        // Search bar + Sort menu
        item(key = "search_sort_row") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("搜索商户、券名或来源...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "清除搜索"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("wallet_search_input")
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(52.dp)
                    ) {
                        IconButton(
                            onClick = { sortExpanded = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sort,
                                contentDescription = "排序方式",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sortExpanded,
                        onDismissRequest = { sortExpanded = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (option == filterState.sortOption) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = if (option == filterState.sortOption) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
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

        // Primary status filter tabs
        item(key = "status_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterTab.entries.forEach { tab ->
                    val count = when (tab) {
                        FilterTab.ACTIVE -> summary.activeCount
                        FilterTab.EXPIRING_SOON -> summary.expiringSoonCount
                        FilterTab.EXPIRED -> summary.expiredCount
                        FilterTab.USED -> summary.usedCount
                    }
                    val selected = filterState.activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { onTabSelected(tab) },
                        label = { Text("${tab.label} ($count)") },
                        shape = RoundedCornerShape(100.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        // Category chips
        item(key = "category_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterState.selectedCategory == null,
                    onClick = { onCategorySelected(null) },
                    label = { Text("全部分类") },
                    shape = RoundedCornerShape(100.dp)
                )
                CouponCategory.entries.forEach { category ->
                    val selected = filterState.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelected(category) },
                        leadingIcon = {
                            Icon(
                                imageVector = category.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(category.label) },
                        shape = RoundedCornerShape(100.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }
        }

        when (couponsState) {
            is UiState.Loading -> {
                item(key = "loading_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error_state") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = couponsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            is UiState.Success -> {
                if (filteredCoupons.isEmpty()) {
                    item(key = "empty_state") {
                        val (emptyTitle, emptySubtitle) = when {
                            filterState.searchQuery.isNotBlank() || filterState.selectedCategory != null ->
                                "没有找到匹配的卡券" to "试试清除搜索关键词或切换筛选分类"
                            filterState.activeTab == FilterTab.EXPIRING_SOON ->
                                "近期没有临期卡券" to "7 天内即将到期的可用卡券会显示在这里"
                            filterState.activeTab == FilterTab.EXPIRED ->
                                "太棒了，没有过期浪费" to "及时核销卡券，省钱又省心"
                            filterState.activeTab == FilterTab.USED ->
                                "还没有已核销的记录" to "使用卡券后点击右侧圆圈即可记录已省金额"
                            else ->
                                "卡券夹还是空的" to "点击右下角「添加卡券」记录第一张优惠券或礼品卡吧"
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyWalletState(title = emptyTitle, subtitle = emptySubtitle)
                            if (filterState.activeTab == FilterTab.ACTIVE &&
                                filterState.searchQuery.isBlank() &&
                                filterState.selectedCategory == null
                            ) {
                                TextButton(
                                    onClick = onAddClick,
                                    modifier = Modifier.testTag("empty_add_coupon_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("立即添加第一张卡券")
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredCoupons,
                        key = { it.id.ifBlank { "${it.merchant}_${it.expiryEpochDay}" } }
                    ) { coupon ->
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
private fun WalletHeroCard(
    summary: WalletSummary,
    onUrgentClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            TerracottaPrimary,
                            TerracottaDeep
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "可用卡券预计价值",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(summary.activeValueTotal),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }
                    if (summary.expiringSoonCount > 0) {
                        Surface(
                            onClick = onUrgentClick,
                            shape = RoundedCornerShape(100.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.testTag("hero_urgent_chip")
                        ) {
                            Text(
                                text = "${summary.expiringSoonCount} 张即将到期",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroMetric(label = "可用张数", value = "${summary.activeCount}")
                    HeroMetric(label = "7日内到期", value = "${summary.expiringSoonCount}")
                    HeroMetric(label = "累计已省", value = formatMoney(summary.savedValueTotal))
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}

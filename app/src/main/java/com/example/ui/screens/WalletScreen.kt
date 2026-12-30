package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.FilterTab
import com.example.model.SortOption
import com.example.ui.components.EmptyWalletState
import com.example.ui.components.SegmentedTrack
import com.example.ui.components.SelectOption
import com.example.ui.components.TicketCouponCard
import com.example.ui.state.UiState
import com.example.ui.state.WalletFilterState
import com.example.ui.state.WalletSummary

private const val HINT_PREFS = "coupon_ui_hints"
private const val KEY_USED_HINT_SEEN = "used_circle_hint_seen_v2"


/**
 * Reports a shorter layout height than the row's 48dp touch height,
 * with the ink anchored at the top. Adjacent rows' touch areas
 * overlap slightly (later rows win the shared strip, ink stays
 * tappable), visual gaps land at 8-12dp, and the column's measured
 * height matches what is drawn, so the list viewport below is
 * never shifted or clipped.
 */
private fun Modifier.compactRow(reportedHeight: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, reportedHeight.roundToPx()) {
            placeable.placeRelative(0, 0)
        }
    }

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
    val statusOptions = remember(filterState.activeTab, onTabSelected) {
        FilterTab.entries.map { tab ->
            SelectOption(tab.label, filterState.activeTab == tab) { onTabSelected(tab) }
        }
    }

    val listState = rememberLazyListState()
    // Switching status/category/search returns the card list to the
    // top; with the header fixed above the list, staying scrolled
    // deep into a freshly filtered list would be disorienting.
    LaunchedEffect(
        filterState.activeTab,
        filterState.selectedCategory,
        filterState.searchQuery
    ) {
        listState.scrollToItem(0)
    }

    // Fixed header (summary / search / filters / hint) above a
    // card-only scrolling list. These used to be LazyColumn items,
    // so scrolling down carried the summary and both filter rows
    // off screen with the cards.
    Column(modifier = modifier.fillMaxSize()) {
      Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp)
      ) {
        // Compact summary: expiry first, no value hero. Only the
        // expiring part carries amber; the total stays gray so the
        // warning keeps its weight. Tapping the amber part jumps
        // to the expiring-soon filter.
        // Visual gaps between title / summary / status / category /
        // first card are 8-12dp via compactRow reported heights;
        // touch rows stay 48dp. Summary ink sits 4dp below the row
        // top, about 10dp under the title text, fully visible.
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .height(48.dp)
                .compactRow(30.dp)
                .padding(top = 4.dp)
        ) {
            val grayStyle = MaterialTheme.typography.bodySmall
            val grayColor = MaterialTheme.colorScheme.onSurfaceVariant
            when {
                summary.activeCount == 0 -> Text(
                    text = "暂无可用卡券",
                    style = grayStyle,
                    color = grayColor
                )
                summary.expiringWithin3Count > 0 -> {
                    Text(
                        text = "共 ${summary.activeCount} 张可用 · ",
                        style = grayStyle,
                        color = grayColor,
                    )
                    Text(
                        text = "${summary.expiringWithin3Count} 张 3 天内到期",
                        style = grayStyle,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onTabSelected(FilterTab.EXPIRING_SOON) }
                            .padding(horizontal = 4.dp)
                            .semantics {
                                contentDescription =
                                    "查看 ${summary.expiringWithin3Count} 张 3 天内到期的卡券"
                            }
                    )
                }
                else -> Text(
                    text = "共 ${summary.activeCount} 张可用 · 近 3 天无到期",
                    style = grayStyle,
                    color = grayColor
                )
            }
        }

        // Search + sort: hidden while the wallet is small (<8 coupons),
        // shown once there are enough coupons to need it. Never hide
        // mid-search, so a typed query cannot strand the user.
        val showSearchRow = summary.totalCount >= 8 ||
            filterState.searchQuery.isNotEmpty()
        if (showSearchRow) {
            Spacer(modifier = Modifier.height(8.dp))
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
                        // Same 52dp height as the sort button beside it;
                        // the field's default 56dp made the row uneven.
                        .height(52.dp)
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

        // Status track only; category filtering sits behind the
        // title funnel. A selected category shows as a removable
        // chip under the track; all-categories shows nothing.
        if (showSearchRow) {
            Spacer(modifier = Modifier.height(8.dp))
        }
        SegmentedTrack(
            options = statusOptions,
            modifier = Modifier.compactRow(44.dp)
        )
        filterState.selectedCategory?.let { category ->
            Row(modifier = Modifier.padding(top = 8.dp)) {
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme
                                .onSecondaryContainer
                        )
                        IconButton(
                            onClick = { onCategorySelected(null) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("category_chip_clear")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "清除分类筛选",
                                tint = MaterialTheme.colorScheme
                                    .onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // First-use hint for the mark-used circle (once, dismissible).
        if (!hintSeen && filteredCoupons.isNotEmpty()) {
            Spacer(
                modifier = Modifier.height(
                    if (filterState.selectedCategory != null) 8.dp else 12.dp
                )
            )
            run {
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

      }

      LazyColumn(
        state = listState,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("wallet_screen_list"),
        // Bottom padding keeps the last card fully visible above the
        // add button when scrolled to the end.
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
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
                                    filterState.activeTab == FilterTab.EXPIRING_SOON -> "3 天内没有要到期的卡券"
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
                } else {
                    items(
                        filteredCoupons,
                        key = { it.id },
                        contentType = { "coupon" }
                    ) { coupon ->
                        TicketCouponCard(
                            coupon = coupon,
                            onClick = { onCouponClick(coupon) },
                            onToggleUsed = { onToggleUsed(coupon) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = tween(220),
                                fadeOutSpec = tween(180)
                            )
                        )
                    }
                }
            }
        }
    }
    }
}

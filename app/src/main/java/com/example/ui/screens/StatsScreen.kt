package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.formatMoney
import com.example.ui.state.WalletSummary

@Composable
fun StatsScreen(
    summary: WalletSummary,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("stats_screen_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Only numbers the data can prove. Face value is not "saved money".
        item(key = "core_stats") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    StatRow(
                        label = "已核销张数",
                        value = "${summary.usedCount} 张"
                    )
                    StatDivider()
                    StatRow(
                        label = "已核销面值",
                        value = formatMoney(summary.usedValueTotal)
                    )
                    StatDivider()
                    StatRow(
                        label = "过期未使用面值",
                        value = formatMoney(summary.expiredValueTotal),
                        valueColor = if (summary.expiredValueTotal > 0.0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
        if (summary.monthUsedCount > 0) {
            item(key = "month_stats") {
                StatSection(title = "本月核销") {
                    StatRow(label = "本月核销张数", value = "${summary.monthUsedCount} 张")
                    StatDivider()
                    StatRow(label = "本月核销面值", value = formatMoney(summary.monthUsedValue))
                }
            }
        }
        if (summary.expiringList.isNotEmpty()) {
            item(key = "expiring_list") {
                StatSection(title = "3 天内到期") {
                    summary.expiringList.forEachIndexed { index, (merchant, days) ->
                        if (index > 0) StatDivider()
                        StatRow(
                            label = merchant,
                            value = when (days) {
                                0L -> "今天到期"
                                1L -> "明天到期"
                                else -> "剩 $days 天"
                            },
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        if (summary.typeDistribution.isNotEmpty()) {
            item(key = "type_distribution") {
                StatSection(title = "类型分布") {
                    summary.typeDistribution.forEachIndexed { index, (label, count) ->
                        if (index > 0) StatDivider()
                        StatRow(label = label, value = "$count 张")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun StatDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(start = 16.dp)
    )
}

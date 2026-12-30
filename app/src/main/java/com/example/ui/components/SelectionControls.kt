package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** One selectable option rendered inside a segmented track or equal grid. */
data class SelectOption(
    val label: String,
    val selected: Boolean,
    val icon: ImageVector? = null,
    val onClick: () -> Unit
)

private val TrackShape = RoundedCornerShape(100.dp)
private val SegmentShape = RoundedCornerShape(100.dp)

/**
 * iOS-style segmented control: one light-gray capsule track, equal-width
 * segments inside. Selected segment gets the brand-blue container; the
 * track edges align with neighbouring full-width controls.
 */
@Composable
fun SegmentedTrack(
    options: List<SelectOption>,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val selectedIndex = options.indexOfFirst { it.selected }.coerceAtLeast(0)
    // The white selected pill slides between segments (transform only,
    // 220ms) instead of teleporting; no shadow layer to re-render.
    val indicatorFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 220),
        label = "segmentIndicator"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp)
    ) {
        if (options.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(1f / options.size)
                    .height(32.dp)
                    .graphicsLayer {
                        // +2dp row gap per step so the pill lands
                        // exactly under each segment.
                        translationX = indicatorFraction * (size.width + 2.dp.toPx())
                    }
                    .clip(SegmentShape)
                    .background(if (dark) Color(0xFF4B545F) else Color.White)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                Segment(
                    option = option,
                    showBackground = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Scrollable variant for long option lists: every segment is exactly one
 * quarter of the visible track width (4-character standard), so the first
 * four sit flush inside the track and the rest scroll at the same width.
 */
@Composable
fun ScrollableSegmentedTrack(
    options: List<SelectOption>,
    modifier: Modifier = Modifier,
    visibleSegments: Int = 4
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Track padding 3dp each side + 2dp gaps between visible segments.
        val segmentWidth = (maxWidth - 6.dp - 2.dp * (visibleSegments - 1)) / visibleSegments
        // The track itself is fixed to the visible width: its rounded ends
        // stay on screen and the scrolling segments are clipped inside it.
        // (Painting the track on the wider scrolling row pushed the right
        // rounded corner off-screen, leaving a square cut edge.)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(TrackShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEach { option ->
                    Segment(
                        option = option,
                        modifier = Modifier.width(segmentWidth)
                    )
                }
            }
        }
    }
}

/**
 * Secondary-level text tabs: no track background, plain labels only.
 * Unselected gray, selected brand-blue bold with a small dot beneath.
 * Same equal-width quarter segments and horizontal scrolling as the
 * track variant, but shorter, so it reads as the lesser hierarchy
 * under a SegmentedTrack.
 */
@Composable
fun ScrollableTextTabs(
    options: List<SelectOption>,
    modifier: Modifier = Modifier,
    visibleSegments: Int = 4
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // 4 full segments + a half-peeking fifth, so the row reads
        // as horizontally scrollable instead of ending flush.
        val segmentWidth = maxWidth / (visibleSegments + 0.5f)
        val scrollState = rememberScrollState()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val selectedIndex = options.indexOfFirst { it.selected }
        // Keep the selected tab visible: scroll so it sits with one
        // neighbour before it, never flush against the left edge.
        LaunchedEffect(selectedIndex, segmentWidth) {
            if (selectedIndex > 0) {
                val segmentPx = with(density) { segmentWidth.toPx() }
                val viewportPx = with(density) { maxWidth.toPx() }
                val start = selectedIndex * segmentPx
                val end = start + segmentPx
                val visibleStart = scrollState.value.toFloat()
                val visibleEnd = visibleStart + viewportPx
                // Already fully visible (the common tap case): don't
                // shift the row under the user's finger.
                if (start < visibleStart || end > visibleEnd) {
                    val target = ((selectedIndex - 1) * segmentPx).toInt()
                        .coerceAtLeast(0)
                    scrollState.animateScrollTo(target)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                Column(
                    modifier = Modifier
                        .width(segmentWidth)
                        .height(28.dp)
                        // Capsule clip before clickable so the press
                        // ripple is rounded, not a square block.
                        .clip(SegmentShape)
                        .clickable(onClick = option.onClick),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val tabColor by animateColorAsState(
                        targetValue = if (option.selected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 200),
                        label = "tabColor"
                    )
                    val dotAlpha by animateFloatAsState(
                        targetValue = if (option.selected) 1f else 0f,
                        animationSpec = tween(durationMillis = 200),
                        label = "tabDotAlpha"
                    )
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = tabColor,
                        fontWeight = if (option.selected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .graphicsLayer { alpha = dotAlpha }
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }
        }
    }
}

@Composable
private fun Segment(option: SelectOption, modifier: Modifier = Modifier, showBackground: Boolean = true) {
    val dark = isSystemInDarkTheme()
    val textColor by animateColorAsState(
        targetValue = if (option.selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "segmentTextColor"
    )
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(SegmentShape)
            .background(
                if (showBackground && option.selected) {
                    if (dark) Color(0xFF4B545F) else Color.White
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = option.onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

/**
 * Equal-width chip grid: fixed column count, every cell the same width and
 * height (4-character standard), icon + label centered, uniform gaps and
 * edge margins. Short last rows are padded with empty cells so columns
 * stay aligned.
 */
@Composable
fun EqualChipGrid(
    options: List<SelectOption>,
    modifier: Modifier = Modifier,
    columns: Int = 3
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.chunked(columns).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowOptions.forEach { option ->
                    GridChip(option = option, modifier = Modifier.weight(1f))
                }
                repeat(columns - rowOptions.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GridChip(option: SelectOption, modifier: Modifier = Modifier) {
    val selected = option.selected
    val chipBg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 200),
        label = "chipBg"
    )
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(SegmentShape)
            .background(chipBg)
            .border(
                width = 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = SegmentShape
            )
            .clickable(onClick = option.onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (option.icon != null) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = option.label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * One horizontally scrolling row of capsule chips (editor type /
 * category pickers). Auto-scrolls so the selected chip is visible,
 * including on first composition when editing an existing coupon.
 */
@Composable
fun ScrollableChipRow(
    options: List<SelectOption>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val selectedIndex = options.indexOfFirst { it.selected }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex > 0) {
            listState.animateScrollToItem(selectedIndex)
        }
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(options, key = { _, option -> option.label }) { _, option ->
            GridChip(option = option, modifier = Modifier.padding(horizontal = 2.dp))
        }
    }
}

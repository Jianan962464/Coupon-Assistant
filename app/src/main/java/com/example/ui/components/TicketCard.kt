package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.CouponStatus
import com.example.model.VoucherType
import com.example.model.CouponUrgency
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.UrgentRedDark
import com.example.ui.theme.UrgentRedSoft
import com.example.ui.theme.UrgentRedSoftDark
import com.example.ui.theme.UsedSlate
import com.example.ui.theme.UsedSlateDark
import com.example.ui.theme.UsedSlateSoft
import com.example.ui.theme.UsedSlateSoftDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberSoft
import com.example.ui.theme.WarningAmberSoftDark
import com.example.ui.theme.WarningAmberTint
import com.example.ui.theme.WarningAmberTintDark
import com.example.util.DateUtils

fun CouponCategory.icon(): ImageVector = when (this) {
    CouponCategory.FOOD -> Icons.Rounded.Restaurant
    CouponCategory.COFFEE -> Icons.Rounded.LocalCafe
    CouponCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    CouponCategory.GROCERY -> Icons.Rounded.LocalGroceryStore
    CouponCategory.TRAVEL -> Icons.Rounded.DirectionsCar
    CouponCategory.ENTERTAINMENT -> Icons.Rounded.LocalMovies
    CouponCategory.GIFT_CARD -> Icons.Rounded.CardGiftcard
    CouponCategory.MEMBERSHIP -> Icons.Rounded.WorkspacePremium
    CouponCategory.OTHER -> Icons.Rounded.ConfirmationNumber
}

/** Foreground/background pair for an urgency badge. Color means state only. */
@Composable
fun urgencyColors(urgency: CouponUrgency): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (urgency) {
        CouponUrgency.EXPIRED ->
            (if (dark) UrgentRedDark else UrgentRed) to
                (if (dark) UrgentRedSoftDark else UrgentRedSoft)
        CouponUrgency.TODAY, CouponUrgency.URGENT ->
            (if (dark) WarningAmberDark else WarningAmber) to
                (if (dark) WarningAmberSoftDark else WarningAmberSoft)
        CouponUrgency.SOON ->
            MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.surfaceVariant
        CouponUrgency.HEALTHY ->
            MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.surfaceVariant
        CouponUrgency.USED ->
            (if (dark) UsedSlateDark else UsedSlate) to
                (if (dark) UsedSlateSoftDark else UsedSlateSoft)
    }
}

@Composable
fun UrgencyBadge(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = bg, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private val PureNumberRegex = Regex("^\\d+(\\.\\d+)?$")
private val FullReductionRegex = Regex("^(\\d+(?:\\.\\d+)?)\\s*-\\s*(\\d+(?:\\.\\d+)?)$")

/**
 * Full-reduction voucher entered as "threshold-discount" (70-30)
 * displays as "70减30" on one line. Returns null for any other
 * format, which displays as-is.
 */
fun fullReductionDisplay(coupon: Coupon): String? {
    if (coupon.parsedType != VoucherType.FULL_REDUCTION) return null
    val match = FullReductionRegex.matchEntire(coupon.valueText.trim()) ?: return null
    return "${match.groupValues[1]}减${match.groupValues[2]}"
}

/**
 * Cash or exchange voucher with a purely numeric face value shows
 * as "30元" (number big, 元 one step smaller). Returns the number
 * text, or null when the value should display as-is （买1送1,
 * 100km, 8折…).
 */
fun cashYuanNumber(coupon: Coupon): String? {
    if (coupon.parsedType != VoucherType.CASH &&
        coupon.parsedType != VoucherType.EXCHANGE
    ) return null
    val value = coupon.valueText.trim()
    if (PureNumberRegex.matches(value)) return value
    if (value.isEmpty() && coupon.estimatedValue > 0.0) {
        val amount = coupon.estimatedValue
        return if (amount % 1.0 == 0.0) amount.toLong().toString()
        else amount.toString().trimEnd('0').trimEnd('.')
    }
    return null
}

/**
 * Ticket card: value stub + perforation line is the identity element.
 * Countdown carries the strongest weight; merchant next; value is support.
 * Right circle toggles used/active (48dp touch target).
 */
@Composable
fun TicketCouponCard(
    coupon: Coupon,
    onClick: () -> Unit,
    onToggleUsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Date math + annotated-string building are cached per coupon/day
    // instead of re-running (Calendar allocs included) on every
    // recomposition while scrolling.
    val today = remember { DateUtils.todayEpochDay() }
    val days = coupon.daysRemaining(today)
    val urgency = coupon.urgency(today)
    val used = coupon.parsedStatus == CouponStatus.USED
    val expired = urgency == CouponUrgency.EXPIRED
    val (badgeFg, _) = urgencyColors(urgency)

    // Countdown is the card's visual lead: the number runs ~20sp bold,
    // the surrounding words stay small as support.
    val countdownText = remember(coupon, today) { buildAnnotatedString {
        val small = SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)
        // Amber countdown sits at merchant-name level (16sp bold):
        // colour + card tint carry the urgency, not oversized type
        // shouting over the merchant. Expired keeps its red 20sp.
        val big = SpanStyle(
            fontSize = if (expired) 20.sp else 16.sp,
            fontWeight = FontWeight.Bold
        )
        when {
            used -> withStyle(SpanStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)) {
                append("已使用")
            }
            expired -> {
                withStyle(small) { append("已过期 ") }
                withStyle(big) { append("${-days}") }
                withStyle(small) { append(" 天") }
            }
            days == 0L -> withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)) {
                append("今天到期")
            }
            days == 1L -> withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)) {
                append("明天到期")
            }
            else -> {
                withStyle(small) { append("剩 ") }
                withStyle(big) { append("$days") }
                withStyle(small) { append(" 天") }
            }
        }
    } }
    val stubValue = coupon.valueText.ifBlank {
        if (coupon.estimatedValue > 0.0) formatMoney(coupon.estimatedValue)
        else coupon.parsedType.label
    }
    // Type appears once: in the subtitle. Only when there is no face
    // value does the stub fall back to the type label, and then the
    // subtitle drops it so it is not shown twice.
    val stubIsTypeLabel = coupon.valueText.isBlank() && coupon.estimatedValue <= 0.0
    val subtitle = listOf(
        coupon.title,
        if (stubIsTypeLabel) "" else coupon.parsedType.label,
        coupon.parsedCategory.label
    )
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")

    // Surface's own onClick clips the ripple to the card shape;
    // Modifier.clickable outside it ripples as a square.
    // Within-3-days cards get a pale amber tint (dark graphite gets
    // its deep counterpart) so urgency reads at a glance in a long
    // list, not only after reading the countdown text.
    val expiringSoon = !used && !expired && days in 0L..3L
    val dark = isSystemInDarkTheme()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (expiringSoon) {
            if (dark) WarningAmberTintDark else WarningAmberTint
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (expiringSoon) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Value stub
            Column(
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val yuanNumber = cashYuanNumber(coupon)
                val reductionText = fullReductionDisplay(coupon)
                val stubDisplayLength = yuanNumber?.let { it.length + 1 }
                    ?: reductionText?.length
                    ?: stubValue.length
                // Steps down with length so the stub stays one line
                // and never overflows its 78dp width.
                val stubNumberSize = when {
                    stubDisplayLength <= 3 -> 20.sp
                    stubDisplayLength <= 5 -> 16.sp
                    stubDisplayLength == 6 -> 14.sp
                    else -> 12.sp
                }
                Text(
                    text = if (yuanNumber != null) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = stubNumberSize)) {
                                append(yuanNumber)
                            }
                            withStyle(
                                SpanStyle(fontSize = stubNumberSize * 0.65f)
                            ) { append("元") }
                        }
                    } else {
                        buildAnnotatedString { append(reductionText ?: stubValue) }
                    },
                    // Face value echoes the 20sp countdown number;
                    // longer text steps down so it never overflows the stub.
                    fontSize = stubNumberSize,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (used || expired) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
                // No type label under the value: the subtitle already
                // carries type · category, showing it here duplicates.
            }

            // Perforation line
            val dashColor = MaterialTheme.colorScheme.outline
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
            Canvas(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            ) {
                drawLine(
                    color = dashColor,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 2f,
                    pathEffect = dashEffect
                )
            }

            // Merchant + countdown
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = coupon.parsedCategory.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = coupon.merchant,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                // All three lines share the icon's left edge: no indent,
                // so type / expiry lines don't leave a blank column.
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Third line: expiry date (quiet) + remaining days
                // (bold, semantic color) on one baseline, left aligned
                // with the icon edge above.
                Row {
                    Text(
                        text = if (expiringSoon) {
                            // "12月31日 · 明天到期": the countdown
                            // already says 到期, don't say it twice.
                            "${DateUtils.formatShortEpochDay(coupon.expiryEpochDay)} · "
                        } else {
                            "${DateUtils.formatShortEpochDay(coupon.expiryEpochDay)}到期 · "
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .alignByBaseline()
                            .weight(1f, fill = false)
                    )
                    Text(
                        text = countdownText,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }

            // Right side: mark-used circle only, vertically centered.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(start = 8.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleUsed)
                        .semantics {
                            contentDescription = if (used) "恢复为可用" else "标记已用"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val checkScale by animateFloatAsState(
                        targetValue = if (used) 1f else 0.6f,
                        // Snappier spring (~250ms settle) instead of a
                        // long medium-bouncy wobble.
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "usedCheckScale"
                    )
                    if (used) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary,
                            // graphicsLayer reads the animated value in
                            // the draw phase only: no recomposition
                            // per animation frame.
                            modifier = Modifier.graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(16.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.5.dp,
                                MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.size(26.dp)
                        ) {
                            // Faint check as an affordance hint before use.
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        .copy(alpha = 0.35f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyWalletState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.ConfirmationNumber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

fun formatMoney(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        "¥${amount.toLong()}"
    } else {
        "¥%.1f".format(amount)
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.CouponUrgency
import com.example.ui.theme.HealthySage
import com.example.ui.theme.HealthySageSoft
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.UrgentRedSoft
import com.example.ui.theme.UsedSlate
import com.example.ui.theme.UsedSlateSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import com.example.util.DateUtils
import com.example.ui.theme.CategoryCoffee
import com.example.ui.theme.CategoryCoffeeDark
import com.example.ui.theme.CategoryShopping
import com.example.ui.theme.CategoryShoppingDark
import com.example.ui.theme.CategoryTravel
import com.example.ui.theme.CategoryTravelDark
import com.example.ui.theme.CategoryEntertainment
import com.example.ui.theme.CategoryEntertainmentDark
import com.example.ui.theme.CategoryMembership
import com.example.ui.theme.CategoryMembershipDark
import com.example.ui.theme.UrgentRedDark
import com.example.ui.theme.UrgentRedSoftDark
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberSoftDark
import com.example.ui.theme.HealthySageDark
import com.example.ui.theme.HealthySageSoftDark
import com.example.ui.theme.UsedSlateDark
import com.example.ui.theme.UsedSlateSoftDark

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

@Composable
fun CouponCategory.accentColor(): Color {
    val dark = isSystemInDarkTheme()
    return when (this) {
        CouponCategory.FOOD -> MaterialTheme.colorScheme.primary
        CouponCategory.COFFEE -> if (dark) CategoryCoffeeDark else CategoryCoffee
        CouponCategory.SHOPPING -> if (dark) CategoryShoppingDark else CategoryShopping
        CouponCategory.GROCERY -> MaterialTheme.colorScheme.secondary
        CouponCategory.TRAVEL -> if (dark) CategoryTravelDark else CategoryTravel
        CouponCategory.ENTERTAINMENT -> if (dark) CategoryEntertainmentDark else CategoryEntertainment
        CouponCategory.GIFT_CARD -> MaterialTheme.colorScheme.tertiary
        CouponCategory.MEMBERSHIP -> if (dark) CategoryMembershipDark else CategoryMembership
        CouponCategory.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun urgencyColors(urgency: CouponUrgency): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (urgency) {
        CouponUrgency.EXPIRED, CouponUrgency.TODAY, CouponUrgency.URGENT ->
            if (dark) UrgentRedDark to UrgentRedSoftDark else UrgentRed to UrgentRedSoft
        CouponUrgency.SOON ->
            if (dark) WarningAmberDark to WarningAmberSoftDark else WarningAmber to WarningAmberSoft
        CouponUrgency.HEALTHY ->
            if (dark) HealthySageDark to HealthySageSoftDark else HealthySage to HealthySageSoft
        CouponUrgency.USED ->
            if (dark) UsedSlateDark to UsedSlateSoftDark else UsedSlate to UsedSlateSoft
    }
}

@Composable
fun TicketCouponCard(
    coupon: Coupon,
    onClick: () -> Unit,
    onToggleUsed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = DateUtils.todayEpochDay()
    val urgency = coupon.urgency(today)
    val days = coupon.daysRemaining(today)
    val (badgeFg, badgeBg) = urgencyColors(urgency)
    val catAccent = coupon.parsedCategory?.accentColor() ?: MaterialTheme.colorScheme.primary
    val isMuted = urgency == CouponUrgency.USED || urgency == CouponUrgency.EXPIRED
    val notchBg = MaterialTheme.colorScheme.background
    val dashColor = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (urgency == CouponUrgency.TODAY || urgency == CouponUrgency.URGENT) {
                UrgentRed.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        tonalElevation = if (isMuted) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isMuted) 0.78f else 1f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("coupon_card_${coupon.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left value stub
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(catAccent.copy(alpha = if (isMuted) 0.06f else 0.11f))
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Show what was filled: value first, else type, else a neutral icon.
                    if (coupon.valueText.isNotBlank()) {
                        Text(
                            text = coupon.valueText,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else catAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        val subLabel = coupon.minSpendText.ifBlank { coupon.parsedType?.label.orEmpty() }
                        if (subLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (coupon.parsedType != null) {
                        Text(
                            text = coupon.parsedType?.label.orEmpty(),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else catAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else catAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Perforated dashed tear-line with semicircular top/bottom notches
            Canvas(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
            ) {
                val centerX = size.width / 2f
                val notchRadius = 7.dp.toPx()
                // Dashed vertical line
                drawLine(
                    color = dashColor,
                    start = Offset(centerX, notchRadius + 4.dp.toPx()),
                    end = Offset(centerX, size.height - notchRadius - 4.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                        0f
                    )
                )
                // Top notch cutout
                drawCircle(
                    color = notchBg,
                    radius = notchRadius,
                    center = Offset(centerX, 0f)
                )
                // Bottom notch cutout
                drawCircle(
                    color = notchBg,
                    radius = notchRadius,
                    center = Offset(centerX, size.height)
                )
            }

            // Right details section
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = coupon.parsedCategory?.icon() ?: Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = catAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = coupon.merchant,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (coupon.title.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = coupon.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Accessible 48.dp touch target quick-toggle button
                    IconButton(
                        onClick = onToggleUsed,
                        modifier = Modifier.testTag("toggle_used_${coupon.id}")
                    ) {
                        Icon(
                            imageVector = if (urgency == CouponUrgency.USED) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = if (urgency == CouponUrgency.USED) {
                                "恢复为可用"
                            } else {
                                "标记为已使用"
                            },
                            tint = if (urgency == CouponUrgency.USED) {
                                HealthySage
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                ) {
                    UrgencyBadge(
                        text = if (urgency == CouponUrgency.USED) "已核销" else DateUtils.formatCountdown(days),
                        fg = badgeFg,
                        bg = badgeBg
                    )

                    if (coupon.source.isNotBlank()) {
                        Text(
                            text = coupon.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (urgency != CouponUrgency.USED) {
                        Icon(
                            imageVector = if (coupon.reminderEnabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = if (coupon.reminderEnabled) "已开启提醒" else "未开启提醒",
                            tint = if (coupon.reminderEnabled) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = DateUtils.formatShortEpochDay(coupon.expiryEpochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun UrgencyBadge(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyWalletState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_wallet_1798273089524)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.width(220.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_wallet_1798273089524,
                contentDescription = "空卡券夹插画",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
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

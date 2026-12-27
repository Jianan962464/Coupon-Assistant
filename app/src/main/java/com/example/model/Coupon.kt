package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.util.DateUtils
import java.util.UUID

enum class VoucherType(val label: String, val unitHint: String) {
    FULL_REDUCTION("满减券", "¥"),
    DISCOUNT("折扣券", "折"),
    CASH("代金券", "¥"),
    GIFT_CARD("礼品卡", "¥"),
    EXCHANGE("兑换券", "次"),
    MEMBERSHIP("会员权益", "项");

    companion object {
        fun fromRaw(raw: String): VoucherType =
            entries.firstOrNull { it.name == raw } ?: CASH

        fun fromRawOrNull(raw: String): VoucherType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class CouponCategory(val label: String) {
    FOOD("餐饮美食"),
    COFFEE("咖啡茶饮"),
    SHOPPING("购物电商"),
    GROCERY("商超便利"),
    TRAVEL("出行交通"),
    ENTERTAINMENT("休闲娱乐"),
    GIFT_CARD("礼品储值"),
    MEMBERSHIP("会员权益"),
    OTHER("其他");

    companion object {
        fun fromRaw(raw: String): CouponCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER

        fun fromRawOrNull(raw: String): CouponCategory? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class CouponStatus(val label: String) {
    ACTIVE("可用"),
    USED("已使用");

    companion object {
        fun fromRaw(raw: String): CouponStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class CouponUrgency {
    EXPIRED,
    TODAY,
    URGENT,   // 1..3 days
    SOON,     // 4..7 days
    HEALTHY,  // > 7 days
    USED
}

enum class FilterTab(val label: String) {
    ACTIVE("全部可用"),
    EXPIRING_SOON("即将到期"),
    EXPIRED("已过期"),
    USED("已使用")
}

enum class SortOption(val label: String) {
    EXPIRY_ASC("按到期时间"),
    VALUE_DESC("按面值排序"),
    CREATED_DESC("按添加时间")
}

@Entity(tableName = "coupons")
data class Coupon(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val merchant: String = "",
    val title: String = "",
    val valueText: String = "",
    val estimatedValue: Double = 0.0,
    val minSpendText: String = "",
    val voucherType: String = "",
    val category: String = "",
    val source: String = "",
    val code: String = "",
    val notes: String = "",
    val status: String = CouponStatus.ACTIVE.name,
    val expiryEpochDay: Long = 0L,
    val reminderEnabled: Boolean = true,
    val reminderLeadDays: Long = 3L,
    val usedAtEpochMillis: Long = 0L,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
) {
    val parsedType: VoucherType? get() = VoucherType.fromRawOrNull(voucherType)
    val parsedCategory: CouponCategory? get() = CouponCategory.fromRawOrNull(category)
    val parsedStatus: CouponStatus get() = CouponStatus.fromRaw(status)

    fun daysRemaining(today: Long = DateUtils.todayEpochDay()): Long =
        DateUtils.daysRemaining(expiryEpochDay, today)

    fun urgency(today: Long = DateUtils.todayEpochDay()): CouponUrgency {
        if (parsedStatus == CouponStatus.USED) return CouponUrgency.USED
        val days = daysRemaining(today)
        return when {
            days < 0 -> CouponUrgency.EXPIRED
            days == 0L -> CouponUrgency.TODAY
            days <= 3L -> CouponUrgency.URGENT
            days <= 7L -> CouponUrgency.SOON
            else -> CouponUrgency.HEALTHY
        }
    }

    fun isExpired(today: Long = DateUtils.todayEpochDay()): Boolean =
        parsedStatus == CouponStatus.ACTIVE && daysRemaining(today) < 0

    fun isExpiringWithin(days: Long, today: Long = DateUtils.todayEpochDay()): Boolean {
        if (parsedStatus != CouponStatus.ACTIVE) return false
        val remaining = daysRemaining(today)
        return remaining in 0..days
    }
}

data class CouponDraft(
    val existingId: String? = null,
    val merchant: String = "",
    val title: String = "",
    val valueText: String = "",
    val estimatedValueText: String = "",
    val minSpendText: String = "",
    val voucherType: VoucherType? = null,
    val category: CouponCategory? = null,
    val source: String = "",
    val code: String = "",
    val notes: String = "",
    val status: CouponStatus = CouponStatus.ACTIVE,
    val expiryEpochDay: Long = DateUtils.todayEpochDay() + 14L,
    val reminderEnabled: Boolean = true,
    val reminderLeadDays: Int = 3
)

val POPULAR_SOURCES = listOf(
    "微信卡包",
    "支付宝",
    "美团",
    "饿了么",
    "淘宝",
    "京东",
    "抖音",
    "大众点评",
    "线下实体"
)

val LEAD_DAY_OPTIONS = listOf(0, 1, 3, 7, 14, 30)

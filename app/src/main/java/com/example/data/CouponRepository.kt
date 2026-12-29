package com.example.data

import com.example.model.Coupon
import com.example.model.CouponStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CouponRepository(
    private val couponDao: CouponDao
) {
    fun observeCoupons(): Flow<List<Coupon>> = couponDao.observeAll()

    suspend fun addCoupon(coupon: Coupon): Result<String> {
        return try {
            validateCouponInput(coupon)
            val now = System.currentTimeMillis()
            val id = coupon.id.ifBlank { UUID.randomUUID().toString() }
            couponDao.insert(
                coupon.copy(
                    id = id,
                    merchant = coupon.merchant.trim().take(60),
                    title = coupon.title.trim().take(100),
                    valueText = coupon.valueText.trim().take(24),
                    estimatedValue = coupon.estimatedValue.coerceIn(0.0, 1_000_000.0),
                    minSpendText = coupon.minSpendText.trim().take(40),
                    source = coupon.source.trim().take(40),
                    code = coupon.code.trim().take(80),
                    notes = coupon.notes.trim().take(500),
                    expiryEpochDay = coupon.expiryEpochDay.coerceIn(1L, 100_000L),
                    reminderLeadDays = coupon.reminderLeadDays.coerceIn(0L, 90L),
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCoupon(coupon: Coupon): Result<Unit> {
        return try {
            require(coupon.id.isNotBlank()) { "卡券 ID 不能为空" }
            validateCouponInput(coupon)
            val now = System.currentTimeMillis()
            val originalCreatedAt = couponDao.getCreatedAt(coupon.id) ?: now
            couponDao.update(
                coupon.copy(
                    merchant = coupon.merchant.trim().take(60),
                    title = coupon.title.trim().take(100),
                    valueText = coupon.valueText.trim().take(24),
                    estimatedValue = coupon.estimatedValue.coerceIn(0.0, 1_000_000.0),
                    minSpendText = coupon.minSpendText.trim().take(40),
                    source = coupon.source.trim().take(40),
                    code = coupon.code.trim().take(80),
                    notes = coupon.notes.trim().take(500),
                    expiryEpochDay = coupon.expiryEpochDay.coerceIn(1L, 100_000L),
                    reminderLeadDays = coupon.reminderLeadDays.coerceIn(0L, 90L),
                    createdAtEpochMillis = originalCreatedAt,
                    updatedAtEpochMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setCouponStatus(couponId: String, newStatus: CouponStatus): Result<Unit> {
        return try {
            require(couponId.isNotBlank()) { "卡券 ID 不能为空" }
            val now = System.currentTimeMillis()
            val usedAt = if (newStatus == CouponStatus.USED) now else 0L
            couponDao.updateStatus(
                id = couponId,
                status = newStatus.name,
                usedAtEpochMillis = usedAt,
                updatedAt = now
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setCouponReminder(
        couponId: String,
        enabled: Boolean,
        leadDays: Long
    ): Result<Unit> {
        return try {
            require(couponId.isNotBlank()) { "卡券 ID 不能为空" }
            require(leadDays in 0L..90L) { "提醒提前天数需在 0 到 90 天之间" }
            couponDao.updateReminder(
                id = couponId,
                enabled = enabled,
                leadDays = leadDays,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        return try {
            require(couponId.isNotBlank()) { "卡券 ID 不能为空" }
            couponDao.deleteById(couponId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Bulk insert for backup import; same id overwrites, fields preserved as exported. */
    suspend fun importCoupons(coupons: List<Coupon>): Result<Int> {
        return try {
            var count = 0
            coupons.forEach { coupon ->
                validateCouponInput(coupon)
                couponDao.insert(
                    coupon.copy(
                        merchant = coupon.merchant.trim().take(60),
                        title = coupon.title.trim().take(100),
                        valueText = coupon.valueText.trim().take(24),
                        estimatedValue = coupon.estimatedValue.coerceIn(0.0, 1_000_000.0),
                        minSpendText = coupon.minSpendText.trim().take(40),
                        source = coupon.source.trim().take(40),
                        code = coupon.code.trim().take(80),
                        notes = coupon.notes.trim().take(500),
                        expiryEpochDay = coupon.expiryEpochDay.coerceIn(1L, 100_000L),
                        reminderLeadDays = coupon.reminderLeadDays.coerceIn(0L, 90L)
                    )
                )
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun validateCouponInput(coupon: Coupon) {
        val merchant = coupon.merchant.trim()
        val title = coupon.title.trim()
        val valueText = coupon.valueText.trim()
        require(merchant.length in 1..60) { "商户名称需为 1-60 个字符" }
        require(title.length <= 100) { "卡券标题不能超过 100 个字符" }
        require(valueText.length <= 24) { "面值/折扣不能超过 24 个字符" }
        require(coupon.estimatedValue in 0.0..1_000_000.0) { "预计价值超出有效范围" }
        require(coupon.minSpendText.trim().length <= 40) { "使用门槛不能超过 40 个字符" }
        require(coupon.source.trim().length <= 40) { "来源渠道不能超过 40 个字符" }
        require(coupon.code.trim().length <= 80) { "券码不能超过 80 个字符" }
        require(coupon.notes.trim().length <= 500) { "备注不能超过 500 个字符" }
        require(coupon.expiryEpochDay in 1L..100_000L) { "请选择有效的到期日期" }
        require(coupon.reminderLeadDays in 0L..90L) { "提醒天数需在 0-90 天内" }
    }
}

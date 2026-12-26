package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.Coupon
import kotlinx.coroutines.flow.Flow

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons ORDER BY expiryEpochDay ASC, estimatedValue DESC")
    fun observeAll(): Flow<List<Coupon>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(coupon: Coupon)

    @Update
    suspend fun update(coupon: Coupon)

    @Query(
        "UPDATE coupons SET status = :status, usedAtEpochMillis = :usedAtEpochMillis, updatedAtEpochMillis = :updatedAt WHERE id = :id"
    )
    suspend fun updateStatus(
        id: String,
        status: String,
        usedAtEpochMillis: Long,
        updatedAt: Long
    )

    @Query(
        "UPDATE coupons SET reminderEnabled = :enabled, reminderLeadDays = :leadDays, updatedAtEpochMillis = :updatedAt WHERE id = :id"
    )
    suspend fun updateReminder(
        id: String,
        enabled: Boolean,
        leadDays: Long,
        updatedAt: Long
    )

    @Query("DELETE FROM coupons WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT createdAtEpochMillis FROM coupons WHERE id = :id LIMIT 1")
    suspend fun getCreatedAt(id: String): Long?
}

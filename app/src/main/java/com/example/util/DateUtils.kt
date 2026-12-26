package com.example.util

import java.util.Calendar
import java.util.TimeZone

/**
 * Pure Calendar-based UTC epoch-day helper so the app works reliably on minSdk 24+
 * without requiring java.time core library desugaring.
 */
object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return dateToEpochDay(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH) + 1,
            local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateToEpochDay(year: Int, monthOneBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthOneBased - 1, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return dateToEpochDay(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH) + 1,
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun endOfCurrentMonthEpochDay(): Long {
        val local = Calendar.getInstance()
        val lastDay = local.getActualMaximum(Calendar.DAY_OF_MONTH)
        return dateToEpochDay(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH) + 1,
            lastDay
        )
    }

    fun formatEpochDay(epochDay: Long): String {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        val year = utc.get(Calendar.YEAR)
        val month = utc.get(Calendar.MONTH) + 1
        val day = utc.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    fun formatShortEpochDay(epochDay: Long): String {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        val month = utc.get(Calendar.MONTH) + 1
        val day = utc.get(Calendar.DAY_OF_MONTH)
        return "${month}月${day}日"
    }

    fun daysRemaining(expiryEpochDay: Long, today: Long = todayEpochDay()): Long =
        expiryEpochDay - today

    fun formatCountdown(daysRemaining: Long): String = when {
        daysRemaining < 0 -> "已过期 ${-daysRemaining} 天"
        daysRemaining == 0L -> "今天到期"
        daysRemaining == 1L -> "明天到期"
        daysRemaining <= 30 -> "剩 $daysRemaining 天"
        else -> "剩 $daysRemaining 天"
    }

    fun formatTime(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
}

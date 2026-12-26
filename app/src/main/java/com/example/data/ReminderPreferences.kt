package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.Coupon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voucher_reminder_prefs"
)

data class ReminderSettings(
    val dailyEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val defaultLeadDays: Int = 3
)

data class CachedReminderCoupon(
    val id: String,
    val merchant: String,
    val title: String,
    val valueText: String,
    val expiryEpochDay: Long,
    val reminderLeadDays: Long
)

class ReminderPreferences(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val DAILY_ENABLED = booleanPreferencesKey("daily_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DEFAULT_LEAD_DAYS = intPreferencesKey("default_lead_days")
    }

    val settingsFlow: Flow<ReminderSettings> = appContext.reminderDataStore.data.map { prefs ->
        ReminderSettings(
            dailyEnabled = prefs[Keys.DAILY_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            defaultLeadDays = prefs[Keys.DEFAULT_LEAD_DAYS] ?: 3
        )
    }

    suspend fun updateSettings(settings: ReminderSettings) {
        appContext.reminderDataStore.edit { prefs ->
            prefs[Keys.DAILY_ENABLED] = settings.dailyEnabled
            prefs[Keys.REMINDER_HOUR] = settings.reminderHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = settings.reminderMinute.coerceIn(0, 59)
            prefs[Keys.DEFAULT_LEAD_DAYS] = settings.defaultLeadDays.coerceIn(0, 90)
        }
        syncReceiverPrefs(settings)
    }

    private fun syncReceiverPrefs(settings: ReminderSettings) {
        appContext.getSharedPreferences(RECEIVER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, settings.dailyEnabled)
            .putInt(KEY_HOUR, settings.reminderHour)
            .putInt(KEY_MINUTE, settings.reminderMinute)
            .apply()
    }

    /**
     * Stores a compact JSON snapshot of active reminder-enabled coupons so the
     * AlarmManager BroadcastReceiver can deliver exact expiring coupon notifications
     * offline without launching the full Firestore client.
     */
    fun cacheUpcomingReminders(coupons: List<Coupon>) {
        val array = JSONArray()
        coupons
            .filter { it.reminderEnabled && it.status == "ACTIVE" && it.expiryEpochDay > 0L }
            .sortedBy { it.expiryEpochDay }
            .take(50)
            .forEach { coupon ->
                array.put(
                    JSONObject().apply {
                        put("id", coupon.id)
                        put("merchant", coupon.merchant)
                        put("title", coupon.title)
                        put("valueText", coupon.valueText)
                        put("expiryEpochDay", coupon.expiryEpochDay)
                        put("reminderLeadDays", coupon.reminderLeadDays)
                    }
                )
            }
        appContext.getSharedPreferences(RECEIVER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_COUPONS, array.toString())
            .apply()
    }

    fun clearCachedReminders() {
        appContext.getSharedPreferences(RECEIVER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CACHED_COUPONS)
            .apply()
    }

    companion object {
        const val RECEIVER_PREFS_NAME = "voucher_alarm_cache"
        const val KEY_ENABLED = "daily_enabled"
        const val KEY_HOUR = "reminder_hour"
        const val KEY_MINUTE = "reminder_minute"
        const val KEY_CACHED_COUPONS = "cached_coupons_json"

        fun loadCachedCoupons(context: Context): List<CachedReminderCoupon> {
            val raw = context.getSharedPreferences(RECEIVER_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CACHED_COUPONS, null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            CachedReminderCoupon(
                                id = obj.optString("id"),
                                merchant = obj.optString("merchant"),
                                title = obj.optString("title"),
                                valueText = obj.optString("valueText"),
                                expiryEpochDay = obj.optLong("expiryEpochDay", 0L),
                                reminderLeadDays = obj.optLong("reminderLeadDays", 3L)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

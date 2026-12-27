package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ReminderPreferences
import com.example.data.ReminderSettings
import com.example.util.DateUtils
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "coupon_expiry_reminders"
    private const val REQUEST_CODE_ALARM = 20261
    private const val NOTIFICATION_ID_DAILY = 9001
    private const val NOTIFICATION_ID_TEST = 9002

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "卡券到期提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "在优惠券、礼品卡和会员卡到期前发送提醒通知"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleDailyReminder(context: Context, settings: ReminderSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!settings.dailyEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAt = nextTriggerMillis(settings.reminderHour, settings.reminderMinute)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 60_000L) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        return target.timeInMillis
    }

    fun showExpiringNotification(context: Context, isTest: Boolean = false): Boolean {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val today = DateUtils.todayEpochDay()
        val dueCoupons = ReminderPreferences.loadCachedCoupons(context)
            .filter {
                val remaining = it.expiryEpochDay - today
                remaining in 0..it.reminderLeadDays
            }
            .sortedBy { it.expiryEpochDay }

        if (!isTest && dueCoupons.isEmpty()) return false

        val (title, body) = when {
            dueCoupons.isNotEmpty() -> {
                val first = dueCoupons.first()
                val days = first.expiryEpochDay - today
                val whenText = when {
                    days == 0L -> "今天到期"
                    days == 1L -> "明天到期"
                    else -> "${days}天后到期"
                }
                val header = if (dueCoupons.size == 1) {
                    "提醒：${first.merchant}卡券$whenText"
                } else {
                    "你有 ${dueCoupons.size} 张卡券即将到期"
                }
                val details = dueCoupons.take(3).joinToString("；") { item ->
                    val d = item.expiryEpochDay - today
                    val tag = if (d == 0L) "今天" else "${d}天"
                    val label = item.valueText.ifBlank { item.title }
                    if (label.isNotBlank()) "${item.merchant}「$label」($tag)" else "${item.merchant}卡券($tag)"
                }
                header to details
            }
            else -> {
                "卡券到期提醒已开启" to "目前没有临期卡券，有卡券进入提醒周期时我们会第一时间通知你。"
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(
                if (isTest) NOTIFICATION_ID_TEST else NOTIFICATION_ID_DAILY,
                notification
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.showExpiringNotification(context, isTest = false)
        // Reschedule for the next day
        val prefs = context.getSharedPreferences(
            ReminderPreferences.RECEIVER_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val settings = ReminderSettings(
            dailyEnabled = prefs.getBoolean(ReminderPreferences.KEY_ENABLED, true),
            reminderHour = prefs.getInt(ReminderPreferences.KEY_HOUR, 9),
            reminderMinute = prefs.getInt(ReminderPreferences.KEY_MINUTE, 0)
        )
        if (settings.dailyEnabled) {
            ReminderScheduler.scheduleDailyReminder(context, settings)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences(
            ReminderPreferences.RECEIVER_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val settings = ReminderSettings(
            dailyEnabled = prefs.getBoolean(ReminderPreferences.KEY_ENABLED, true),
            reminderHour = prefs.getInt(ReminderPreferences.KEY_HOUR, 9),
            reminderMinute = prefs.getInt(ReminderPreferences.KEY_MINUTE, 0)
        )
        if (settings.dailyEnabled) {
            ReminderScheduler.scheduleDailyReminder(context, settings)
        }
    }
}

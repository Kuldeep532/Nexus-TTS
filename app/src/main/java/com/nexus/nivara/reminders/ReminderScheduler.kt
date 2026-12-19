package com.nexus.nivara.reminders

import com.nexus.nivara.MainActivity
import com.nexus.nivara.data.EncryptedWellnessStore
import com.nexus.nivara.logic.CycleCalculator
import android.app.AlarmManager
import android.media.AudioAttributes
import android.net.Uri
import com.nexus.nivara.audio.NivaraSoundEffects
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import java.time.LocalDate
import java.time.ZoneId

object ReminderScheduler {
    private const val CHANNEL_SOUND_VIBRATE_ID = "nivara_private_reminders_sound_v3"
    private const val CHANNEL_SOUND_SILENT_ID = "nivara_private_reminders_sound_silent_v3"
    private const val CHANNEL_SILENT_VIBRATE_ID = "nivara_private_reminders_silent_vibrate_v3"
    private const val CHANNEL_SILENT_NO_VIBRATE_ID = "nivara_private_reminders_silent_no_vibrate_v3"
    private const val REQUEST_CODE = 7314
    private const val DAILY_REQUEST_CODE = 7315
    private const val DELIVERY_REQUEST_CODE = 7316
    private const val DELIVERY_NOTIFICATION_ID = 7317

    fun scheduleDailyCheckIn(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val preferences = context.getSharedPreferences("nivara_notification_preferences", Context.MODE_PRIVATE)
        preferences.edit()
            .putBoolean("daily_checkin_enabled", enabled)
            .putString("daily_checkin_time", formatTime(hour, minute))
            .putInt("daily_checkin_hour", hour.coerceIn(0, 23))
            .putInt("daily_checkin_minute", minute.coerceIn(0, 59))
            .apply()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!enabled) {
            alarm.cancel(dailyPendingIntent(context))
            NotificationManagerCompat.from(context).cancel(DAILY_REQUEST_CODE)
            return
        }
        scheduleNextDailyCheckIn(context, hour, minute)
    }

    private const val MAX_NOTIFICATIONS_PER_DAY = 2
    private const val DELIVERY_PREFERENCES = "nivara_notification_delivery"

    private fun sentToday(context: Context): Int {
        val preferences = context.getSharedPreferences(DELIVERY_PREFERENCES, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (preferences.getString("delivery_date", "") != today) return 0
        return preferences.getInt("delivery_count", 0)
    }

    private fun canDeliver(context: Context): Boolean =
        sentToday(context) < MAX_NOTIFICATIONS_PER_DAY

    private fun recordDelivery(context: Context) {
        val preferences = context.getSharedPreferences(DELIVERY_PREFERENCES, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val count = if (preferences.getString("delivery_date", "") == today) {
            preferences.getInt("delivery_count", 0)
        } else 0
        preferences.edit()
            .putString("delivery_date", today)
            .putInt("delivery_count", (count + 1).coerceAtMost(MAX_NOTIFICATIONS_PER_DAY))
            .apply()
    }

    private fun messageForToday(context: Context): String {
        val messages = com.nexus.nivara.data.OfflineMessageTemplates.notificationMessages
        if (messages.isEmpty()) return "Take a moment for yourself, whenever you need it."
        val index = (LocalDate.now().toEpochDay() + sentToday(context)).mod(messages.size.toLong()).toInt()
        return messages[index]
    }

    private fun hasCompletedTodayCheckIn(context: Context): Boolean {
        val preferences = context.getSharedPreferences("nivara_notification_preferences", Context.MODE_PRIVATE)
        return preferences.getString("daily_checkin_completed_date", "") == LocalDate.now().toString()
    }

    private fun formatTime(hour: Int, minute: Int): String {
        val suffix = if (hour < 12) "AM" else "PM"
        val displayHour = when (hour % 12) { 0 -> 12; else -> hour % 12 }
        return "$displayHour:%02d %s".format(minute.coerceIn(0, 59), suffix)
    }

    private fun scheduleNextDailyCheckIn(context: Context, hour: Int, minute: Int) {
        val now = java.time.LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, dailyPendingIntent(context))
    }

    private fun dailyPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyCheckInNotificationReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, DAILY_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun rescheduleDailyCheckInAfterBoot(context: Context) {
        val preferences = context.getSharedPreferences("nivara_notification_preferences", Context.MODE_PRIVATE)
        if (preferences.getBoolean("daily_checkin_enabled", false)) {
            scheduleNextDailyCheckIn(
                context,
                preferences.getInt("daily_checkin_hour", 9),
                preferences.getInt("daily_checkin_minute", 0)
            )
        }
    }

    fun isPeriodReminderAllowed(profile: com.nexus.nivara.data.UserProfile?): Boolean =
        profile?.remindersEnabled == true && !profile.pregnancyModeEnabled

    fun updatePeriodReminder(context: Context, records: List<com.nexus.nivara.data.CycleRecord>, profile: com.nexus.nivara.data.UserProfile?) {
        val activeProfile = profile?.takeIf { isPeriodReminderAllowed(it) }
        if (activeProfile == null) {
            cancel(context)
            return
        }
        val starts = records.filter { it.event == "start" }
            .mapNotNull { try { LocalDate.parse(it.date) } catch (_: Exception) { null } }
        val forecast = CycleCalculator.forecast(starts, activeProfile.usualCycleLength)
        val reminderDate = forecast?.nextPeriodStart?.minusDays(activeProfile.reminderDaysBefore.toLong())
        val cycleLength = forecast?.medianCycleLength
        if (reminderDate != null && cycleLength != null) {
            var nextReminderDate: LocalDate = reminderDate
            while (!nextReminderDate.isAfter(LocalDate.now())) {
                nextReminderDate = nextReminderDate.plusDays(cycleLength.toLong())
            }
            schedule(context, nextReminderDate, activeProfile.reminderHour, activeProfile.reminderMinute)
        } else {
            cancel(context)
        }
    }

    fun schedule(context: Context, date: LocalDate, hour: Int = 9, minute: Int = 0) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val triggerAt = date.atTime(safeHour, safeMinute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        scheduleAt(context, triggerAt)
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context))
        NotificationManagerCompat.from(context).cancel(REQUEST_CODE)
    }

    internal fun rescheduleAfterBoot(context: Context) {
        try {
            val store = EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin"))
            updatePeriodReminder(context, store.readCycles(), store.readProfile())
        } catch (_: Exception) {
            // Keep the user's preference. Nivara can retry after the next normal app launch.
        }
        rescheduleDailyCheckInAfterBoot(context)
        updateDeliveryReminder(context, runCatching {
            EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin")).readProfile()
        }.getOrNull())
    }

    fun updateDeliveryReminder(context: Context, profile: com.nexus.nivara.data.UserProfile?) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (profile?.pregnancyModeEnabled != true) {
            alarm.cancel(deliveryPendingIntent(context))
            NotificationManagerCompat.from(context).cancel(DELIVERY_NOTIFICATION_ID)
            return
        }
        val start = runCatching { LocalDate.parse(profile.pregnancyStartDate) }.getOrNull()
        if (start == null) {
            alarm.cancel(deliveryPendingIntent(context))
            NotificationManagerCompat.from(context).cancel(DELIVERY_NOTIFICATION_ID)
            return
        }
        val dueDate = start.plusDays(280)
        val today = LocalDate.now()
        if (dueDate.isBefore(today)) {
            alarm.cancel(deliveryPendingIntent(context))
            NotificationManagerCompat.from(context).cancel(DELIVERY_NOTIFICATION_ID)
            return
        }
        var trigger = dueDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (trigger <= System.currentTimeMillis()) {
            if (dueDate == today) trigger = System.currentTimeMillis() + 60_000L
            else {
                alarm.cancel(deliveryPendingIntent(context))
                return
            }
        }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, deliveryPendingIntent(context))
    }

    private fun deliveryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DeliveryDateNotificationReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, DELIVERY_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun showDeliveryDateNotification(context: Context) {
        val profile = runCatching {
            EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin")).readProfile()
        }.getOrNull() ?: return
        if (!profile.pregnancyModeEnabled) return
        val start = runCatching { LocalDate.parse(profile.pregnancyStartDate) }.getOrNull() ?: return
        if (start.plusDays(280) != LocalDate.now()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundEnabled = NivaraSoundEffects.isEnabled(context)
        val vibrationEnabled = NivaraSoundEffects.isNotificationVibrationEnabled(context)
        val soundResource = context.resources.getIdentifier("soft_mar_notification", "raw", context.packageName)
        val useSound = soundEnabled && soundResource != 0
        val channelId = when {
            useSound && vibrationEnabled -> "nivara_delivery_sound_vibrate_v1"
            useSound -> "nivara_delivery_sound_silent_v1"
            vibrationEnabled -> "nivara_delivery_silent_vibrate_v1"
            else -> "nivara_delivery_silent_v1"
        }
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(
                channelId, "Delivery date reminder", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "A reminder of the estimated pregnancy due date."
                setLockscreenVisibility(android.app.Notification.VISIBILITY_PRIVATE)
                enableVibration(vibrationEnabled)
                if (vibrationEnabled) setVibrationPattern(longArrayOf(0L, 90L, 70L, 90L))
                if (useSound) {
                    val uri = Uri.parse("android.resource://${context.packageName}/${soundResource}")
                    val attributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(uri, attributes)
                } else setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
        if (Build.VERSION.SDK_INT >= 26 &&
            manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE
        ) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, DELIVERY_REQUEST_CODE + 1, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(openPending)
            .setContentTitle("Estimated delivery date")
            .setContentText("Your estimated due date is today. This is a calendar estimate; please follow your maternity care team's guidance.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(DELIVERY_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notification access may have been revoked.
        }
    }

    private fun scheduleAt(context: Context, triggerAt: Long) {
        if (triggerAt <= System.currentTimeMillis()) {
            cancel(context)
            return
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderNotificationReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun showPrivateNotification(context: Context) {
        showPrivateNotification(context, dailyCheckIn = false)
    }

    internal fun showDailyCheckInNotification(context: Context) {
        showPrivateNotification(context, dailyCheckIn = true)
    }

    private fun showPrivateNotification(
        context: Context,
        dailyCheckIn: Boolean = false
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!canDeliver(context)) return false
        if (dailyCheckIn && hasCompletedTodayCheckIn(context)) return false

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundEnabled = NivaraSoundEffects.isEnabled(context)
        val vibrationEnabled = NivaraSoundEffects.isNotificationVibrationEnabled(context)
        val notificationSoundResource = context.resources.getIdentifier(
            "soft_mar_notification", "raw", context.packageName
        )
        val useNotificationSound = soundEnabled && notificationSoundResource != 0
        val channelId = when {
            useNotificationSound && vibrationEnabled -> CHANNEL_SOUND_VIBRATE_ID
            useNotificationSound -> CHANNEL_SOUND_SILENT_ID
            vibrationEnabled -> CHANNEL_SILENT_VIBRATE_ID
            else -> CHANNEL_SILENT_NO_VIBRATE_ID
        }
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(
                channelId, "Private reminders", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Nivara reminders."
                setLockscreenVisibility(android.app.Notification.VISIBILITY_PRIVATE)
                enableVibration(vibrationEnabled)
                if (vibrationEnabled) setVibrationPattern(longArrayOf(0L, 90L, 70L, 90L))
                if (useNotificationSound) {
                    val soundUri = Uri.parse("android.resource://${context.packageName}/${notificationSoundResource}")
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(soundUri, audioAttributes)
                } else {
                    setSound(null, null)
                }
            }
            manager.createNotificationChannel(channel)
        }
        if (Build.VERSION.SDK_INT >= 26 &&
            manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE
        ) return false
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context, REQUEST_CODE + 1, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(openAppPendingIntent)
            .setContentTitle(if (dailyCheckIn) "A moment for yourself" else "A gentle note from Nivara")
            .setContentText(messageForToday(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            val notificationId = if (dailyCheckIn) DAILY_REQUEST_CODE else REQUEST_CODE
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            recordDelivery(context)
            return true
        } catch (_: SecurityException) {
            // Notification access may have been revoked after the reminder was scheduled.
            return false
        }
    }
}

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderScheduler.showPrivateNotification(context)
        ReminderScheduler.rescheduleAfterBoot(context)
    }
}

class DailyCheckInNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val preferences = context.getSharedPreferences("nivara_notification_preferences", Context.MODE_PRIVATE)
        if (!preferences.getBoolean("daily_checkin_enabled", false)) return
        ReminderScheduler.showDailyCheckInNotification(context)
        ReminderScheduler.rescheduleDailyCheckInAfterBoot(context)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleAfterBoot(context)
        }
    }
}


class DeliveryDateNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderScheduler.showDeliveryDateNotification(context)
    }
}

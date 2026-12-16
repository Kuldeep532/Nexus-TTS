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
    private val monthlyPrivateReminderMessages = listOf(
        "A little pause for yourself can make the day feel lighter.",
        "Take today one step at a time. You deserve a little care.",
        "A gentle reminder to slow down and listen to what you need.",
        "Make a little space for yourself today. You matter too.",
        "One calm moment can be a lovely place to begin.",
        "Be kind to yourself today. Small steps are enough.",
        "A new month, a fresh moment to care for yourself.",
        "You do not have to do everything at once. Take your time.",
        "A quiet moment for yourself can make a difference.",
        "Remember to give yourself the same kindness you give others.",
        "Pause, breathe, and take the next step at your own pace.",
        "A little care for yourself is always worth making time for."
    )
    private val monthlyDailyCheckInMessages = listOf(
        "How are you feeling today? Take a moment to check in with yourself.",
        "A few words about today can help you understand what you need.",
        "Your day matters. Take a moment to notice how you are doing.",
        "No need to rush. Pause and record how today feels.",
        "Checking in with yourself is a small act of care.",
        "Every day is different. How has this one been for you?",
        "Take a breath and notice your mood, energy, and rest today.",
        "Your feelings deserve a little attention. How are you doing?",
        "A small check-in today can help you notice patterns over time.",
        "There is no perfect way to feel. Just note what feels true today.",
        "Make a little room for yourself. How has your day been?",
        "Before the day moves on, take a moment for yourself."
    )

    private fun monthlyMessage(messages: List<String>): String =
        messages[(LocalDate.now().monthValue - 1) % messages.size]

    private const val CHANNEL_SOUND_VIBRATE_ID = "nivara_private_reminders_sound_v3"
    private const val CHANNEL_SOUND_SILENT_ID = "nivara_private_reminders_sound_silent_v3"
    private const val CHANNEL_SILENT_VIBRATE_ID = "nivara_private_reminders_silent_vibrate_v3"
    private const val CHANNEL_SILENT_NO_VIBRATE_ID = "nivara_private_reminders_silent_no_vibrate_v3"
    private const val REQUEST_CODE = 7314
    private const val DAILY_REQUEST_CODE = 7315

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

    fun scheduleNextDayTestReminder(context: Context, hour: Int, minute: Int): Boolean {
        if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE == 0) return false
        val tomorrow = LocalDate.now().plusDays(1).atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val triggerAt = tomorrow.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, TestReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, 7416, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        return true
    }

    fun sendTestNotification(
        context: Context,
        stageLabel: String = "Notification delivery",
        notificationId: Int = REQUEST_CODE + 2
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return false
        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return false
        return showPrivateNotification(
            context,
            testNotification = true,
            testLabel = stageLabel,
            testNotificationId = notificationId
        )
    }

    internal fun showPrivateNotification(context: Context) {
        showPrivateNotification(context, testNotification = false, dailyCheckIn = false)
    }

    internal fun showDailyCheckInNotification(context: Context) {
        showPrivateNotification(context, testNotification = false, dailyCheckIn = true)
    }

    private fun showPrivateNotification(
        context: Context,
        testNotification: Boolean,
        dailyCheckIn: Boolean = false,
        testLabel: String? = null,
        testNotificationId: Int = REQUEST_CODE + 2
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return false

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
                description = "Gentle reminders from Nivara. Your personal details stay private."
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
            .setContentTitle(
                when {
                    testNotification -> "Nivara test: " + (testLabel ?: "Notification delivery")
                    dailyCheckIn -> "A moment for yourself"
                    else -> "A gentle note from Nivara"
                }
            )
            .setContentText(
                when {
                    testNotification -> "Testing step complete. " + (testLabel ?: "Notification delivery") + " is working."
                    dailyCheckIn -> monthlyMessage(monthlyDailyCheckInMessages)
                    else -> monthlyMessage(monthlyPrivateReminderMessages)
                }
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(
                when {
                    testNotification -> testNotificationId
                    dailyCheckIn -> DAILY_REQUEST_CODE
                    else -> REQUEST_CODE
                },
                notification
            )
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

class TestReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            ReminderScheduler.sendTestNotification(
                context,
                "Next-day profile timing check",
                7415
            )
        }
    }
}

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
    private const val CHANNEL_SOUND_ID = "nivara_private_reminders_sound_v2"
    private const val CHANNEL_SILENT_ID = "nivara_private_reminders_silent_v2"
    private const val REQUEST_CODE = 7314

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
            val profile = store.readProfile() ?: return
            if (!profile.remindersEnabled) return
            val starts = store.readCycles().filter { it.event == "start" }
                .mapNotNull { try { LocalDate.parse(it.date) } catch (_: Exception) { null } }
            val nextPeriod = CycleCalculator.forecast(starts, profile.usualCycleLength)?.nextPeriodStart
            val reminderDate = nextPeriod?.minusDays(profile.reminderDaysBefore.toLong())
            if (reminderDate != null && reminderDate.isAfter(LocalDate.now())) {
                schedule(context, reminderDate, profile.reminderHour, profile.reminderMinute)
            } else {
                cancel(context)
            }
        } catch (_: Exception) {
            // Keep the user's preference. Nivara can retry after the next normal app launch.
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

    fun sendTestNotification(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return false
        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return false
        return showPrivateNotification(context, testNotification = true)
    }

    internal fun showPrivateNotification(context: Context) {
        showPrivateNotification(context, testNotification = false)
    }

    private fun showPrivateNotification(context: Context, testNotification: Boolean): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return false

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundEnabled = NivaraSoundEffects.isEnabled(context)
        val notificationSoundResource = context.resources.getIdentifier(
            "soft_mar_notification", "raw", context.packageName
        )
        val useNotificationSound = soundEnabled && notificationSoundResource != 0
        val channelId = if (useNotificationSound) CHANNEL_SOUND_ID else CHANNEL_SILENT_ID
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(
                channelId, "Private reminders", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Private reminders created inside Nivara"
                setLockscreenVisibility(android.app.Notification.VISIBILITY_PRIVATE)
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
            .setContentTitle(if (testNotification) "Nivara test notification" else "Nivara reminder")
            .setContentText(
                if (testNotification) "This is a test message. Your notification settings are working."
                else "Open Nivara to view the private reminder you set."
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(
                if (testNotification) REQUEST_CODE + 2 else REQUEST_CODE,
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
        try {
            val store = EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin"))
            store.readProfile()?.let { profile ->
                if (profile.remindersEnabled) store.saveProfile(profile.copy(remindersEnabled = false))
            }
        } catch (_: Exception) {
            // The notification has already been delivered; the app can reconcile the profile later.
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleAfterBoot(context)
        }
    }
}

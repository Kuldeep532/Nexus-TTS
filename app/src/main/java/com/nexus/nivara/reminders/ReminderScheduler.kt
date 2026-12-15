package com.nexus.nivara.reminders

import com.nexus.nivara.MainActivity
import android.app.AlarmManager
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
    private const val PREFS = "nivara_reminder_preferences"
    private const val TRIGGER_KEY = "reminder_trigger_at"
    private const val CHANNEL_ID = "nivara_private_reminders"
    private const val REQUEST_CODE = 7314

    fun schedule(context: Context, date: LocalDate) {
        val triggerAt = date.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(TRIGGER_KEY, triggerAt).apply()
        scheduleAt(context, triggerAt)
    }

    fun cancel(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TRIGGER_KEY).apply()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context))
    }

    internal fun rescheduleAfterBoot(context: Context) {
        val triggerAt = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(TRIGGER_KEY, 0L)
        if (triggerAt > System.currentTimeMillis()) scheduleAt(context, triggerAt)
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
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Private reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Reminders created inside Nivara"
                    setLockscreenVisibility(android.app.Notification.VISIBILITY_PRIVATE)
                }
            )
        }
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context, REQUEST_CODE + 1, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(openAppPendingIntent)
            .setContentTitle("Nivara reminder")
            .setContentText("Open Nivara to view the private reminder you set.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(REQUEST_CODE, notification)
        } catch (_: SecurityException) {
            // Notification access may have been revoked after the reminder was scheduled.
        }
    }
}

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderScheduler.showPrivateNotification(context)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleAfterBoot(context)
        }
    }
}

package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.Locale

enum class ReminderKind(
    val id: String,
    val requestCode: Int,
    val title: String,
    val body: String,
    val deepLinkTarget: String
) {
    MORNING(
        id = "morning",
        requestCode = 4101,
        title = "Morning Adhkar",
        body = "Begin your morning with remembrance and calm.",
        deepLinkTarget = "morning_adhkar"
    ),
    EVENING(
        id = "evening",
        requestCode = 4102,
        title = "Evening Adhkar",
        body = "Take a quiet moment for evening remembrance.",
        deepLinkTarget = "evening_adhkar"
    ),
    FRIDAY_KAHF(
        id = "kahf",
        requestCode = 4103,
        title = "Jumu'ah · Surah Al-Kahf",
        body = "Don't forget to recite Surah Al-Kahf today.",
        deepLinkTarget = "surah_kahf"
    );

    companion object {
        fun fromId(raw: String?): ReminderKind? = entries.firstOrNull { it.id == raw }
    }
}

/**
 * Exact-alarm-free local reminder scheduler using standard AlarmManager windows.
 * Survives app restarts and device reboots with zero restricted exact-alarm permissions.
 */
object ReminderScheduler {

    const val CHANNEL_ID = "deen_reminders"
    const val EXTRA_REMINDER_KIND = "extra_reminder_kind"
    const val EXTRA_DEEP_LINK_TARGET = "deen_reminder_target"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders for Morning & Evening Adhkar and Friday Surah Al-Kahf"
        }
        nm.createNotificationChannel(channel)
    }

    fun syncReminder(
        context: Context,
        kind: ReminderKind,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        if (!enabled) {
            cancel(context, kind)
            return
        }
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildReceiverPendingIntent(context, kind)
        val triggerAt = nextTriggerMillis(kind, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val windowMs = 10 * 60 * 1000L // 10-minute battery-friendly window
        runCatching {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                windowMs,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context, kind: ReminderKind) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(buildReceiverPendingIntent(context, kind)) }
    }

    fun rescheduleAllFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences("deen_space_prefs", Context.MODE_PRIVATE)
        syncReminder(
            context = context,
            kind = ReminderKind.MORNING,
            enabled = prefs.getBoolean("reminder_morning_enabled", false),
            hour = prefs.getInt("reminder_morning_hour", 6),
            minute = prefs.getInt("reminder_morning_minute", 0)
        )
        syncReminder(
            context = context,
            kind = ReminderKind.EVENING,
            enabled = prefs.getBoolean("reminder_evening_enabled", false),
            hour = prefs.getInt("reminder_evening_hour", 17),
            minute = prefs.getInt("reminder_evening_minute", 30)
        )
        syncReminder(
            context = context,
            kind = ReminderKind.FRIDAY_KAHF,
            enabled = prefs.getBoolean("reminder_kahf_enabled", true),
            hour = prefs.getInt("reminder_kahf_hour", 9),
            minute = prefs.getInt("reminder_kahf_minute", 0)
        )
    }

    private fun buildReceiverPendingIntent(context: Context, kind: ReminderKind): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_KIND, kind.id)
        }
        return PendingIntent.getBroadcast(
            context,
            kind.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTriggerMillis(kind: ReminderKind, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (kind == ReminderKind.FRIDAY_KAHF) {
            while (target.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || !target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
        } else {
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = ReminderKind.fromId(intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_KIND))
            ?: return

        // Re-arm the next occurrence automatically so reminders repeat cleanly.
        val prefs = context.getSharedPreferences("deen_space_prefs", Context.MODE_PRIVATE)
        when (kind) {
            ReminderKind.MORNING -> if (prefs.getBoolean("reminder_morning_enabled", false)) {
                ReminderScheduler.syncReminder(
                    context, kind, true,
                    prefs.getInt("reminder_morning_hour", 6),
                    prefs.getInt("reminder_morning_minute", 0)
                )
            }
            ReminderKind.EVENING -> if (prefs.getBoolean("reminder_evening_enabled", false)) {
                ReminderScheduler.syncReminder(
                    context, kind, true,
                    prefs.getInt("reminder_evening_hour", 17),
                    prefs.getInt("reminder_evening_minute", 30)
                )
            }
            ReminderKind.FRIDAY_KAHF -> if (prefs.getBoolean("reminder_kahf_enabled", true)) {
                ReminderScheduler.syncReminder(
                    context, kind, true,
                    prefs.getInt("reminder_kahf_hour", 9),
                    prefs.getInt("reminder_kahf_minute", 0)
                )
            }
        }

        // Don't disturb the user on Friday if they already opened Surah Al-Kahf today.
        if (kind == ReminderKind.FRIDAY_KAHF) {
            val cal = Calendar.getInstance()
            val todayKey = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            if (prefs.getString("kahf_read_date_key", null) == todayKey) {
                return
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ReminderScheduler.ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderScheduler.EXTRA_DEEP_LINK_TARGET, kind.deepLinkTarget)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            kind.requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_deen_space_logo)
        }.getOrNull()

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_quran)
            .setLargeIcon(largeIcon)
            .setContentTitle(kind.title)
            .setContentText(kind.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(kind.body))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { nm?.notify(kind.requestCode, notification) }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            ReminderScheduler.rescheduleAllFromPrefs(context)
        }
    }
}

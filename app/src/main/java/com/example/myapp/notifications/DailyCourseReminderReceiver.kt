package com.example.myapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.example.myapp.MainActivity
import com.example.myapp.R
import java.time.ZoneId

class DailyCourseReminderReceiver : BroadcastReceiver() {
    /**
     * 接收每日提醒闹钟并发出通知（含“添加到系统日程”动作）。
     */
    override fun onReceive(context: Context, intent: Intent?) {
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendarIntent = buildCalendarInsertIntent(context)
        val calendarPendingIntent = PendingIntent.getActivity(
            context,
            1,
            calendarIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_daily_plan)
            .setContentTitle(context.getString(R.string.daily_course_notification_title))
            .setContentText(context.getString(R.string.daily_course_notification_content))
            .setContentIntent(openAppPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(
                R.drawable.ic_home,
                context.getString(R.string.daily_course_notification_action_open),
                openAppPendingIntent
            )
            .addAction(
                R.drawable.ic_share,
                context.getString(R.string.daily_course_notification_action_add_calendar),
                calendarPendingIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService<NotificationManager>() ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.daily_course_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.daily_course_notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildCalendarInsertIntent(context: Context): Intent {
        val hour = DailyCourseReminderScheduler.getHour(context)
        val minute = DailyCourseReminderScheduler.getMinute(context)
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val begin = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, hour, minute)
        val end = begin + 30 * 60 * 1000L

        val insert = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, context.getString(R.string.daily_course_calendar_title))
            putExtra(CalendarContract.Events.DESCRIPTION, context.getString(R.string.daily_course_calendar_description))
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
        }

        val pm = context.packageManager
        if (insert.resolveActivity(pm) != null) return insert

        return Intent(Intent.ACTION_EDIT).apply {
            setType("vnd.android.cursor.item/event")
            putExtra(CalendarContract.Events.TITLE, context.getString(R.string.daily_course_calendar_title))
            putExtra(CalendarContract.Events.DESCRIPTION, context.getString(R.string.daily_course_calendar_description))
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
        }
    }

    companion object {
        const val CHANNEL_ID = "daily_course"
        const val NOTIFICATION_ID = 2001
    }
}


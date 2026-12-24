package com.example.myapp.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.myapp.MainActivity
import com.example.myapp.R
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.utils.UserPreferences
import java.time.ZoneId

class DailyCourseReminderReceiver : BroadcastReceiver() {
    /**
     * 接收每日打卡提醒闹钟：
     * 1. 立即续约次日单次精准闹钟（避免系统提前几秒唤醒造成同日重复提醒）；
     * 2. 若宝宝今天已经完成打卡，自动静默跳过不打扰家长；
     * 3. 否则发出高优先级每日打卡通知（带“立即打卡”与“加入日程”动作）。
     */
    override fun onReceive(context: Context, intent: Intent?) {
        // 无论是否需要弹窗，先续约次日提醒，确保提醒链永不断裂
        DailyCourseReminderScheduler.scheduleOrUpdate(context, minLeadMillis = 60_000L)

        val prefs = UserPreferences.getInstance(context)
        val todayIso = ChildProfileStore.todayIso()
        if (prefs.completedStudyDatesIso.contains(todayIso)) {
            return
        }

        showNotification(context, isTest = false)
    }

    companion object {
        const val LEGACY_CHANNEL_ID = "daily_course"
        const val CHANNEL_ID = "daily_checkin_reminder_v2"
        const val NOTIFICATION_ID = 2001
        const val TEST_NOTIFICATION_ID = 2002

        @SuppressLint("MissingPermission")
        fun showNotification(context: Context, isTest: Boolean = false): Boolean {
            DailyCourseReminderScheduler.ensureChannel(context)
            if (!DailyCourseReminderScheduler.hasNotificationPermission(context)) {
                return false
            }

            val nickname = runCatching {
                UserPreferences.getInstance(context).babyNickname.ifBlank { "小珍珠" }
            }.getOrDefault("小珍珠")

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                if (isTest) 10 else 0,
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

            val title = if (isTest) {
                "🔔 测试提醒 · ${nickname}的打卡时间到啦"
            } else {
                context.getString(R.string.daily_course_notification_title, nickname)
            }
            val content = if (isTest) {
                "系统通知已畅通！每天 ${DailyCourseReminderScheduler.getFormattedTime(context)} 会准时提醒今日 5 分钟亲子打卡。"
            } else {
                context.getString(R.string.daily_course_notification_content)
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_daily_plan)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setContentIntent(openAppPendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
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

            return runCatching {
                NotificationManagerCompat.from(context).notify(
                    if (isTest) TEST_NOTIFICATION_ID else NOTIFICATION_ID,
                    notification
                )
                true
            }.getOrDefault(false)
        }

        private fun buildCalendarInsertIntent(context: Context): Intent {
            val hour = DailyCourseReminderScheduler.getHour(context)
            val minute = DailyCourseReminderScheduler.getMinute(context)
            val now = System.currentTimeMillis()
            val zoneId = ZoneId.systemDefault()
            val begin = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, hour, minute)
            val end = begin + 15 * 60 * 1000L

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
    }
}

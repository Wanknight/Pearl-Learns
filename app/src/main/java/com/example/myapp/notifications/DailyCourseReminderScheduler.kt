package com.example.myapp.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.example.myapp.R
import java.time.ZoneId

data class ReminderScheduleResult(
    val triggerAtMillis: Long,
    val isExact: Boolean
)

object DailyCourseReminderScheduler {
    private const val PREFS_NAME = "daily_course_reminder"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val DEFAULT_HOUR = 20
    private const val DEFAULT_MINUTE = 0
    private const val REQUEST_CODE = 2001

    /**
     * 启动时即创建高优先级通知渠道（IMPORTANCE_HIGH），避免系统设置里看不到渠道或通知被静音折叠。
     */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService<NotificationManager>() ?: return
        // 清理旧版低优先级渠道，确保升级用户也能获得弹窗+提示音
        runCatching { manager.deleteNotificationChannel(DailyCourseReminderReceiver.LEGACY_CHANNEL_ID) }
        val channel = NotificationChannel(
            DailyCourseReminderReceiver.CHANNEL_ID,
            context.getString(R.string.daily_course_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.daily_course_notification_channel_description)
            enableVibration(true)
            enableLights(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * 检查是否具备系统通知发送能力（Android 13+ 运行时权限 + 系统总开关）。
     */
    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * 检查 Android 12+ 是否拥有精准闹钟权限。
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService<AlarmManager>() ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * 启用每日打卡提醒（默认沿用已保存时间或 20:00）。
     */
    fun enable(
        context: Context,
        hourOfDay: Int = getHour(context),
        minute: Int = getMinute(context)
    ): ReminderScheduleResult? {
        ensureChannel(context)
        persist(context, enabled = true, hourOfDay = hourOfDay, minute = minute)
        return scheduleOrUpdate(context)
    }

    /**
     * 更新提醒时间；若当前已启用则立即重排闹钟。
     */
    fun updateTime(context: Context, hourOfDay: Int, minute: Int): ReminderScheduleResult? {
        persist(context, enabled = isEnabled(context), hourOfDay = hourOfDay, minute = minute)
        return if (isEnabled(context)) scheduleOrUpdate(context) else null
    }

    /**
     * 关闭每日打卡提醒。
     */
    fun disable(context: Context) {
        persist(context, enabled = false, hourOfDay = getHour(context), minute = getMinute(context))
        cancel(context)
    }

    /**
     * 单次 Doze 友好调度（触发后由 Receiver 自动续约次日），彻底解决 setInexactRepeating 在熄屏下被系统无限推迟的问题。
     */
    fun scheduleOrUpdate(context: Context, minLeadMillis: Long = 0L): ReminderScheduleResult? {
        if (!isEnabled(context)) return null
        ensureChannel(context)
        val alarmManager = context.getSystemService<AlarmManager>() ?: return null
        val pendingIntent = buildPendingIntent(context)

        val now = System.currentTimeMillis()
        val triggerAt = DailyCourseTimeUtils.nextTriggerEpochMillis(
            nowEpochMillis = now,
            zoneId = ZoneId.systemDefault(),
            hourOfDay = getHour(context),
            minute = getMinute(context),
            minLeadMillis = minLeadMillis
        )

        alarmManager.cancel(pendingIntent)
        val canExact = canScheduleExactAlarms(context)
        val isExactUsed = if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                true
            }.getOrElse {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                false
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            false
        }
        return ReminderScheduleResult(triggerAtMillis = triggerAt, isExact = isExactUsed)
    }

    /**
     * 取消当前已注册的提醒闹钟。
     */
    fun cancel(context: Context) {
        val alarmManager = context.getSystemService<AlarmManager>() ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
    }

    /**
     * 立即发送一条测试打卡通知，方便家长在设置页当场验证系统通知栏是否畅通。
     */
    fun sendTestNotification(context: Context): Boolean {
        ensureChannel(context)
        return DailyCourseReminderReceiver.showNotification(context, isTest = true)
    }

    fun buildAppNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun buildExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            buildAppNotificationSettingsIntent(context)
        }
    }

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun getHour(context: Context): Int = prefs(context).getInt(KEY_HOUR, DEFAULT_HOUR)

    fun getMinute(context: Context): Int = prefs(context).getInt(KEY_MINUTE, DEFAULT_MINUTE)

    fun getFormattedTime(context: Context): String =
        DailyCourseTimeUtils.formatTime(getHour(context), getMinute(context))

    private fun persist(context: Context, enabled: Boolean, hourOfDay: Int, minute: Int) {
        prefs(context)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hourOfDay.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyCourseReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

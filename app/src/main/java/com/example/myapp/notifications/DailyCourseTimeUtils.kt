package com.example.myapp.notifications

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

object DailyCourseTimeUtils {
    /**
     * 计算下一次提醒触发时间（epoch millis）。
     *
     * @param nowEpochMillis 当前时间（毫秒）
     * @param zoneId 时区（一般使用设备默认时区）
     * @param hourOfDay 触发小时（0-23）
     * @param minute 触发分钟（0-59）
     */
    fun nextTriggerEpochMillis(
        nowEpochMillis: Long,
        zoneId: ZoneId,
        hourOfDay: Int,
        minute: Int
    ): Long {
        val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMillis), zoneId)
        val todayTarget = now
            .withHour(hourOfDay)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        val target = if (todayTarget.isAfter(now)) todayTarget else todayTarget.plusDays(1)
        return target.atZone(zoneId).toInstant().toEpochMilli()
    }
}

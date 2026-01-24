package com.example.myapp.notifications

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class DailyCourseTimeUtilsTest {
    @Test
    fun nextTriggerEpochMillis_returnsTodayWhenTargetAfterNow() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        val now = java.time.LocalDateTime.of(2026, 1, 1, 10, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trigger = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, 20, 0)
        val triggerLocal = java.time.Instant.ofEpochMilli(trigger).atZone(zoneId).toLocalDateTime()
        assertTrue(triggerLocal.year == 2026 && triggerLocal.monthValue == 1 && triggerLocal.dayOfMonth == 1)
        assertTrue(triggerLocal.hour == 20 && triggerLocal.minute == 0)
    }

    @Test
    fun nextTriggerEpochMillis_returnsTomorrowWhenTargetNotAfterNow() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        val now = java.time.LocalDateTime.of(2026, 1, 1, 21, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trigger = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, 20, 0)
        val triggerLocal = java.time.Instant.ofEpochMilli(trigger).atZone(zoneId).toLocalDateTime()
        assertTrue(triggerLocal.year == 2026 && triggerLocal.monthValue == 1 && triggerLocal.dayOfMonth == 2)
        assertTrue(triggerLocal.hour == 20 && triggerLocal.minute == 0)
    }
}


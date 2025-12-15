package com.example.myapp.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 每日计划实体类
 * 存储每天的学习计划信息
 */
@Entity(
    tableName = "daily_plans",
    foreignKeys = [
        ForeignKey(
            entity = WeekPlan::class,
            parentColumns = ["id"],
            childColumns = ["weekPlanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("weekPlanId")
    ]
)
data class DailyPlan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val weekPlanId: Long, // 所属周计划ID
    val dayNumber: Int, // 周内天数（1-7）
    val content: String, // 学习内容
    val isKeyDay: Boolean, // 是否为关键天
    val canSkip: Boolean, // 是否可以跳过
    val morningReminderTime: String? = null, // 晨起提醒时间
    val parentGameReminderTime: String? = null, // 亲子游戏提醒时间
    val bedtimeReminderTime: String? = null // 睡前提醒时间
)

package com.example.myapp.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 学习进度实体类
 * 跟踪用户的学习进度
 */
@Entity(
    tableName = "learning_progress",
    foreignKeys = [
        ForeignKey(
            entity = WeekPlan::class,
            parentColumns = ["id"],
            childColumns = ["weekPlanId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DailyPlan::class,
            parentColumns = ["id"],
            childColumns = ["dailyPlanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("weekPlanId"),
        Index("dailyPlanId")
    ]
)
data class LearningProgress(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val weekPlanId: Long, // 所属周计划ID
    val dailyPlanId: Long, // 所属每日计划ID
    val isCompleted: Boolean = false, // 是否完成
    val isSkipped: Boolean = false, // 是否跳过
    val studyDate: String, // 学习日期
    val studyDuration: Int = 0, // 学习时长（分钟）
    val isExtended: Boolean = false, // 是否延期
    val extensionReason: String? = null // 延期原因
)

package com.example.myapp.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 每日计划媒体关联表实体类
 * 建立每日计划与媒体片段的多对多关系
 */
@Entity(
    tableName = "daily_plan_media",
    primaryKeys = ["dailyPlanId", "mediaSegmentId"],
    foreignKeys = [
        ForeignKey(
            entity = DailyPlan::class,
            parentColumns = ["id"],
            childColumns = ["dailyPlanId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaSegment::class,
            parentColumns = ["id"],
            childColumns = ["mediaSegmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("dailyPlanId"),
        Index("mediaSegmentId")
    ]
)
data class DailyPlanMedia(
    val dailyPlanId: Long, // 每日计划ID
    val mediaSegmentId: Long, // 媒体片段ID
    val playOrder: Int = 0, // 播放顺序
    val repetitionCount: Int = 1, // 重复播放次数
    val pauseDuration: Long = 0, // 播放完毕后的暂停时间（毫秒）
    val isRequired: Boolean = true // 是否为必播片段
)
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
        Index(value = ["dailyPlanId", "playOrder"], unique = true),
        Index("mediaSegmentId")
    ]
)
data class DailyPlanMedia(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dailyPlanId: Long, // 每日计划ID
    val mediaSegmentId: Long, // 媒体片段ID
    val playOrder: Int = 0, // 播放顺序
    val commandKey: String = "", // 指令/知识点标识，避免同曲多指令冲突
    val stepType: String = "TEACHING", // 步骤类型：RITUAL/TEACHING/PRACTICE/CLOSURE/QUIZ/FOCUS_TIMER
    val modality: String = "AUDIO_CLIP", // 模态：AUDIO_CLIP/VIDEO_CLIP/PICTURE_CARD/INTERACTIVE_CHOICE/TIMER_TASK
    val payloadJson: String? = null, // 扩展载荷（图文卡片/互动题/计时配置）
    val repetitionCount: Int = 1, // 重复播放次数
    val pauseDuration: Long = 0, // 播放完毕后的暂停时间（毫秒）
    val isRequired: Boolean = true // 是否为必播片段
)
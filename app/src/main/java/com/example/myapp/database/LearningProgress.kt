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
        Index("dailyPlanId"),
        Index("studyDate"),
        Index(value = ["weekPlanId", "dailyPlanId"], unique = true)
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
    val extensionReason: String? = null, // 延期原因

    // 新增字段：详细进度跟踪
    val completedSegments: String? = null, // 已完成的片段ID列表（逗号分隔）
    val lastSegmentIndex: Int = -1, // 最后学习的片段索引
    val playCount: Int = 0, // 播放次数
    val lastPlayPosition: Long = 0, // 最后播放位置（毫秒）
    val completionPercentage: Int = 0, // 完成百分比（0-100）
    val startTime: Long? = null, // 学习开始时间戳
    val endTime: Long? = null, // 学习结束时间戳
    val createdAt: Long = System.currentTimeMillis(), // 记录创建时间
    val updatedAt: Long = System.currentTimeMillis() // 记录更新时间
) {
    /**
     * 获取已完成的片段列表
     */
    fun getCompletedSegmentsList(): List<String> {
        return completedSegments?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    /**
     * 检查指定片段是否已完成
     */
    fun isSegmentCompleted(segmentId: String): Boolean {
        return getCompletedSegmentsList().contains(segmentId)
    }

    /**
     * 获取实际学习时长（分钟）
     */
    fun getActualStudyDuration(): Int {
        return if (startTime != null && endTime != null) {
            ((endTime - startTime) / 60000).toInt().coerceAtLeast(0)
        } else {
            studyDuration
        }
    }

    companion object {
        /**
         * 创建新的学习进度记录
         */
        fun createNew(
            weekPlanId: Long,
            dailyPlanId: Long,
            studyDate: String
        ): LearningProgress {
            val now = System.currentTimeMillis()
            return LearningProgress(
                weekPlanId = weekPlanId,
                dailyPlanId = dailyPlanId,
                studyDate = studyDate,
                startTime = now,
                createdAt = now,
                updatedAt = now
            )
        }
    }
}

/**
 * 学习进度统计信息
 * 用于展示学习概况
 */
data class LearningProgressStats(
    val totalWeeks: Int, // 总周数
    val completedWeeks: Int, // 已完成周数
    val totalDays: Int, // 总天数
    val completedDays: Int, // 已完成天数
    val skippedDays: Int, // 跳过天数
    val totalStudyDuration: Int, // 总学习时长（分钟）
    val currentStreak: Int, // 当前连续学习天数
    val longestStreak: Int, // 最长连续学习天数
    val completionRate: Float, // 完成率（0-1）
    val weeklyProgress: List<WeekProgressSummary> // 每周进度摘要
)

/**
 * 每周进度摘要
 */
data class WeekProgressSummary(
    val weekNumber: Int, // 周数
    val weekTitle: String, // 周标题
    val totalDays: Int, // 总天数
    val completedDays: Int, // 已完成天数
    val isLocked: Boolean, // 是否锁定
    val completionRate: Float // 完成率
)

/**
 * 每日学习详情
 */
data class DailyLearningDetail(
    val dailyPlan: DailyPlan, // 日计划
    val progress: LearningProgress?, // 学习进度
    val isToday: Boolean, // 是否是今天
    val isAvailable: Boolean // 是否可用（已解锁）
) {
    /**
     * 是否已完成
     */
    fun isCompleted(): Boolean = progress?.isCompleted == true

    /**
     * 是否已跳过
     */
    fun isSkipped(): Boolean = progress?.isSkipped == true

    /**
     * 获取状态文本
     */
    fun getStatusText(): String {
        return when {
            isCompleted() -> "已完成"
            isSkipped() -> "已跳过"
            isToday -> "今天"
            isAvailable -> "待学习"
            else -> "锁定"
        }
    }
}

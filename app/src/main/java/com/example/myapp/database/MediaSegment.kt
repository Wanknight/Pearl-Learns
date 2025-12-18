package com.example.myapp.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 媒体片段实体类
 * 存储音视频片段信息，用于TPR计划中的精准播放
 */
@Entity(
    tableName = "media_segments",
    foreignKeys = [
        ForeignKey(
            entity = MediaResourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaResourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("mediaResourceId")
    ]
)
data class MediaSegment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mediaResourceId: Long, // 关联的媒体资源ID
    val startTime: Long, // 片段开始时间（毫秒）
    val endTime: Long, // 片段结束时间（毫秒）
    val title: String? = null, // 片段标题（可选）
    val description: String? = null, // 片段描述（可选）
    val orderIndex: Int = 0 // 片段顺序索引，用于控制播放顺序
)
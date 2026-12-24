package com.example.myapp.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 媒体资源数据库实体类
 * 用于在Room数据库中存储音视频资源信息
 */
@Entity(
    tableName = "media_resources",
    indices = [
        Index(value = ["path"], unique = true)
    ]
)
data class MediaResourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String, // 资源标题
    val type: String, // 资源类型：audio/video
    val path: String, // 资源路径
    val duration: Int, // 时长（秒）
    val source: String, // 来源：Super Simple Songs、Wow English等
    val theme: String, // 主题：身体部位、基础动作、日常场景等
    val stage: String, // 阶段：萌芽期、联动期、爆发期、表达期
    val isFavorite: Boolean = false, // 是否收藏
    val subtitlePath: String? = null // 字幕文件路径
)

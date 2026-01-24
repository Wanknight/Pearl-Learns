package com.example.myapp.model

/**
 * 媒体资源统一数据模型
 * 用于管理所有音视频资源，包括assets和raw目录下的资源
 */
data class MediaResource(
    val id: String, // 资源唯一标识符
    val name: String, // 资源名称
    val type: Type, // 资源类型：音频或视频
    val uri: String, // 资源URI
    val source: Source, // 资源来源：assets或raw
    val duration: Int = 0, // 时长（秒）
    val theme: String = "", // 主题：身体部位、基础动作、日常场景等
    val stage: String = "", // 阶段：萌芽期、联动期、爆发期、表达期
    val createTime: Long = 0, // 创建时间（毫秒）
    val isFavorite: Boolean = false, // 是否收藏
    val subtitleUri: String? = null, // 字幕文件URI
    val lyricUri: String? = null // 歌词文件URI（LRC / WebVTT）
) {
    /**
     * 资源类型枚举
     */
    enum class Type {
        AUDIO,
        VIDEO
    }

    /**
     * 资源来源枚举
     */
    enum class Source {
        ASSETS,
        RAW
    }
}

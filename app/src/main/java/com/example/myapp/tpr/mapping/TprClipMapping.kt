package com.example.myapp.tpr.mapping

import com.example.myapp.tpr.config.TprClipSpec

data class TprClipMediaSeed(
    val uri: String,
    val type: String,
    val stage: String,
    val vttUri: String?,
    val title: String,
    val description: String? = null,
    val commandKey: String = "",
    val startMs: Long = 0L,
    val endMs: Long = Long.MAX_VALUE,
    val durationMs: Long,
    val order: Int
)

object TprClipMapping {
    fun stageNameForStageId(stageId: String): String {
        return when (stageId.uppercase()) {
            "S1" -> "萌芽期"
            "S2" -> "联动期"
            "S3" -> "爆发期"
            "S4" -> "表达期"
            else -> "萌芽期"
        }
    }

    fun normalizeToAssetUri(path: String): String {
        val trimmed = path.trim()
        if (trimmed.startsWith("asset:///", ignoreCase = true) || trimmed.startsWith("asset:/", ignoreCase = true)) {
            val without = trimmed
                .removePrefix("asset:///")
                .removePrefix("asset:/")
                .trimStart('/')
            return "asset:///$without"
        }
        val relative = trimmed.trimStart('/').trimStart('\\')
        return "asset:///${relative.replace('\\', '/')}"
    }

    fun clipDurationMs(startMs: Long, endMs: Long): Long {
        if (startMs < 0 || endMs < 0) return Long.MAX_VALUE
        val d = endMs - startMs
        return if (d > 0) d else Long.MAX_VALUE
    }

    fun toMediaSeed(clip: TprClipSpec, order: Int): TprClipMediaSeed {
        val stage = stageNameForStageId(clip.stageId)
        val vttUri = clip.trace?.vttPath?.takeIf { it.isNotBlank() }?.let(::normalizeToAssetUri)
        val safeStart = clip.startMs.coerceAtLeast(0L)
        val safeEnd = if (clip.endMs > safeStart) clip.endMs else Long.MAX_VALUE
        val durationMs = clipDurationMs(safeStart, safeEnd)
        val en = clip.trace?.displayEn?.takeIf { it.isNotBlank() } ?: clip.commandKey
        val zh = clip.trace?.displayZh?.takeIf { it.isNotBlank() } ?: ""
        val mediaTag = if (clip.media.name.equals("VIDEO", ignoreCase = true)) "视频示范" else "音频"
        val displayTitle = if (zh.isNotBlank()) "$en（$zh） · $mediaTag" else "$en · $mediaTag"
        val lyricDesc = clip.trace?.lyricLine?.takeIf { it.isNotBlank() }
        return TprClipMediaSeed(
            uri = normalizeToAssetUri(clip.outputAssetPath),
            type = clip.media.name.lowercase(),
            stage = stage,
            vttUri = vttUri,
            title = displayTitle,
            description = lyricDesc,
            commandKey = clip.commandKey,
            startMs = safeStart,
            endMs = safeEnd,
            durationMs = durationMs,
            order = order
        )
    }
}

package com.example.myapp.content

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * 单个可独立增删更新的内容资源条目（纯 ASCII fileName 避免 GitHub Releases 中文/空格改名问题）。
 */
data class ContentMediaItem(
    val relativePath: String,
    val fileName: String,
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val stage: String,
    val packId: String,
    val mediaType: String,
    val version: Int = 1
)

/**
 * 远端内容清单 `media_manifest.json`。
 */
data class ContentManifest(
    val manifestVersion: Int,
    val generatedAt: String = "",
    val baseUrl: String = "",
    val items: List<ContentMediaItem>
)

/**
 * 本地已校验落盘的资源记录。
 */
data class LocalContentEntry(
    val relativePath: String,
    val sha256: String,
    val sizeBytes: Long,
    val updatedAtMs: Long = 0L
)

/**
 * 增量差异计划：仅下载新增或哈希/大小变化的文件，未变化文件跳过（0 字节重复下载）。
 */
data class ContentSyncPlan(
    val toDownload: List<ContentMediaItem>,
    val upToDate: List<ContentMediaItem>,
    val obsoletePaths: List<String>,
    val totalDownloadBytes: Long
) {
    val isUpToDate: Boolean get() = toDownload.isEmpty()
}

data class StagePackSummary(
    val packId: String,
    val stageName: String,
    val totalCount: Int,
    val installedCount: Int,
    val pendingCount: Int,
    val totalBytes: Long,
    val pendingBytes: Long,
    val audioPendingBytes: Long,
    val videoPendingBytes: Long
) {
    val isComplete: Boolean get() = pendingCount == 0 && totalCount > 0
}

data class ContentDownloadProgress(
    val completedFiles: Int,
    val totalFiles: Int,
    val currentFileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else if (totalFiles > 0) {
            (completedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class ContentSyncResult(
    val downloadedFiles: Int,
    val skippedFiles: Int,
    val downloadedBytes: Long,
    val cancelled: Boolean = false
)

/**
 * 统一路径规范化与目录穿越防护。
 */
object ContentPackPaths {
    private val heavyAudioExtensions = setOf("mp3", "wav", "aac", "m4a")
    private val heavyVideoExtensions = setOf("mp4", "avi", "mkv", "mov")

    val STAGE_TO_PACK_ID = mapOf(
        "萌芽期" to "S1",
        "联动期" to "S2",
        "爆发期" to "S3",
        "表达期" to "S4"
    )

    val PACK_ID_TO_STAGE = mapOf(
        "S1" to "萌芽期",
        "S2" to "联动期",
        "S3" to "爆发期",
        "S4" to "表达期"
    )

    val ALL_PACK_IDS = listOf("S1", "S2", "S3", "S4")

    fun normalizeRelativePath(input: String): String {
        val raw = input.replace('\\', '/').trim()
        val stripped = when {
            raw.startsWith("asset:///", ignoreCase = true) -> raw.substring(9)
            raw.startsWith("asset:/", ignoreCase = true) -> raw.substring(7)
            raw.startsWith("app/src/main/assets/", ignoreCase = true) -> raw.substring(20)
            else -> raw
        }.trimStart('/')

        val segments = stripped.split('/').filter { it.isNotEmpty() && it != "." }
        require(segments.isNotEmpty()) { "Empty resource path: $input" }
        require(segments.none { it == ".." }) { "Illegal path traversal in resource path: $input" }
        return segments.joinToString("/")
    }

    fun tryNormalizeRelativePath(input: String): String? =
        runCatching { normalizeRelativePath(input) }.getOrNull()

    fun isHeavyMediaPath(relativePath: String): Boolean {
        val norm = tryNormalizeRelativePath(relativePath) ?: return false
        val ext = norm.substringAfterLast('.', "").lowercase()
        return when {
            norm.startsWith("audio/") -> ext in heavyAudioExtensions
            norm.startsWith("video/") -> ext in heavyVideoExtensions
            else -> false
        }
    }

    fun isHeavyAudioExtension(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in heavyAudioExtensions

    fun isHeavyVideoExtension(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in heavyVideoExtensions

    fun stageToPackId(stage: String): String = STAGE_TO_PACK_ID[stage] ?: "COMMON"

    fun resolveStageDisplayName(packId: String): String = PACK_ID_TO_STAGE[packId] ?: "公共资源"

    fun resolveDownloadUrl(
        item: ContentMediaItem,
        manifestBaseUrl: String,
        mirrorPrefix: String = ""
    ): String {
        val rawUrl = item.url.trim().ifBlank {
            val base = manifestBaseUrl.trim().trimEnd('/')
            if (base.isNotEmpty()) "$base/${item.fileName}" else ""
        }
        require(rawUrl.startsWith("https://") || rawUrl.startsWith("http://")) {
            "Invalid media download URL for ${item.relativePath}: $rawUrl"
        }
        val cleanMirror = mirrorPrefix.trim().trimEnd('/')
        if (cleanMirror.isEmpty()) return rawUrl
        // 避免重复拼接镜像前缀
        if (rawUrl.startsWith(cleanMirror, ignoreCase = true)) return rawUrl
        return "$cleanMirror/$rawUrl"
    }

    /**
     * 安全地将绝对文件路径编码为 `file://` URI（兼容 Windows 盘符、中文与空格路径）。
     */
    fun fileUriString(absolutePath: String): String {
        val normalized = java.io.File(absolutePath).absolutePath.replace('\\', '/')
        val path = if (normalized.startsWith('/')) normalized else "/$normalized"
        return URI("file", "", path, null).toASCIIString()
    }
}

object ContentManifestParser {
    fun parse(rawJson: String): ContentManifest {
        val root = JSONObject(rawJson)
        val version = root.optInt("manifestVersion", 1).coerceAtLeast(1)
        val generatedAt = root.optString("generatedAt", "").trim()
        val baseUrl = root.optString("baseUrl", "").trim().trimEnd('/')
        val arr = root.optJSONArray("items") ?: JSONArray()

        val items = ArrayList<ContentMediaItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val relativePath = ContentPackPaths.normalizeRelativePath(obj.getString("relativePath"))
            val fileName = obj.optString("fileName", "").trim().ifBlank {
                relativePath.substringAfterLast('/')
            }
            val url = obj.optString("url", "").trim().ifBlank {
                if (baseUrl.isNotEmpty()) "$baseUrl/$fileName" else ""
            }
            val sha256 = obj.optString("sha256", "").trim().lowercase()
            val sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L)
            val stage = obj.optString("stage", inferStageFromPath(relativePath)).trim()
            val packId = obj.optString("packId", ContentPackPaths.stageToPackId(stage)).trim()
            val mediaType = obj.optString("mediaType", inferMediaTypeFromPath(relativePath)).trim().lowercase()
            val itemVersion = obj.optInt("version", 1).coerceAtLeast(1)

            items += ContentMediaItem(
                relativePath = relativePath,
                fileName = fileName,
                url = url,
                sha256 = sha256,
                sizeBytes = sizeBytes,
                stage = stage,
                packId = packId,
                mediaType = mediaType,
                version = itemVersion
            )
        }

        return ContentManifest(
            manifestVersion = version,
            generatedAt = generatedAt,
            baseUrl = baseUrl,
            items = items
        )
    }

    fun serialize(manifest: ContentManifest): String {
        val root = JSONObject()
        root.put("manifestVersion", manifest.manifestVersion)
        if (manifest.generatedAt.isNotBlank()) root.put("generatedAt", manifest.generatedAt)
        if (manifest.baseUrl.isNotBlank()) root.put("baseUrl", manifest.baseUrl)
        val arr = JSONArray()
        for (item in manifest.items) {
            arr.put(
                JSONObject().apply {
                    put("relativePath", item.relativePath)
                    put("fileName", item.fileName)
                    put("url", item.url)
                    put("sha256", item.sha256)
                    put("sizeBytes", item.sizeBytes)
                    put("stage", item.stage)
                    put("packId", item.packId)
                    put("mediaType", item.mediaType)
                    put("version", item.version)
                }
            )
        }
        root.put("items", arr)
        return root.toString(2)
    }

    fun parseLocalIndex(rawJson: String): Map<String, LocalContentEntry> {
        if (rawJson.isBlank()) return emptyMap()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("entries") ?: return emptyMap()
        val map = LinkedHashMap<String, LocalContentEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val path = ContentPackPaths.tryNormalizeRelativePath(obj.optString("relativePath", "")) ?: continue
            val entry = LocalContentEntry(
                relativePath = path,
                sha256 = obj.optString("sha256", "").trim().lowercase(),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
            map[path] = entry
        }
        return map
    }

    fun serializeLocalIndex(entries: Collection<LocalContentEntry>): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        val arr = JSONArray()
        for (entry in entries.sortedBy { it.relativePath }) {
            arr.put(
                JSONObject().apply {
                    put("relativePath", entry.relativePath)
                    put("sha256", entry.sha256)
                    put("sizeBytes", entry.sizeBytes)
                    put("updatedAtMs", entry.updatedAtMs)
                }
            )
        }
        root.put("entries", arr)
        return root.toString(2)
    }

    private fun inferStageFromPath(relativePath: String): String {
        val parts = relativePath.split('/')
        return if (parts.size >= 2) parts[1] else "公共"
    }

    private fun inferMediaTypeFromPath(relativePath: String): String {
        return when {
            relativePath.startsWith("video/") && relativePath.endsWith(".mp4", true) -> "video"
            relativePath.startsWith("video/") -> "subtitle"
            relativePath.startsWith("audio/") && ContentPackPaths.isHeavyAudioExtension(relativePath) -> "audio"
            relativePath.startsWith("audio/") -> "subtitle"
            relativePath.startsWith("voices/") -> "voice"
            else -> "other"
        }
    }
}

object ContentSyncPlanner {
    /**
     * 计算增量同步计划：
     * - 本地已有且大小一致、且 SHA-256 与远端一致 → 跳过，绝不重复下载；
     * - 缺失 / 大小不符 / SHA-256 变更 → 加入待下载列表；
     * - 本地索引存在但远端清单已移除 → 加入 obsoletePaths 供清理。
     */
    fun computeDiff(
        remote: ContentManifest,
        localIndex: Map<String, LocalContentEntry>,
        localFileMatchesSize: (ContentMediaItem) -> Boolean,
        stageFilter: Set<String>? = null,
        audioOnly: Boolean = false
    ): ContentSyncPlan {
        val candidates = remote.items.filter { item ->
            val passStage = stageFilter == null || item.packId in stageFilter || item.stage in stageFilter
            val passType = !audioOnly || item.mediaType != "video"
            passStage && passType
        }

        val toDownload = mutableListOf<ContentMediaItem>()
        val upToDate = mutableListOf<ContentMediaItem>()

        for (item in candidates) {
            val local = localIndex[item.relativePath]
            val fileOk = localFileMatchesSize(item)
            val hashMatches = if (item.sha256.length == 64 && local != null) {
                local.sha256.equals(item.sha256, ignoreCase = true)
            } else {
                local != null && local.sizeBytes == item.sizeBytes && item.sizeBytes > 0L
            }
            if (fileOk && hashMatches) {
                upToDate += item
            } else {
                toDownload += item
            }
        }

        val remotePaths = remote.items.mapTo(mutableSetOf()) { it.relativePath }
        val obsoletePaths = localIndex.keys.filter { it !in remotePaths }.sorted()
        val totalDownloadBytes = toDownload.sumOf { it.sizeBytes.coerceAtLeast(0L) }

        return ContentSyncPlan(
            toDownload = toDownload,
            upToDate = upToDate,
            obsoletePaths = obsoletePaths,
            totalDownloadBytes = totalDownloadBytes
        )
    }

    fun summarizeStages(
        remote: ContentManifest,
        localIndex: Map<String, LocalContentEntry>,
        localFileMatchesSize: (ContentMediaItem) -> Boolean
    ): List<StagePackSummary> {
        val grouped = remote.items.groupBy { it.packId }
        val orderedKeys = (ContentPackPaths.ALL_PACK_IDS + grouped.keys.sorted()).distinct()
        return orderedKeys.mapNotNull { packId ->
            val items = grouped[packId] ?: return@mapNotNull null
            var installedCount = 0
            var pendingBytes = 0L
            var audioPendingBytes = 0L
            var videoPendingBytes = 0L
            val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }

            for (item in items) {
                val local = localIndex[item.relativePath]
                val hashOk = local != null && (
                    item.sha256.length != 64 || local.sha256.equals(item.sha256, ignoreCase = true)
                )
                if (hashOk && localFileMatchesSize(item)) {
                    installedCount++
                } else {
                    val sz = item.sizeBytes.coerceAtLeast(0L)
                    pendingBytes += sz
                    if (item.mediaType == "audio") audioPendingBytes += sz
                    if (item.mediaType == "video") videoPendingBytes += sz
                }
            }

            StagePackSummary(
                packId = packId,
                stageName = items.firstOrNull()?.stage ?: ContentPackPaths.resolveStageDisplayName(packId),
                totalCount = items.size,
                installedCount = installedCount,
                pendingCount = items.size - installedCount,
                totalBytes = totalBytes,
                pendingBytes = pendingBytes,
                audioPendingBytes = audioPendingBytes,
                videoPendingBytes = videoPendingBytes
            )
        }
    }
}

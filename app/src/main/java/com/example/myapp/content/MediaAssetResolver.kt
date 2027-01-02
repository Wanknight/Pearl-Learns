package com.example.myapp.content

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.net.Uri
import android.os.Environment
import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * 全局统一媒体资源解析器（单源真源）。
 *
 * 所有音视频、字幕、语音、贴图、课程清单的读取统一经此解析，优先级：
 * 1. `filesDir/content_packs/<relativePath>`（OTA 增量下载或从旧全量包本地迁移的持久存储）
 * 2. `getExternalFilesDir(MUSIC/MOVIES)/<stage>/<fileName>`（兼容离线 USB / adb push 导入）
 * 3. APK 内置 `assets/<relativePath>`（兼容完整版 APK 与本地 Debug 开发包）
 *
 * 数据库、课程 manifest、收藏记录均保留稳定的逻辑键 `asset:///<relativePath>`，
 * 升级瘦身 APK 时零数据库迁移、零重复下载！
 */
class MediaAssetResolver(context: Context) {
    private val appContext = context.applicationContext
    val contentRootDir: File = File(appContext.filesDir, CONTENT_DIR_NAME)

    private val bundledExistsCache = ConcurrentHashMap<String, Boolean>()

    fun resolveLocalFileOrNull(pathOrUri: String): File? {
        val relative = ContentPackPaths.tryNormalizeRelativePath(pathOrUri) ?: return null

        // 1. 首选持久存储 content_packs
        val packFile = File(contentRootDir, relative)
        if (packFile.exists() && packFile.isFile && packFile.length() > 0L) {
            return packFile
        }

        // 2. 兼容外部私有目录（如家庭离线拷入）
        val legacyExternal = resolveLegacyExternalFileOrNull(relative)
        if (legacyExternal != null && legacyExternal.exists() && legacyExternal.isFile && legacyExternal.length() > 0L) {
            return legacyExternal
        }

        return null
    }

    private fun resolveLegacyExternalFileOrNull(relative: String): File? {
        val parts = relative.split('/')
        if (parts.size < 3) return null
        val rootType = parts[0]
        val subPath = parts.drop(1).joinToString(File.separator)
        return when (rootType) {
            "audio" -> appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let { File(it, subPath) }
            "video" -> appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.let { File(it, subPath) }
            else -> null
        }
    }

    /**
     * 解析可供 ExoPlayer / Media3 播放的 URI（保留非 asset 的 http/content/file/rawresource URI 原样返回）。
     */
    fun resolvePlayableUri(pathOrUri: String): Uri {
        val trimmed = pathOrUri.trim()
        if (trimmed.startsWith("http://", true) ||
            trimmed.startsWith("https://", true) ||
            trimmed.startsWith("content://", true) ||
            trimmed.startsWith("rawresource://", true) ||
            trimmed.startsWith("android.resource://", true) ||
            trimmed.startsWith("file://", true)
        ) {
            return Uri.parse(trimmed)
        }
        if (trimmed.startsWith("/") || trimmed.startsWith("\\")) {
            return Uri.fromFile(File(trimmed))
        }

        val relative = ContentPackPaths.tryNormalizeRelativePath(trimmed) ?: return Uri.parse(trimmed)
        val localFile = resolveLocalFileOrNull(relative)
        if (localFile != null) {
            return Uri.fromFile(localFile)
        }
        return Uri.parse("asset:///$relative")
    }

    fun resolvePlayableUriString(pathOrUri: String): String = resolvePlayableUri(pathOrUri).toString()

    fun hasBundledAsset(pathOrUri: String): Boolean {
        val relative = ContentPackPaths.tryNormalizeRelativePath(pathOrUri) ?: return false
        return bundledExistsCache.getOrPut(relative) {
            runCatching {
                appContext.assets.open(relative).use { true }
            }.getOrDefault(false)
        }
    }

    fun existsAnywhere(pathOrUri: String): Boolean {
        val relative = ContentPackPaths.tryNormalizeRelativePath(pathOrUri) ?: return false
        return resolveLocalFileOrNull(relative) != null || hasBundledAsset(relative)
    }

    fun openInputStreamOrNull(pathOrUri: String): InputStream? {
        val relative = ContentPackPaths.tryNormalizeRelativePath(pathOrUri) ?: return null
        val localFile = resolveLocalFileOrNull(relative)
        if (localFile != null) {
            return runCatching { localFile.inputStream() }.getOrNull()
        }
        return runCatching { appContext.assets.open(relative) }.getOrNull()
    }

    fun readTextOrNull(pathOrUri: String): String? {
        return openInputStreamOrNull(pathOrUri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
    }

    fun openAssetFdOrNull(pathOrUri: String): AssetFileDescriptor? {
        val relative = ContentPackPaths.tryNormalizeRelativePath(pathOrUri) ?: return null
        return runCatching { appContext.assets.openFd(relative) }.getOrNull()
    }

    /**
     * 列出指定阶段目录下所有可用媒体文件名（合并 content_packs + APK assets，按文件名去重）。
     */
    fun listMergedFileNames(assetDir: String): List<String> {
        val relativeDir = ContentPackPaths.tryNormalizeRelativePath(assetDir) ?: return emptyList()
        val names = LinkedHashSet<String>()

        val packDir = File(contentRootDir, relativeDir)
        if (packDir.exists() && packDir.isDirectory) {
            packDir.listFiles { f -> f.isFile && f.length() > 0L }?.forEach { names += it.name }
        }

        val bundled = runCatching { appContext.assets.list(relativeDir) }.getOrNull().orEmpty()
        bundled.forEach { names += it }

        return names.sorted()
    }

    /**
     * 列出 APK 内置的大体积音视频相对路径（用于检测是否可从旧全量包零流量迁移到 content_packs）。
     */
    fun listBundledHeavyMediaPaths(): List<String> {
        val result = mutableListOf<String>()
        val stages = ContentPackPaths.STAGE_TO_PACK_ID.keys
        for (root in listOf("audio", "video")) {
            for (stage in stages) {
                val dir = "$root/$stage"
                val files = runCatching { appContext.assets.list(dir) }.getOrNull().orEmpty()
                for (name in files) {
                    val rel = "$dir/$name"
                    if (ContentPackPaths.isHeavyMediaPath(rel)) {
                        result += rel
                    }
                }
            }
        }
        return result.sorted()
    }

    fun hasBundledHeavyMedia(): Boolean = listBundledHeavyMediaPaths().isNotEmpty()

    /**
     * 是否存在尚未迁入持久存储 `content_packs` 的内置大体积音视频。
     */
    fun hasUnmigratedBundledHeavyMedia(): Boolean {
        return listBundledHeavyMediaPaths().any { rel ->
            val target = File(contentRootDir, rel)
            !target.exists() || target.length() <= 0L
        }
    }

    companion object {
        const val CONTENT_DIR_NAME = "content_packs"

        @Volatile
        private var INSTANCE: MediaAssetResolver? = null

        fun getInstance(context: Context): MediaAssetResolver {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MediaAssetResolver(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

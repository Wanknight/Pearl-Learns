package com.example.myapp.content

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.myapp.BuildConfig
import com.example.myapp.ota.OtaVerifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * 音视频资源增量更新与持久存储管理器。
 *
 * 特性：
 * 1. 按文件 SHA-256 增量比对：仅下载新增或变更的文件，未变化的数百 MB 音视频跳过（0 字节重复下载）；
 * 2. 支持 HTTP Range 断点续传 + 单文件原子校验落盘（`.part` → SHA-256 校验 → rename）；
 * 3. 每校验完成一个文件立刻更新 `.installed_index.json`，中途中断下次自动从断点继续；
 * 4. 支持「零流量本地迁移」：从旧全量 APK 的 assets 复制音视频到 `filesDir/content_packs/`，之后升级瘦身 APK 无需重下；
 * 5. 支持按阶段（S1/S2/S3/S4）按需下载与「仅音频省流量」模式；
 * 6. 仅在家长区显式触发，儿童课堂 0 网络请求。
 */
class ContentPackManager(
    context: Context,
    private val resolver: MediaAssetResolver = MediaAssetResolver.getInstance(context)
) {
    private val appContext = context.applicationContext
    private val contentRootDir: File = resolver.contentRootDir
    private val tempDir: File = File(contentRootDir, ".tmp")
    private val indexFile: File = File(contentRootDir, ".installed_index.json")

    @Synchronized
    fun loadLocalIndex(): Map<String, LocalContentEntry> {
        if (!indexFile.exists() || !indexFile.isFile) return emptyMap()
        return runCatching {
            ContentManifestParser.parseLocalIndex(indexFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    private fun saveLocalIndex(entries: Map<String, LocalContentEntry>) {
        if (!contentRootDir.exists()) contentRootDir.mkdirs()
        val tmp = File(contentRootDir, ".installed_index.json.tmp")
        tmp.writeText(ContentManifestParser.serializeLocalIndex(entries.values), Charsets.UTF_8)
        if (indexFile.exists()) indexFile.delete()
        if (!tmp.renameTo(indexFile)) {
            indexFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun isOnWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun getLocalStorageUsageBytes(): Long {
        if (!contentRootDir.exists()) return 0L
        return contentRootDir.walkTopDown()
            .filter { it.isFile && it.name != indexFile.name }
            .sumOf { it.length() }
    }

    fun getInstalledHeavyFileCount(): Int {
        if (!contentRootDir.exists()) return 0
        return contentRootDir.walkTopDown()
            .filter { f ->
                f.isFile && f.length() > 0L && !f.path.startsWith(tempDir.path) && run {
                    val rel = f.relativeTo(contentRootDir).invariantSeparatorsPath
                    ContentPackPaths.isHeavyMediaPath(rel)
                }
            }
            .count()
    }

    fun hasBundledHeavyMedia(): Boolean = resolver.hasBundledHeavyMedia()

    fun hasUnmigratedBundledHeavyMedia(): Boolean = resolver.hasUnmigratedBundledHeavyMedia()

    suspend fun fetchRemoteManifest(
        manifestUrl: String,
        mirrorPrefix: String = ""
    ): Result<ContentManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = manifestUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "请输入有效的资源清单地址 (media_manifest.json)"
            }
            val effectiveUrl = applyMirrorPrefix(cleanUrl, mirrorPrefix)
            val rawJson = fetchTextFollowingRedirects(effectiveUrl)
            ContentManifestParser.parse(rawJson)
        }
    }

    fun computeSyncPlan(
        remote: ContentManifest,
        stageFilter: Set<String>? = null,
        audioOnly: Boolean = false
    ): ContentSyncPlan {
        val localIndex = loadLocalIndex()
        return ContentSyncPlanner.computeDiff(
            remote = remote,
            localIndex = localIndex,
            localFileMatchesSize = { item -> localFileMatchesExpectedSize(item) },
            stageFilter = stageFilter,
            audioOnly = audioOnly
        )
    }

    fun summarizeStages(remote: ContentManifest): List<StagePackSummary> {
        val localIndex = loadLocalIndex()
        return ContentSyncPlanner.summarizeStages(
            remote = remote,
            localIndex = localIndex,
            localFileMatchesSize = { item -> localFileMatchesExpectedSize(item) }
        )
    }

    private fun localFileMatchesExpectedSize(item: ContentMediaItem): Boolean {
        val target = File(contentRootDir, item.relativePath)
        if (!target.exists() || !target.isFile || target.length() <= 0L) return false
        return item.sizeBytes <= 0L || target.length() == item.sizeBytes
    }

    /**
     * 增量下载待更新文件（支持断点续传、SHA-256 强制校验与逐文件索引落盘）。
     */
    suspend fun downloadPlan(
        manifest: ContentManifest,
        items: List<ContentMediaItem>,
        mirrorPrefix: String = "",
        isCancelled: () -> Boolean = { false },
        onProgress: (ContentDownloadProgress) -> Unit
    ): Result<ContentSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (!contentRootDir.exists()) contentRootDir.mkdirs()
            if (!tempDir.exists()) tempDir.mkdirs()

            val localIndex = loadLocalIndex().toMutableMap()
            val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            var completedBytes = 0L
            var downloadedFiles = 0
            var skippedFiles = 0

            for ((idx, item) in items.withIndex()) {
                if (isCancelled()) {
                    return@runCatching ContentSyncResult(
                        downloadedFiles = downloadedFiles,
                        skippedFiles = skippedFiles,
                        downloadedBytes = completedBytes,
                        cancelled = true
                    )
                }

                // 若本地已存在且与远端 sha256 一致，直接跳过（例如刚刚从旧包迁移）
                val targetFile = File(contentRootDir, item.relativePath)
                if (targetFile.exists() && targetFile.isFile && targetFile.length() > 0L) {
                    val sizeMatches = item.sizeBytes <= 0L || targetFile.length() == item.sizeBytes
                    if (sizeMatches && item.sha256.length == 64 &&
                        OtaVerifier.verifySha256(targetFile, item.sha256)
                    ) {
                        localIndex[item.relativePath] = LocalContentEntry(
                            relativePath = item.relativePath,
                            sha256 = item.sha256,
                            sizeBytes = targetFile.length(),
                            updatedAtMs = System.currentTimeMillis()
                        )
                        saveLocalIndex(localIndex)
                        completedBytes += targetFile.length()
                        skippedFiles++
                        onProgress(
                            ContentDownloadProgress(
                                completedFiles = idx + 1,
                                totalFiles = items.size,
                                currentFileName = item.relativePath.substringAfterLast('/'),
                                downloadedBytes = completedBytes,
                                totalBytes = totalBytes
                            )
                        )
                        continue
                    }
                }

                val partName = "${item.sha256.take(16).ifBlank { item.fileName.hashCode().toString() }}.part"
                val partFile = File(tempDir, partName)
                val downloadUrl = ContentPackPaths.resolveDownloadUrl(item, manifest.baseUrl, mirrorPrefix)

                val fileDownloaded = downloadFileWithResume(
                    urlString = downloadUrl,
                    partFile = partFile,
                    expectedSizeBytes = item.sizeBytes,
                    isCancelled = isCancelled,
                    onFileBytes = { bytesSoFar ->
                        onProgress(
                            ContentDownloadProgress(
                                completedFiles = idx,
                                totalFiles = items.size,
                                currentFileName = item.relativePath.substringAfterLast('/'),
                                downloadedBytes = completedBytes + bytesSoFar,
                                totalBytes = totalBytes
                            )
                        )
                    }
                )

                if (!fileDownloaded) {
                    return@runCatching ContentSyncResult(
                        downloadedFiles = downloadedFiles,
                        skippedFiles = skippedFiles,
                        downloadedBytes = completedBytes,
                        cancelled = true
                    )
                }

                // 强制 SHA-256 校验（防止下载损坏）
                val actualSha = OtaVerifier.computeSha256(partFile)
                if (item.sha256.length == 64 && !actualSha.equals(item.sha256, ignoreCase = true)) {
                    partFile.delete()
                    throw IllegalStateException("文件校验失败：${item.relativePath.substringAfterLast('/')}，请重试")
                }

                targetFile.parentFile?.mkdirs()
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                localIndex[item.relativePath] = LocalContentEntry(
                    relativePath = item.relativePath,
                    sha256 = actualSha,
                    sizeBytes = targetFile.length(),
                    updatedAtMs = System.currentTimeMillis()
                )
                saveLocalIndex(localIndex)

                completedBytes += targetFile.length()
                downloadedFiles++
                onProgress(
                    ContentDownloadProgress(
                        completedFiles = idx + 1,
                        totalFiles = items.size,
                        currentFileName = item.relativePath.substringAfterLast('/'),
                        downloadedBytes = completedBytes,
                        totalBytes = totalBytes
                    )
                )
            }

            ContentSyncResult(
                downloadedFiles = downloadedFiles,
                skippedFiles = skippedFiles,
                downloadedBytes = completedBytes,
                cancelled = false
            )
        }
    }

    /**
     * 零流量本地迁移：将旧全量 APK 中内置的音视频复制至持久存储 `filesDir/content_packs/`，
     * 并生成精确 SHA-256 索引。完成后升级瘦身 APK（~25MB）无需重新下载任何音视频。
     */
    suspend fun migrateBundledMediaToContentStore(
        onProgress: (ContentDownloadProgress) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val bundledPaths = resolver.listBundledHeavyMediaPaths()
            if (bundledPaths.isEmpty()) return@runCatching 0

            if (!contentRootDir.exists()) contentRootDir.mkdirs()
            val localIndex = loadLocalIndex().toMutableMap()
            var migratedCount = 0

            // 预估总字节数
            val sizes = bundledPaths.map { rel ->
                runCatching {
                    appContext.assets.openFd(rel).use { it.length }
                }.getOrDefault(0L)
            }
            val totalBytes = sizes.sum().coerceAtLeast(0L)
            var processedBytes = 0L

            bundledPaths.forEachIndexed { idx, rel ->
                val targetFile = File(contentRootDir, rel)
                val existingEntry = localIndex[rel]
                val expectedSize = sizes[idx]

                if (targetFile.exists() && targetFile.isFile && targetFile.length() > 0L &&
                    (expectedSize <= 0L || targetFile.length() == expectedSize)
                ) {
                    if (existingEntry == null || existingEntry.sha256.length != 64) {
                        val sha = OtaVerifier.computeSha256(targetFile)
                        localIndex[rel] = LocalContentEntry(rel, sha, targetFile.length(), System.currentTimeMillis())
                        saveLocalIndex(localIndex)
                    }
                    processedBytes += targetFile.length()
                    onProgress(
                        ContentDownloadProgress(
                            completedFiles = idx + 1,
                            totalFiles = bundledPaths.size,
                            currentFileName = rel.substringAfterLast('/'),
                            downloadedBytes = processedBytes,
                            totalBytes = totalBytes
                        )
                    )
                    return@forEachIndexed
                }

                targetFile.parentFile?.mkdirs()
                val tmpFile = File(targetFile.parentFile, ".${targetFile.name}.migrating")
                val digest = MessageDigest.getInstance("SHA-256")
                var fileBytes = 0L

                appContext.assets.open(rel).use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(128 * 1024)
                        var lastNotifyMs = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            digest.update(buf, 0, read)
                            fileBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastNotifyMs >= 200L) {
                                lastNotifyMs = now
                                onProgress(
                                    ContentDownloadProgress(
                                        completedFiles = idx,
                                        totalFiles = bundledPaths.size,
                                        currentFileName = rel.substringAfterLast('/'),
                                        downloadedBytes = processedBytes + fileBytes,
                                        totalBytes = totalBytes
                                    )
                                )
                            }
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }
                val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                localIndex[rel] = LocalContentEntry(
                    relativePath = rel,
                    sha256 = shaHex,
                    sizeBytes = targetFile.length(),
                    updatedAtMs = System.currentTimeMillis()
                )
                saveLocalIndex(localIndex)

                processedBytes += fileBytes
                migratedCount++
                onProgress(
                    ContentDownloadProgress(
                        completedFiles = idx + 1,
                        totalFiles = bundledPaths.size,
                        currentFileName = rel.substringAfterLast('/'),
                        downloadedBytes = processedBytes,
                        totalBytes = totalBytes
                    )
                )
            }

            migratedCount
        }
    }

    /**
     * 清理远端清单已移除的过期资源文件，释放空间。
     */
    suspend fun cleanupObsoleteFiles(remote: ContentManifest): Int = withContext(Dispatchers.IO) {
        val localIndex = loadLocalIndex().toMutableMap()
        val remotePaths = remote.items.mapTo(mutableSetOf()) { it.relativePath }
        val obsolete = localIndex.keys.filter { it !in remotePaths }
        var removed = 0
        for (rel in obsolete) {
            val file = File(contentRootDir, rel)
            if (file.exists() && file.delete()) {
                removed++
            }
            localIndex.remove(rel)
        }
        if (obsolete.isNotEmpty()) {
            saveLocalIndex(localIndex)
        }
        if (tempDir.exists()) {
            tempDir.listFiles()?.forEach { it.delete() }
        }
        removed
    }

    suspend fun clearAllContentPacks(): Long = withContext(Dispatchers.IO) {
        val freed = getLocalStorageUsageBytes()
        if (contentRootDir.exists()) {
            contentRootDir.deleteRecursively()
        }
        freed
    }

    private fun applyMirrorPrefix(url: String, mirrorPrefix: String): String {
        val clean = mirrorPrefix.trim().trimEnd('/')
        if (clean.isEmpty()) return url
        if (url.startsWith(clean, ignoreCase = true)) return url
        return "$clean/$url"
    }

    private fun fetchTextFollowingRedirects(urlString: String, maxRedirects: Int = 5): String {
        var current = urlString
        repeat(maxRedirects + 1) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Zhenguoli-Content/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("重定向缺少 Location 头")
                    current = URL(URL(current), location).toString()
                } else if (code in 200..299) {
                    return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    throw IllegalStateException("HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("重定向次数过多")
    }

    /**
     * 支持 HTTP Range 断点续传的下载实现；若服务端忽略 Range 返回 200 则自动从头覆盖。
     */
    private fun downloadFileWithResume(
        urlString: String,
        partFile: File,
        expectedSizeBytes: Long,
        isCancelled: () -> Boolean,
        onFileBytes: (Long) -> Unit,
        maxRedirects: Int = 5
    ): Boolean {
        partFile.parentFile?.mkdirs()
        var existingBytes = if (partFile.exists()) partFile.length() else 0L
        if (expectedSizeBytes > 0L && existingBytes > expectedSizeBytes) {
            partFile.delete()
            existingBytes = 0L
        }
        if (expectedSizeBytes > 0L && existingBytes == expectedSizeBytes) {
            onFileBytes(existingBytes)
            return true
        }

        var current = urlString
        repeat(maxRedirects + 1) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "Zhenguoli-Content/${BuildConfig.VERSION_NAME}")
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("下载重定向缺少 Location 头")
                    current = URL(URL(current), location).toString()
                } else if (code == HttpURLConnection.HTTP_PARTIAL || code in 200..299) {
                    val isResuming = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                    if (!isResuming && existingBytes > 0L) {
                        partFile.delete()
                        existingBytes = 0L
                    }
                    var downloaded = existingBytes
                    var lastNotifyMs = 0L
                    conn.inputStream.use { input ->
                        RandomAccessFile(partFile, "rw").use { raf ->
                            raf.seek(if (isResuming) existingBytes else 0L)
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                if (isCancelled()) return false
                                val read = input.read(buf)
                                if (read <= 0) break
                                raf.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs >= 200L) {
                                    lastNotifyMs = now
                                    onFileBytes(downloaded)
                                }
                            }
                        }
                    }
                    onFileBytes(downloaded)
                    return true
                } else if (code == 416) {
                    // Range Not Satisfiable: 清理损坏 .part 并提示重试
                    partFile.delete()
                    throw IllegalStateException("断点续传偏移异常，已清理缓存，请重试")
                } else {
                    throw IllegalStateException("资源下载失败 HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("资源下载重定向次数过多")
    }

    companion object {
        const val DEFAULT_MEDIA_MANIFEST_URL =
            "https://github.com/Wanknight/Pearl-Learns/releases/download/media-store/media_manifest.json"
    }
}

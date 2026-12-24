package com.example.myapp.ota

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.myapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * 家长专区内部 OTA 更新管理器（零后端、支持 GitHub Releases 静态 `latest.json` 与镜像加速）。
 * 安全护栏：
 * 1. 仅在家长区显式触发，儿童课堂 0 调用；
 * 2. 下载前检测 Wi-Fi 状态（针对 ~480MB 安装包）；
 * 3. 安装前强制执行 SHA-256 哈希与签名证书一致双重校验；
 * 4. 适配 Android 8+ 未知来源授权引导与 FileProvider 安全安装。
 */
class OtaUpdateManager(context: Context) {
    private val appContext = context.applicationContext
    private val apkDir = File(appContext.filesDir, "ota_apks")

    fun isOnWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun checkForUpdate(manifestUrl: String): OtaCheckResult = withContext(Dispatchers.IO) {
        val cleanUrl = manifestUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext OtaCheckResult.Error("请先填写 GitHub Releases 的 latest.json 地址")
        }
        runCatching {
            val rawJson = fetchTextFollowingRedirects(cleanUrl)
            val manifest = OtaManifestParser.parse(rawJson)
            if (manifest.isNewerThan(BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT)) {
                OtaCheckResult.UpdateAvailable(manifest = manifest, isOnWifi = isOnWifi())
            } else {
                OtaCheckResult.UpToDate(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE
                )
            }
        }.getOrElse { err ->
            OtaCheckResult.Error("检查更新失败：${err.message ?: "网络连接超时，请确认网络或填写加速镜像地址"}")
        }
    }

    /**
     * 下载并完成 SHA-256 + 签名证书双校验，返回可直接唤起安装的本地 APK 文件。
     */
    suspend fun downloadAndVerifyApk(
        manifest: OtaReleaseManifest,
        onProgress: (OtaDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!apkDir.exists()) apkDir.mkdirs()
            // 清理历史旧包防止占用数百 MB 空间
            apkDir.listFiles()?.forEach { old ->
                if (old.isFile) old.delete()
            }

            val partFile = File(apkDir, "update_v${manifest.versionCode}.apk.part")
            val finalFile = File(apkDir, "update_v${manifest.versionCode}.apk")

            downloadFileFollowingRedirects(
                urlString = manifest.apkUrl,
                destFile = partFile,
                expectedSizeHint = manifest.fileSizeBytes,
                onProgress = onProgress
            )

            // 1. 强制 SHA-256 校验（只要清单提供 sha256 必须 100% 匹配）
            if (manifest.sha256.isNotBlank()) {
                val okHash = OtaVerifier.verifySha256(partFile, manifest.sha256)
                if (!okHash) {
                    partFile.delete()
                    throw IllegalStateException("安装包 SHA-256 校验失败，文件可能下载不完整，请重试")
                }
            }

            // 2. 强制签名证书一致性校验（防止签名不一致导致覆盖安装失败或脏包）
            val sigOk = verifySameSigningCertificate(partFile)
            if (!sigOk) {
                partFile.delete()
                throw IllegalStateException("新包签名与当前应用不一致（若当前为旧 Debug 测试包，需先卸载再装正式签名包）")
            }

            if (finalFile.exists()) finalFile.delete()
            check(partFile.renameTo(finalFile)) { "无法落盘校验后的安装包" }
            finalFile
        }
    }

    fun launchSystemInstaller(apkFile: File): Result<Unit> = runCatching {
        val authority = "${appContext.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(appContext, authority, apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appContext.startActivity(intent)
    }

    @Suppress("DEPRECATION")
    private fun verifySameSigningCertificate(apkFile: File): Boolean {
        val pm = appContext.packageManager
        val installedDigests = extractSigningDigests(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNATURES)
            }
        )
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
        } ?: return false
        val archiveDigests = extractSigningDigests(archiveInfo)
        return installedDigests.isNotEmpty() && installedDigests.intersect(archiveDigests).isNotEmpty()
    }

    @Suppress("DEPRECATION")
    private fun extractSigningDigests(pkgInfo: android.content.pm.PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pkgInfo.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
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
                setRequestProperty("User-Agent", "Zhenguoli-OTA/${BuildConfig.VERSION_NAME}")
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

    private fun downloadFileFollowingRedirects(
        urlString: String,
        destFile: File,
        expectedSizeHint: Long,
        onProgress: (OtaDownloadProgress) -> Unit,
        maxRedirects: Int = 5
    ) {
        var current = urlString
        repeat(maxRedirects + 1) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "Zhenguoli-OTA/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("下载重定向缺少 Location 头")
                    current = URL(URL(current), location).toString()
                } else if (code in 200..299) {
                    val total = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSizeHint
                    var downloaded = 0L
                    var lastNotifyMs = 0L
                    conn.inputStream.use { input ->
                        destFile.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs >= 200L || downloaded == total) {
                                    lastNotifyMs = now
                                    onProgress(OtaDownloadProgress(downloaded, total))
                                }
                            }
                        }
                    }
                    onProgress(OtaDownloadProgress(downloaded, total.coerceAtLeast(downloaded)))
                    return
                } else {
                    throw IllegalStateException("下载失败 HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("下载重定向次数过多")
    }

    companion object {
        const val DEFAULT_GITHUB_MANIFEST_URL =
            "https://github.com/Wanknight/Pearl-Learns/releases/latest/download/latest.json"
    }
}

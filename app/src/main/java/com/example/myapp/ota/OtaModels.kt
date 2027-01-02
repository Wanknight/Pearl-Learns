package com.example.myapp.ota

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * 静态 OTA 清单（托管于 GitHub Releases 的 `latest.json` 或直接兼容 GitHub Releases API JSON）。
 */
data class OtaReleaseManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val fileSizeBytes: Long = 0L,
    val changelog: String = "",
    val minSdk: Int = 24,
    val apkMode: String = "full",
    val mediaManifestUrl: String = "",
    val fullApkUrl: String = "",
    val fullApkSha256: String = "",
    val fullApkSizeBytes: Long = 0L
) {
    val isSlimApk: Boolean
        get() = apkMode.equals("slim", ignoreCase = true)

    fun isNewerThan(currentVersionCode: Int, currentSdkInt: Int): Boolean {
        return versionCode > currentVersionCode && currentSdkInt >= minSdk
    }
}

sealed class OtaCheckResult {
    data class UpdateAvailable(val manifest: OtaReleaseManifest, val isOnWifi: Boolean) : OtaCheckResult()
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : OtaCheckResult()
    data class Error(val message: String) : OtaCheckResult()
}

data class OtaDownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

object OtaManifestParser {

    /**
     * 兼容解析：
     * 1. 标准 `latest.json`（推荐：由 `tools/build_ota_release.py` 自动生成并上传至 GitHub Releases）
     * 2. GitHub Releases API `/releases/latest` 原始响应（自动提取 `tag_name`、`.apk` 附件与 `body` 中 `sha256:`）
     */
    fun parse(rawJson: String): OtaReleaseManifest {
        val root = JSONObject(rawJson)
        if (root.has("apkUrl") && root.has("versionCode")) {
            val versionCode = root.getInt("versionCode")
            val versionName = root.getString("versionName").trim()
            val apkUrl = root.getString("apkUrl").trim()
            val sha256 = root.optString("sha256", "").trim().lowercase()
            require(versionCode > 0) { "Invalid versionCode: $versionCode" }
            require(apkUrl.startsWith("https://") || apkUrl.startsWith("http://")) {
                "Invalid apkUrl: $apkUrl"
            }
            return OtaReleaseManifest(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                sha256 = sha256,
                fileSizeBytes = root.optLong("fileSizeBytes", 0L).coerceAtLeast(0L),
                changelog = root.optString("changelog", "").trim(),
                minSdk = root.optInt("minSdk", 24),
                apkMode = root.optString("apkMode", "full").trim().lowercase(),
                mediaManifestUrl = root.optString("mediaManifestUrl", "").trim(),
                fullApkUrl = root.optString("fullApkUrl", "").trim(),
                fullApkSha256 = root.optString("fullApkSha256", "").trim().lowercase(),
                fullApkSizeBytes = root.optLong("fullApkSizeBytes", 0L).coerceAtLeast(0L)
            )
        }

        // Fallback: GitHub Releases API format
        val tagName = root.optString("tag_name", "").trim()
        val body = root.optString("body", "").trim()
        val assets = root.optJSONArray("assets")
        var apkUrl = ""
        var fileSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").trim()
                    fileSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                    break
                }
            }
        }
        require(apkUrl.isNotBlank()) { "GitHub Release 中未找到 .apk 安装包附件" }

        val codeMatch = Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE).find(body)
        val versionCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: parseVersionCodeFromTag(tagName)
        val shaMatch = Regex("""sha256\s*[:=]\s*([a-fA-F0-9]{64})""", RegexOption.IGNORE_CASE).find(body)
        val sha256 = shaMatch?.groupValues?.getOrNull(1)?.lowercase().orEmpty()

        return OtaReleaseManifest(
            versionCode = versionCode,
            versionName = tagName.removePrefix("v").ifBlank { "1.0" },
            apkUrl = apkUrl,
            sha256 = sha256,
            fileSizeBytes = fileSize,
            changelog = body
        )
    }

    private fun parseVersionCodeFromTag(tag: String): Int {
        val nums = Regex("""\d+""").findAll(tag).map { it.value.toInt() }.toList()
        if (nums.isEmpty()) return 1
        return when (nums.size) {
            1 -> nums[0]
            2 -> nums[0] * 100 + nums[1]
            else -> nums[0] * 10000 + nums[1] * 100 + nums[2]
        }
    }
}

object OtaVerifier {
    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(file: File, expectedSha256: String): Boolean {
        val expected = expectedSha256.trim().lowercase()
        if (expected.length != 64) return false
        return computeSha256(file).equals(expected, ignoreCase = true)
    }
}

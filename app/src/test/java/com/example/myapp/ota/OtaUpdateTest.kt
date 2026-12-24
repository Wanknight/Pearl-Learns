package com.example.myapp.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OtaUpdateTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun manifestParser_parsesStandardLatestJsonAndEvaluatesVersion() {
        val raw = """
            {
              "versionCode": 2,
              "versionName": "1.1",
              "apkUrl": "https://github.com/panknight/Pearl-Learns/releases/download/v1.1/zhenguoli-v1.1-b2.apk",
              "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
              "fileSizeBytes": 502054292,
              "minSdk": 24,
              "changelog": "新增 023 样板课与首页优化"
            }
        """.trimIndent()

        val manifest = OtaManifestParser.parse(raw)
        assertEquals(2, manifest.versionCode)
        assertEquals("1.1", manifest.versionName)
        assertTrue(manifest.isNewerThan(currentVersionCode = 1, currentSdkInt = 34))
        assertFalse(manifest.isNewerThan(currentVersionCode = 2, currentSdkInt = 34))
        assertFalse(manifest.isNewerThan(currentVersionCode = 1, currentSdkInt = 23))
    }

    @Test
    fun manifestParser_parsesGitHubReleaseApiFallback() {
        val raw = """
            {
              "tag_name": "v1.2",
              "body": "versionCode: 3\nsha256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\n修复音频切片",
              "assets": [
                {
                  "name": "zhenguoli-v1.2.apk",
                  "size": 480000000,
                  "browser_download_url": "https://github.com/panknight/Pearl-Learns/releases/download/v1.2/zhenguoli-v1.2.apk"
                }
              ]
            }
        """.trimIndent()

        val manifest = OtaManifestParser.parse(raw)
        assertEquals(3, manifest.versionCode)
        assertEquals("1.2", manifest.versionName)
        assertEquals(64, manifest.sha256.length)
        assertTrue(manifest.apkUrl.endsWith(".apk"))
    }

    @Test
    fun verifier_computesAndValidatesSha256Correctly() {
        val f = File(tempFolder.root, "sample.apk")
        f.writeText("zhenguoli-ota-payload", Charsets.UTF_8)
        val digest = OtaVerifier.computeSha256(f)
        assertEquals(64, digest.length)
        assertTrue(OtaVerifier.verifySha256(f, digest))
        assertFalse(OtaVerifier.verifySha256(f, "0".repeat(64)))
    }
}

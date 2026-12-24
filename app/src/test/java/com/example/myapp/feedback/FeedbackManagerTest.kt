package com.example.myapp.feedback

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FeedbackManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun submitFeedbackWithoutToken_persistsLocallyAndBuildsPrefilledGitHubUrl() = runBlocking {
        val storeFile = File(tempFolder.root, "feedback/feedback_history.json")
        val manager = FeedbackManager(
            storageFile = storeFile,
            repoSlug = "Wanknight/Pearl-Learns",
            appVersionProvider = { "v1.3.00 (Build 4)" },
            deviceInfoProvider = { "OnePlus PLP110 / Android 15 (SDK 35)" }
        )

        val result = manager.submitFeedback(
            category = FeedbackCategory.CONTENT,
            title = "Hello Hello 字幕对齐",
            detail = "前奏歌词很准，希望后面再加新儿歌",
            githubToken = null
        )

        assertTrue(result is FeedbackSubmitResult.SavedLocally)
        val saved = result as FeedbackSubmitResult.SavedLocally
        assertTrue(saved.prefilledIssueUrl.startsWith("https://github.com/Wanknight/Pearl-Learns/issues/new?"))
        assertTrue(saved.prefilledIssueUrl.contains("labels=curriculum"))

        // Reload from disk with a brand-new instance
        val reloaded = FeedbackManager(storageFile = storeFile).loadRecords()
        assertEquals(1, reloaded.size)
        assertEquals("Hello Hello 字幕对齐", reloaded.first().title)
        assertEquals("v1.3.00 (Build 4)", reloaded.first().appVersion)
        assertEquals(FeedbackSyncStatus.LOCAL_ONLY, reloaded.first().status)

        val md = manager.exportAllAsMarkdown()
        assertTrue(md.contains("Hello Hello 字幕对齐"))
        assertTrue(md.contains("v1.3.00 (Build 4)"))
    }

    @Test
    fun versionNamingRule_matchesMajorMinorTwoDigitPatch() {
        val regex = Regex("^\\d+\\.\\d+\\.\\d{2}$")
        assertTrue(regex.matches("1.0.00"))
        assertTrue(regex.matches("1.3.00"))
        assertTrue(regex.matches("1.3.01"))
        assertTrue(regex.matches("2.0.00"))
    }
}

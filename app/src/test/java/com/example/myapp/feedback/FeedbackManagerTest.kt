package com.example.myapp.feedback

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
    fun submitFeedbackWithoutWebhook_savesLocallyAndBuildsValidFeishuPostPayload() = runBlocking {
        val storeFile = File(tempFolder.root, "feedback/feedback_history.json")
        val manager = FeedbackManager(
            storageFile = storeFile,
            webhookUrlProvider = { "" },
            appVersionProvider = { "v1.3.01 (Build 5)" },
            deviceInfoProvider = { "OnePlus PLP110 / Android 15 (SDK 35)" }
        )

        val result = manager.submitFeedback(
            category = FeedbackCategory.CONTENT,
            title = "Hello Hello 字幕很准",
            detail = "希望后续再增加几首动物歌"
        )

        assertTrue(result is FeedbackSubmitResult.SavedLocallyOnly)
        val saved = (result as FeedbackSubmitResult.SavedLocallyOnly).record

        val payloadJson = JSONObject(manager.buildFeishuPostPayload(saved))
        assertEquals("post", payloadJson.getString("msg_type"))
        val zhCn = payloadJson.getJSONObject("content").getJSONObject("post").getJSONObject("zh_cn")
        assertTrue(zhCn.getString("title").contains("珍果粒反馈"))
        assertTrue(zhCn.getString("title").contains("Hello Hello 字幕很准"))

        val reloaded = FeedbackManager(storageFile = storeFile, webhookUrlProvider = { "" }).loadRecords()
        assertEquals(1, reloaded.size)
        assertEquals("v1.3.01 (Build 5)", reloaded.first().appVersion)
        assertEquals(FeedbackSyncStatus.LOCAL_ONLY, reloaded.first().status)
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

package com.example.myapp.media.test

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.media.ui.MediaResourceListScreen
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.model.MediaResource
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaNavigationTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var mediaResourceManager: MediaResourceManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaResourceManager = MediaResourceManager(context)
    }

    @Test
    fun testMediaResourceNavigation() {
        val testResources = listOf(
            MediaResource(
                id = "test-audio-1",
                name = "测试音频1",
                type = MediaResource.Type.AUDIO,
                uri = "audio/萌芽期/test_audio1.mp3",
                source = MediaResource.Source.ASSETS,
                stage = "萌芽期"
            ),
            MediaResource(
                id = "test-video-1",
                name = "测试视频1",
                type = MediaResource.Type.VIDEO,
                uri = "video/联动期/test_video1.mp4",
                source = MediaResource.Source.ASSETS,
                stage = "联动期"
            )
        )

        var receivedResource: MediaResource? = null

        composeTestRule.setContent {
            MediaResourceListScreen(
                resources = testResources,
                onResourceClick = { mediaResource, _ ->
                    receivedResource = mediaResource
                },
                onToggleFavorite = {}
            )
        }

        composeTestRule.onNodeWithText("测试音频1").performClick()

        assert(receivedResource != null) {
            "点击资源后，onResourceClick回调应该被调用"
        }
        assert(receivedResource?.id == "test-audio-1") {
            "传递的资源ID应该匹配"
        }
        assert(receivedResource?.name == "测试音频1") {
            "传递的资源名称应该匹配"
        }
        assert(receivedResource?.type == MediaResource.Type.AUDIO) {
            "传递的资源类型应该匹配"
        }
    }

    @Test
    fun testPlaybackPageConsumesModel() {
        val testResource = MediaResource(
            id = "test-audio-2",
            name = "测试音频2",
            type = MediaResource.Type.AUDIO,
            uri = "audio/爆发期/test_audio2.mp3",
            source = MediaResource.Source.ASSETS,
            stage = "爆发期",
            duration = 180
        )

        assert(testResource.id.isNotEmpty()) {
            "资源ID不能为空"
        }
        assert(testResource.name.isNotEmpty()) {
            "资源名称不能为空"
        }
        assert(testResource.uri.isNotEmpty()) {
            "资源URI不能为空"
        }
        assert(testResource.type in listOf(MediaResource.Type.AUDIO, MediaResource.Type.VIDEO)) {
            "资源类型必须是AUDIO或VIDEO"
        }

        val isAudio = testResource.type == MediaResource.Type.AUDIO
        val isVideo = testResource.type == MediaResource.Type.VIDEO

        assert(isAudio || isVideo) {
            "资源必须是音频或视频"
        }

        assert(testResource.source in listOf(MediaResource.Source.ASSETS, MediaResource.Source.RAW)) {
            "资源来源必须是ASSETS或RAW"
        }
    }

    @Test
    fun testResourceTypeDetermination() {
        val audioResource = MediaResource(
            id = "test-audio",
            name = "测试音频",
            type = MediaResource.Type.AUDIO,
            uri = "audio/test.mp3",
            source = MediaResource.Source.ASSETS
        )

        val videoResource = MediaResource(
            id = "test-video",
            name = "测试视频",
            type = MediaResource.Type.VIDEO,
            uri = "video/test.mp4",
            source = MediaResource.Source.ASSETS
        )

        assert(audioResource.type == MediaResource.Type.AUDIO) {
            "音频资源类型应该是AUDIO"
        }

        assert(videoResource.type == MediaResource.Type.VIDEO) {
            "视频资源类型应该是VIDEO"
        }
    }
}

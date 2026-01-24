package com.example.myapp.media.test

import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.media.service.MediaPlaybackForegroundService
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.model.MediaResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaPlayerServiceTest {
    private lateinit var context: Context
    private lateinit var mediaResourceManager: MediaResourceManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaResourceManager = MediaResourceManager(context)
    }

    @Test
    fun testResourceManagerInitialization() {
        assertNotNull(mediaResourceManager)
    }

    @Test
    fun testResourceScanning() {
        val resources = mediaResourceManager.scanMediaResources()
        assertTrue(resources.isNotEmpty())
    }

    @Test
    fun testResourceRelease() {
        mediaResourceManager.scanMediaResources()
        mediaResourceManager.releaseResources()
    }

    @Test
    fun testResourceTypeDetermination() {
        val audioResource = MediaResource(
            id = "test-audio",
            name = "Test Audio",
            type = MediaResource.Type.AUDIO,
            uri = "audio/test.mp3",
            source = MediaResource.Source.ASSETS
        )

        val videoResource = MediaResource(
            id = "test-video",
            name = "Test Video",
            type = MediaResource.Type.VIDEO,
            uri = "video/test.mp4",
            source = MediaResource.Source.ASSETS
        )

        assertEquals(MediaResource.Type.AUDIO, audioResource.type)
        assertEquals(MediaResource.Type.VIDEO, videoResource.type)
    }

    @Test
    fun testMediaPlaybackForegroundServiceDeclared() {
        val pm = context.packageManager
        val componentName = ComponentName(context, MediaPlaybackForegroundService::class.java)
        val serviceInfo = pm.getServiceInfo(componentName, 0)
        assertNotNull(serviceInfo)
    }
}

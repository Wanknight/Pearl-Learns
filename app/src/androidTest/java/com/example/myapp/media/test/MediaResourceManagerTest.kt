package com.example.myapp.media.test

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.model.MediaResource
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaResourceManagerTest {
    private lateinit var context: Context
    private lateinit var mediaResourceManager: MediaResourceManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaResourceManager = MediaResourceManager(context)
    }

    @Test
    fun testScanMediaResources() {
        val resources = mediaResourceManager.scanMediaResources()
        assertTrue(resources.isNotEmpty())

        resources.forEach {
            assert(it.id.isNotEmpty()) {
                "资源ID不能为空"
            }
            assert(it.uri.isNotEmpty()) {
                "资源URI不能为空"
            }
        }
    }

    @Test
    fun testGetMediaResourcesByType() {
        mediaResourceManager.scanMediaResources()

        val audioResources = mediaResourceManager.getMediaResourcesByType(MediaResource.Type.AUDIO)
        assertTrue(audioResources.isNotEmpty())
        audioResources.forEach {
            assert(it.type == MediaResource.Type.AUDIO)
        }

        val videoResources = mediaResourceManager.getMediaResourcesByType(MediaResource.Type.VIDEO)
        assertTrue(videoResources.isNotEmpty())
        videoResources.forEach {
            assert(it.type == MediaResource.Type.VIDEO)
        }
    }

    @Test
    fun testGetMediaResourcesBySource() {
        mediaResourceManager.scanMediaResources()

        val assetsResources = mediaResourceManager.getMediaResourcesBySource(MediaResource.Source.ASSETS)
        assetsResources.forEach {
            assert(it.source == MediaResource.Source.ASSETS)
        }

        val rawResources = mediaResourceManager.getMediaResourcesBySource(MediaResource.Source.RAW)
        rawResources.forEach {
            assert(it.source == MediaResource.Source.RAW)
        }
    }
}

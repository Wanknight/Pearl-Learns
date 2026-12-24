package com.example.myapp.media.test

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaPlayerLifecycleTest {
    private lateinit var context: Context
    private lateinit var mediaPlayerService: MediaPlayerService

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaPlayerService = MediaPlayerService.getInstance(context)
    }

    @Test
    fun testRotationScreenScenario() = runBlocking {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.initializePlayer()
        }

        val testResource = MediaResource(
            id = "test-rotation",
            name = "Test Rotation",
            type = MediaResource.Type.AUDIO,
            uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
            source = MediaResource.Source.ASSETS,
            stage = "萌芽期"
        )

        val success = mediaPlayerService.setMediaItemFromResource(testResource)
        assertTrue(success)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.play()
        }

        val newMediaPlayerService = MediaPlayerService.getInstance(context)
        assertSame(mediaPlayerService, newMediaPlayerService)
        assertTrue(newMediaPlayerService.isPlayerInitialized())
    }

    @Test
    fun testBackgroundSwitchScenario() = runBlocking {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.initializePlayer()
        }

        val testResource = MediaResource(
            id = "test-background",
            name = "Test Background",
            type = MediaResource.Type.AUDIO,
            uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
            source = MediaResource.Source.ASSETS,
            stage = "萌芽期"
        )

        val success = mediaPlayerService.setMediaItemFromResource(testResource)
        assertTrue(success)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.play()
            mediaPlayerService.pause()
            mediaPlayerService.play()
        }
        assertTrue(mediaPlayerService.isPlaying())
    }

    @Test
    fun testResourceRelease() = runBlocking {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.initializePlayer()
        }

        val testResource = MediaResource(
            id = "test-release",
            name = "Test Release",
            type = MediaResource.Type.AUDIO,
            uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
            source = MediaResource.Source.ASSETS,
            stage = "萌芽期"
        )

        val success = mediaPlayerService.setMediaItemFromResource(testResource)
        assertTrue(success)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.play()
            mediaPlayerService.releasePlayer()
        }
        assertFalse(mediaPlayerService.isPlayerInitialized())
    }

    @Test
    fun testSingletonPattern() {
        val anotherInstance = MediaPlayerService.getInstance(context)
        assertSame(mediaPlayerService, anotherInstance)
    }

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            MediaPlayerService.destroyInstance()
        }
    }
}

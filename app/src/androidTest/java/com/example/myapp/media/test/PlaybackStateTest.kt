package com.example.myapp.media.test

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackStateTest {
    private lateinit var context: Context
    private lateinit var mediaPlayerService: MediaPlayerService

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaPlayerService = MediaPlayerService.getInstance(context)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.initializePlayer()
        }
    }

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            MediaPlayerService.destroyInstance()
        }
    }

    @Test
    fun testPlaybackStateTransitions() {
        val testResource = MediaResource(
            id = "test-audio-1",
            name = "测试音频",
            type = MediaResource.Type.AUDIO,
            uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
            source = MediaResource.Source.ASSETS,
            stage = "萌芽期"
        )

        val success = mediaPlayerService.setMediaItemFromResource(testResource)
        assertTrue(success)

        runBlocking {
            val states = mutableListOf<MediaPlayerService.PlaybackState>()
            val job: Job = launch {
                mediaPlayerService.playbackState.collect {
                    states.add(it)
                }
            }

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                mediaPlayerService.play()
            }
            delay(300)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                mediaPlayerService.pause()
            }
            delay(200)

            job.cancel()

            assert(states.isNotEmpty())
            assert(states.any { it.isPlaying })
        }
    }

    @Test
    fun testPlaybackPositionUpdates() {
        val testResource = MediaResource(
            id = "test-audio-2",
            name = "测试音频",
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
        Thread.sleep(400)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            mediaPlayerService.pause()
        }

        runBlocking {
            val last = mediaPlayerService.playbackState.replayCache.lastOrNull()
            assert(last != null)
            assert(last!!.currentPosition >= 0)
        }
    }

    @Test
    fun testPlaybackStateSharedFlow() {
        val testResource = MediaResource(
            id = "test-audio-3",
            name = "测试音频",
            type = MediaResource.Type.AUDIO,
            uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
            source = MediaResource.Source.ASSETS,
            stage = "萌芽期"
        )

        val success = mediaPlayerService.setMediaItemFromResource(testResource)
        assertTrue(success)

        runBlocking {
            val states = mutableListOf<MediaPlayerService.PlaybackState>()

            val job = launch {
                mediaPlayerService.playbackState.collect {
                    states.add(it)
                }
            }

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                mediaPlayerService.play()
            }
            delay(200)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                mediaPlayerService.pause()
            }
            delay(200)

            job.cancel()
            assertTrue(states.size >= 1)
        }
    }
}

package com.example.myapp.farm

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.myapp.activity.VoiceManifest
import com.example.myapp.content.MediaAssetResolver

/** One audio focus owner. A card may never replace an unfinished prompt. */
internal class FarmAudio(context: Context) {
    private val resolver = MediaAssetResolver.getInstance(context)
    private val player = ExoPlayer.Builder(context.applicationContext).setHandleAudioBecomingNoisy(true)
        .build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
        }
    private var request = 0L
    private var listener: Player.Listener? = null
    private var protectedPrompt = false

    fun stop() {
        request++
        listener?.let(player::removeListener)
        listener = null
        protectedPrompt = false
        player.stop()
        player.clearMediaItems()
    }

    fun release() {
        stop()
        player.release()
    }

    private fun play(items: List<MediaItem>, prompt: Boolean, finished: (Boolean) -> Unit) {
        stop()
        val ticket = request
        protectedPrompt = prompt
        fun complete(ok: Boolean) {
            if (request != ticket) return
            stop()
            finished(ok)
        }
        val callbacks = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && player.playbackState == Player.STATE_ENDED) complete(true)
            }
            override fun onPlayerError(error: PlaybackException) = complete(false)
        }
        listener = callbacks
        player.addListener(callbacks)
        runCatching {
            player.setMediaItems(items)
            player.prepare()
            player.play()
        }.onFailure { complete(false) }
    }

    fun voices(manifest: VoiceManifest?, ids: List<String>, prompt: Boolean = false, done: (Boolean) -> Unit = {}) {
        if (!prompt && protectedPrompt) return
        val items = ids.map { id ->
            val path = manifest?.find(id)?.assetPath
            if (path.isNullOrBlank()) return done(false)
            MediaItem.fromUri(resolver.resolvePlayableUri("asset:///$path"))
        }
        play(items, prompt, done)
    }

    /** If a real animal SFX asset exists (assets/sfx/animals/{id}.mp3), play SFX first then English word. */
    fun animalCue(
        manifest: VoiceManifest?,
        sfxAssetPath: String?,
        wordVoiceId: String,
        prompt: Boolean = false,
        done: (Boolean) -> Unit = {}
    ) {
        if (!prompt && protectedPrompt) return
        val wordPath = manifest?.find(wordVoiceId)?.assetPath
        val items = buildList {
            if (!sfxAssetPath.isNullOrBlank()) add(MediaItem.fromUri(resolver.resolvePlayableUri("asset:///$sfxAssetPath")))
            if (!wordPath.isNullOrBlank()) add(MediaItem.fromUri(resolver.resolvePlayableUri("asset:///$wordPath")))
        }
        if (items.isEmpty()) return done(false)
        play(items, prompt, done)
    }

    fun song(done: (Boolean) -> Unit) {
        val songUri = resolver.resolvePlayableUri("asset:///audio/爆发期/016.Old MacDonald Had A Farm.mp3")
        val item = MediaItem.Builder().setUri(songUri)
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(206000L).build())
            .build()
        play(listOf(item), false, done)
    }

    fun pauseSong() = player.pause()
    fun resumeSong() = player.play()
}

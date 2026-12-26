package com.example.myapp.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.myapp.R
import com.example.myapp.utils.UserPreferences
import java.util.Collections
import kotlin.random.Random

enum class SfxType {
    TAP,
    FLIP,
    SPARKLE,
    CELEBRATE,
    CORRECT_CHIME,
    WRONG_SOFT
}

object SoundEffectManager {
    @Volatile
    private var soundPool: SoundPool? = null
    @Volatile
    private var tapId: Int = 0
    @Volatile
    private var flipId: Int = 0
    @Volatile
    private var sparkleId: Int = 0
    @Volatile
    private var celebrateId: Int = 0
    @Volatile
    private var correctChimeId: Int = 0
    @Volatile
    private var wrongSoftId: Int = 0
    @Volatile
    private var initialized = false
    private val loadedIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedIds.add(sampleId)
                }
            }
            tapId = pool.load(appCtx, R.raw.sfx_tap, 1)
            flipId = pool.load(appCtx, R.raw.sfx_flip, 1)
            sparkleId = pool.load(appCtx, R.raw.sfx_sparkle, 1)
            celebrateId = pool.load(appCtx, R.raw.sfx_celebrate, 1)
            correctChimeId = pool.load(appCtx, R.raw.sfx_correct_chime, 1)
            wrongSoftId = pool.load(appCtx, R.raw.sfx_wrong_soft, 1)
            soundPool = pool
            initialized = true
        }
    }

    fun playTap(context: Context) {
        val jitterRate = 0.95f + Random.nextFloat() * 0.10f
        play(context, SfxType.TAP, 0.45f, jitterRate)
    }

    fun playFlip(context: Context) {
        val jitterRate = 0.96f + Random.nextFloat() * 0.09f
        play(context, SfxType.FLIP, 0.52f, jitterRate)
    }

    fun playSparkle(context: Context, ascendingStep: Int = 0) {
        val stepRate = when (ascendingStep) {
            1 -> 0.92f
            2 -> 1.00f
            3 -> 1.12f
            else -> 0.98f + Random.nextFloat() * 0.06f
        }
        play(context, SfxType.SPARKLE, 0.70f, stepRate)
    }

    fun playCorrectChime(context: Context) = play(context, SfxType.CORRECT_CHIME, 0.78f, 1.0f)

    fun playWrongSoft(context: Context) = play(context, SfxType.WRONG_SOFT, 0.60f, 1.0f)

    fun playCelebrate(context: Context) = play(context, SfxType.CELEBRATE, 0.80f, 1.0f)

    private fun play(context: Context, type: SfxType, volume: Float, rate: Float) {
        if (!UserPreferences.getInstance(context).soundEffectsEnabled) return
        if (!initialized) init(context)
        val soundId = when (type) {
            SfxType.TAP -> tapId
            SfxType.FLIP -> flipId
            SfxType.SPARKLE -> sparkleId
            SfxType.CELEBRATE -> celebrateId
            SfxType.CORRECT_CHIME -> correctChimeId
            SfxType.WRONG_SOFT -> wrongSoftId
        }
        if (soundId != 0 && loadedIds.contains(soundId)) {
            soundPool?.play(soundId, volume, volume, 1, 0, rate.coerceIn(0.5f, 2.0f))
        }
    }
}

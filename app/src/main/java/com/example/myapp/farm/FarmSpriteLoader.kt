package com.example.myapp.farm

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

/**
 * 轻量分层纸艺贴图加载器（WebP 离线 assets + 内存缓存，单张仅 ~35 KB）。
 */
object FarmSpriteLoader {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun load(context: Context, assetName: String): ImageBitmap? {
        cache[assetName]?.let { return it }
        val candidates = listOf(
            "sprites/farm/$assetName.webp",
            "sprites/farm/${assetName.removeSuffix("_happy")}_idle.webp"
        )
        val resolver = com.example.myapp.content.MediaAssetResolver.getInstance(context)
        for (path in candidates) {
            val bmp = runCatching {
                resolver.openInputStreamOrNull(path)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
            if (bmp != null) {
                cache[assetName] = bmp
                return bmp
            }
        }
        return null
    }
}

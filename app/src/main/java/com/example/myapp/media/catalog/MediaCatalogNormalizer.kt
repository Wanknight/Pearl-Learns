package com.example.myapp.media.catalog

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.myapp.database.MediaResourceEntity
import com.example.myapp.model.MediaResource

object MediaCatalogNormalizer {
    private val leadingNumberPrefixRegex = Regex("^\\s*\\d{1,4}\\s*[._\\-]+\\s*")
    private val trailingHashSuffixRegex = Regex("\\s*#\\d+\\s*$")

    private val knownDurationMsByFileStem: Map<String, Long> = mapOf(
        "001.Five Little Monkeys" to 129_384L,
        "016.Old MacDonald Had A Farm" to 209_345L,
        "154.Follow Me" to 106_475L,
        "209.Open Shut Them #4" to 150_962L,
        "013.Head Shoulders Knees & Toes (Learn It)" to 70_635L,
        "061.Head Shoulders Knees & Toes" to 96_000L,
        "023.One Little Finger" to 144_640L,
        "040.Put On Your Shoes" to 181_499L,
        "063.The Bath Song" to 136_856L,
        "091.Walking Walking" to 111_360L,
        "189.Open Shut Them" to 150_962L,
        "213.Hello Hello!" to 80_666L,
        "047.Skidamarink (Animated Version)" to 147_435L,
        "069.Make A Circle" to 75_598L,
        "192.Skidamarink" to 145_476L
    )

    fun cleanDisplayTitle(raw: String): String {
        val withoutExt = raw.trim()
            .removeSuffix(".mp3")
            .removeSuffix(".MP3")
            .removeSuffix(".mp4")
            .removeSuffix(".MP4")
        val stripped = withoutExt
            .replace(leadingNumberPrefixRegex, "")
            .replace(trailingHashSuffixRegex, "")
            .trim()
        return stripped.ifBlank { raw.trim() }
    }

    fun inferThemeLabel(rawOrCleanTitle: String, existingTheme: String = ""): String {
        val cleanExisting = existingTheme.trim()
        if (cleanExisting.isNotBlank() && !cleanExisting.equals("TPR", ignoreCase = true)) {
            return cleanExisting
        }
        val lower = rawOrCleanTitle.lowercase()
        return when {
            "hello" in lower || "skidamarink" in lower || "happy" in lower -> "问候与情感"
            "head" in lower || "finger" in lower || "bath" in lower -> "身体部位"
            "monkey" in lower || "macdonald" in lower || "duck" in lower -> "动物律动"
            "shoes" in lower || "clean" in lower || "breakfast" in lower -> "生活自理"
            "walk" in lower || "follow" in lower || "circle" in lower || "open" in lower -> "全身动作"
            else -> "律动儿歌"
        }
    }

    fun resolveAssetDurationSeconds(context: Context?, assetRelativePath: String, fileStem: String): Int {
        knownDurationMsByFileStem[fileStem]?.let { ms ->
            return ((ms + 500L) / 1000L).toInt().coerceAtLeast(1)
        }
        val cleanTitle = cleanDisplayTitle(fileStem)
        knownDurationMsByFileStem.entries.firstOrNull { (k, _) ->
            cleanDisplayTitle(k).equals(cleanTitle, ignoreCase = true)
        }?.value?.let { ms ->
            return ((ms + 500L) / 1000L).toInt().coerceAtLeast(1)
        }

        if (context == null) return 0
        val resolver = com.example.myapp.content.MediaAssetResolver.getInstance(context)
        val retriever = MediaMetadataRetriever()
        return try {
            val localFile = resolver.resolveLocalFileOrNull(assetRelativePath)
            if (localFile != null) {
                retriever.setDataSource(localFile.absolutePath)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                if (durationMs > 0L) ((durationMs + 500L) / 1000L).toInt().coerceAtLeast(1) else 0
            } else {
                resolver.openAssetFdOrNull(assetRelativePath)?.use { afd ->
                    retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    if (durationMs > 0L) ((durationMs + 500L) / 1000L).toInt().coerceAtLeast(1) else 0
                } ?: 0
            }
        } catch (_: Exception) {
            0
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun MediaResourceEntity.toDomainModel(): MediaResource {
        val mediaType = when (type.lowercase()) {
            "video" -> MediaResource.Type.VIDEO
            else -> MediaResource.Type.AUDIO
        }
        val mediaSource = if (
            source.equals("assets", ignoreCase = true) ||
            path.startsWith("asset://", ignoreCase = true) ||
            path.startsWith("audio/", ignoreCase = true) ||
            path.startsWith("video/", ignoreCase = true)
        ) {
            MediaResource.Source.ASSETS
        } else {
            MediaResource.Source.RAW
        }
        val cleanName = cleanDisplayTitle(title)
        val fallbackSecs = if (duration > 0) {
            duration
        } else {
            val stem = path.substringAfterLast('/').substringBeforeLast('.')
            resolveAssetDurationSeconds(null, path.removePrefix("asset:///"), stem)
        }
        return MediaResource(
            id = id.toString(),
            name = cleanName,
            type = mediaType,
            uri = path,
            source = mediaSource,
            duration = fallbackSecs,
            theme = inferThemeLabel(cleanName, theme),
            stage = stage,
            isFavorite = isFavorite,
            subtitleUri = if (mediaType == MediaResource.Type.VIDEO) subtitlePath else null,
            lyricUri = if (mediaType == MediaResource.Type.AUDIO) subtitlePath else null
        )
    }

    fun MediaResource.toDatabaseEntity(): MediaResourceEntity {
        return MediaResourceEntity(
            id = id.toLongOrNull() ?: 0L,
            title = cleanDisplayTitle(name),
            type = type.name.lowercase(),
            path = uri,
            duration = duration,
            source = if (source == MediaResource.Source.ASSETS) "assets" else "raw",
            theme = inferThemeLabel(name, theme),
            stage = stage,
            isFavorite = isFavorite,
            subtitlePath = subtitleUri ?: lyricUri
        )
    }
}

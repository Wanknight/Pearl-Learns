package com.example.myapp.media.utils

import android.content.Context
import android.content.res.AssetManager
import android.util.Log
import com.example.myapp.model.MediaResource
import java.io.IOException

class AssetsMediaScanner(private val context: Context) {
    private val tag = "AssetsMediaScanner"

    private val stages = listOf("萌芽期", "联动期", "爆发期", "表达期")
    private val audioExtensions = listOf("mp3", "wav", "aac", "m4a")
    private val videoExtensions = listOf("mp4", "avi", "mkv", "mov")
    private val lyricExtensions = listOf("vtt", "lrc")
    private val subtitleExtensions = listOf("vtt")

    fun scan(): List<MediaResource> {
        val resources = mutableListOf<MediaResource>()
        val assetManager = context.assets

        stages.forEach { stage ->
            scanAssetsDirectory(assetManager, "audio/$stage", MediaResource.Type.AUDIO, stage, resources)
            scanAssetsDirectory(assetManager, "video/$stage", MediaResource.Type.VIDEO, stage, resources)
        }

        return resources
    }

    private fun scanAssetsDirectory(
        assetManager: AssetManager,
        assetPath: String,
        type: MediaResource.Type,
        stage: String,
        resources: MutableList<MediaResource>
    ) {
        try {
            val files = assetManager.list(assetPath)
            if (files.isNullOrEmpty()) {
                return
            }

            files.forEach { fileName ->
                val extension = fileName.substringAfterLast('.', "").lowercase()
                if (!isSupportedMediaFile(extension, type)) return@forEach

                val name = fileName.substringBeforeLast('.')
                val relativePath = "$assetPath/$fileName"
                val uri = "asset:///$relativePath"
                val cleanTitle = com.example.myapp.media.catalog.MediaCatalogNormalizer.cleanDisplayTitle(name)
                val durationSec = com.example.myapp.media.catalog.MediaCatalogNormalizer
                    .resolveAssetDurationSeconds(context, relativePath, name)

                val lyricUri = if (type == MediaResource.Type.AUDIO) {
                    findAssetSidecarUri(files, assetPath, name, lyricExtensions)
                } else {
                    null
                }

                val subtitleUri = if (type == MediaResource.Type.VIDEO) {
                    findAssetSidecarUri(files, assetPath, name, subtitleExtensions)
                } else {
                    null
                }

                resources.add(
                    MediaResource(
                        id = uri,
                        name = cleanTitle,
                        type = type,
                        uri = uri,
                        source = MediaResource.Source.ASSETS,
                        duration = durationSec,
                        theme = com.example.myapp.media.catalog.MediaCatalogNormalizer.inferThemeLabel(cleanTitle),
                        stage = stage,
                        subtitleUri = subtitleUri,
                        lyricUri = lyricUri
                    )
                )
            }
        } catch (e: IOException) {
            Log.e(tag, "扫描 assets 目录失败: $assetPath", e)
        }
    }

    private fun isSupportedMediaFile(extension: String, type: MediaResource.Type): Boolean {
        return when (type) {
            MediaResource.Type.AUDIO -> audioExtensions.contains(extension)
            MediaResource.Type.VIDEO -> videoExtensions.contains(extension)
        }
    }

    private fun findAssetSidecarUri(
        siblingFiles: Array<String>,
        assetDir: String,
        baseName: String,
        extensions: List<String>
    ): String? {
        val matchedFile = extensions.firstNotNullOfOrNull { ext ->
            siblingFiles.firstOrNull { it.equals("$baseName.$ext", ignoreCase = true) }
        } ?: return null
        return "asset:///$assetDir/$matchedFile"
    }
}

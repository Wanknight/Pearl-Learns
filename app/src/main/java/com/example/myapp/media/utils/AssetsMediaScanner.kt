package com.example.myapp.media.utils

import android.content.Context
import android.util.Log
import com.example.myapp.content.MediaAssetResolver
import com.example.myapp.model.MediaResource
import java.io.IOException

class AssetsMediaScanner(private val context: Context) {
    private val tag = "AssetsMediaScanner"
    private val resolver = MediaAssetResolver.getInstance(context)

    private val stages = listOf("萌芽期", "联动期", "爆发期", "表达期")
    private val audioExtensions = listOf("mp3", "wav", "aac", "m4a")
    private val videoExtensions = listOf("mp4", "avi", "mkv", "mov")
    private val lyricExtensions = listOf("vtt", "lrc")
    private val subtitleExtensions = listOf("vtt")

    fun scan(): List<MediaResource> {
        val resources = mutableListOf<MediaResource>()

        stages.forEach { stage ->
            scanMergedDirectory("audio/$stage", MediaResource.Type.AUDIO, stage, resources)
            scanMergedDirectory("video/$stage", MediaResource.Type.VIDEO, stage, resources)
        }

        return resources
    }

    private fun scanMergedDirectory(
        assetPath: String,
        type: MediaResource.Type,
        stage: String,
        resources: MutableList<MediaResource>
    ) {
        try {
            val files = resolver.listMergedFileNames(assetPath)
            if (files.isEmpty()) {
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
        siblingFiles: List<String>,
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

package com.example.myapp.media.utils

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.myapp.model.MediaResource
import java.io.File

class ExternalFilesMediaScanner(private val context: Context) {
    private val tag = "ExternalFilesMediaScanner"

    private val stageMapping = mapOf(
        "萌芽期" to "萌芽期",
        "联动期" to "联动期",
        "爆发期" to "爆发期",
        "表达期" to "表达期"
    )

    private val audioExtensions = listOf("mp3", "wav", "aac", "m4a")
    private val videoExtensions = listOf("mp4", "avi", "mkv", "mov")
    private val lyricExtensions = listOf("vtt", "lrc")
    private val subtitleExtensions = listOf("vtt")

    fun scan(): List<MediaResource> {
        val resources = mutableListOf<MediaResource>()
        scanAudio(resources)
        scanVideo(resources)
        return resources
    }

    private fun scanAudio(resources: MutableList<MediaResource>) {
        val audioDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (audioDir == null || !audioDir.exists()) return
        scanDirectory(audioDir, MediaResource.Type.AUDIO, resources)
    }

    private fun scanVideo(resources: MutableList<MediaResource>) {
        val videoDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (videoDir == null || !videoDir.exists()) return
        scanDirectory(videoDir, MediaResource.Type.VIDEO, resources)
    }

    private fun scanDirectory(dir: File, type: MediaResource.Type, resources: MutableList<MediaResource>) {
        val stageDirs = dir.listFiles { file -> file.isDirectory }.orEmpty()
        stageDirs.forEach { stageDir ->
            val stage = stageMapping[stageDir.name] ?: "未知"
            val mediaFiles = stageDir.listFiles { file ->
                file.isFile && isSupportedMediaFile(file.extension.lowercase(), type)
            }.orEmpty()
            mediaFiles.forEach { file ->
                createResource(file, type, stage)?.let(resources::add)
            }
        }
    }

    private fun isSupportedMediaFile(extension: String, type: MediaResource.Type): Boolean {
        return when (type) {
            MediaResource.Type.AUDIO -> audioExtensions.contains(extension)
            MediaResource.Type.VIDEO -> videoExtensions.contains(extension)
        }
    }

    private fun createResource(file: File, type: MediaResource.Type, stage: String): MediaResource? {
        return try {
            val name = file.nameWithoutExtension
            val uri = Uri.fromFile(file).toString()
            val duration = getMediaDurationSeconds(file.absolutePath)

            val lyricUri = if (type == MediaResource.Type.AUDIO) findFileSidecarUri(file, lyricExtensions) else null
            val subtitleUri = if (type == MediaResource.Type.VIDEO) findFileSidecarUri(file, subtitleExtensions) else null

            MediaResource(
                id = uri,
                name = name,
                type = type,
                uri = uri,
                source = MediaResource.Source.RAW,
                duration = duration,
                stage = stage,
                createTime = file.lastModified(),
                subtitleUri = subtitleUri,
                lyricUri = lyricUri
            )
        } catch (e: Exception) {
            Log.e(tag, "创建外部资源失败: ${file.absolutePath}", e)
            null
        }
    }

    private fun findFileSidecarUri(mediaFile: File, extensions: List<String>): String? {
        val parent = mediaFile.parentFile ?: return null
        val baseName = mediaFile.nameWithoutExtension
        val candidate = extensions
            .asSequence()
            .map { ext -> File(parent, "$baseName.$ext") }
            .firstOrNull { it.exists() && it.isFile }
            ?: return null
        return Uri.fromFile(candidate).toString()
    }

    private fun getMediaDurationSeconds(filePath: String): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0L
            (durationMs / 1000).toInt()
        } catch (e: Exception) {
            0
        } finally {
            retriever.release()
        }
    }
}

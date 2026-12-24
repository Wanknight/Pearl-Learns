package com.example.myapp.validation

import android.content.Context
import com.example.myapp.tpr.config.TprClipMediaType
import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprManifestLoader
import com.example.myapp.tpr.config.TprWeekManifest

enum class ValidationSeverity {
    ERROR,
    WARNING
}

data class ValidationIssue(
    val severity: ValidationSeverity,
    val message: String,
    val stageId: String? = null,
    val weekNo: Int? = null,
    val dayNo: Int? = null,
    val commandKey: String? = null
)

class TprResourceValidator(
    private val context: Context
) {
    private val loader = TprManifestLoader(context)

    fun validateStage1Week(weekNo: Int): List<ValidationIssue> {
        val manifest = try {
            loader.loadStage1WeekManifest(weekNo)
        } catch (e: Exception) {
            return listOf(
                ValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    message = "无法读取 manifest：${e.message}",
                    stageId = "S1",
                    weekNo = weekNo
                )
            )
        }

        return validateWeekManifest(
            manifest = manifest,
            assetExists = { assetPath -> assetExists(assetPath) }
        )
    }

    private fun assetExists(assetPath: String): Boolean {
        val relative = normalizeAssetRelativePath(assetPath)
        return try {
            context.assets.open(relative).use { true }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun validateWeekManifest(
            manifest: TprWeekManifest,
            assetExists: (String) -> Boolean
        ): List<ValidationIssue> {
            val issues = ArrayList<ValidationIssue>()

            if (manifest.clips.isEmpty()) {
                issues.add(
                    ValidationIssue(
                        severity = ValidationSeverity.ERROR,
                        message = "manifest 中 clips 为空",
                        stageId = manifest.stageId,
                        weekNo = manifest.weekNo
                    )
                )
                return issues
            }

            for (clip in manifest.clips) {
                issues.addAll(validateClip(clip, assetExists))
            }

            return issues
        }

        private fun validateClip(clip: TprClipSpec, assetExists: (String) -> Boolean): List<ValidationIssue> {
            val issues = ArrayList<ValidationIssue>()

            if (clip.dayNo !in 1..14) {
                issues.add(issue(ValidationSeverity.ERROR, "dayNo 不合法：${clip.dayNo}", clip))
            }

            if (clip.commandKey.isBlank()) {
                issues.add(issue(ValidationSeverity.ERROR, "commandKey 为空", clip))
            }

            if (clip.masterAssetPath.isBlank()) {
                issues.add(issue(ValidationSeverity.ERROR, "masterAssetPath 为空", clip))
            } else if (!assetExists(clip.masterAssetPath)) {
                issues.add(issue(ValidationSeverity.ERROR, "master 资源不存在：${clip.masterAssetPath}", clip))
            }

            if (clip.outputAssetPath.isBlank()) {
                issues.add(issue(ValidationSeverity.ERROR, "outputAssetPath 为空", clip))
            } else if (!assetExists(clip.outputAssetPath)) {
                issues.add(issue(ValidationSeverity.ERROR, "clip 资源不存在：${clip.outputAssetPath}", clip))
            }

            if (clip.startMs >= 0 && clip.endMs >= 0 && clip.startMs >= clip.endMs) {
                issues.add(issue(ValidationSeverity.ERROR, "切片时间段不合法：startMs=${clip.startMs}, endMs=${clip.endMs}", clip))
            }

            val vttPath = clip.trace?.vttPath?.takeIf { it.isNotBlank() } ?: guessVttPath(clip.masterAssetPath)
            if (vttPath != null && !assetExists(vttPath)) {
                issues.add(issue(ValidationSeverity.WARNING, "VTT 不存在：$vttPath", clip))
            }

            if (clip.media == TprClipMediaType.VIDEO && clip.dayNo > 4) {
                issues.add(issue(ValidationSeverity.ERROR, "Day5 及以后不应出现视频 clip", clip))
            }

            return issues
        }

        private fun issue(severity: ValidationSeverity, message: String, clip: TprClipSpec): ValidationIssue {
            return ValidationIssue(
                severity = severity,
                message = message,
                stageId = clip.stageId,
                weekNo = clip.weekNo,
                dayNo = clip.dayNo,
                commandKey = clip.commandKey
            )
        }

        private fun guessVttPath(masterAssetPath: String): String? {
            val normalized = normalizeAssetRelativePath(masterAssetPath)
            return when {
                normalized.endsWith(".mp3", ignoreCase = true) -> normalized.dropLast(4) + ".vtt"
                normalized.endsWith(".mp4", ignoreCase = true) -> normalized.dropLast(4) + ".vtt"
                else -> null
            }
        }

        fun normalizeAssetRelativePath(path: String): String {
            val normalized = path.replace('\\', '/').trim()
            return normalized
                .removePrefix("asset:///")
                .removePrefix("app/src/main/assets/")
                .trimStart('/')
        }
    }
}

package com.example.myapp.coursepackage

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.myapp.database.AppDatabase
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.DailyPlanMedia
import com.example.myapp.database.MediaResourceEntity
import com.example.myapp.database.MediaSegment
import com.example.myapp.database.StageEntity
import com.example.myapp.database.SubjectEntity
import com.example.myapp.database.WeekPlan
import com.example.myapp.tpr.lesson.LessonModality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

data class CourseImportResult(
    val packageId: String,
    val subjectName: String,
    val importedWeeks: Int,
    val importedDays: Int
)

/**
 * 课程包导入器
 * 解压 ZIP 课程包并按标准协议写入多学科路线数据库
 */
class CoursePackageImporter(
    private val context: Context,
    private val database: AppDatabase
) {
    companion object {
        private val SAFE_PACKAGE_ID = Regex("^[a-zA-Z0-9_\\-]{1,64}$")
        private const val MAX_ZIP_ENTRIES = 500
        private const val MAX_UNZIPPED_BYTES = 350L * 1024L * 1024L
        private const val MAX_MANIFEST_BYTES = 2L * 1024L * 1024L
    }

    suspend fun importZip(zipUri: Uri): CourseImportResult = withContext(Dispatchers.IO) {
        val tempRoot = File(context.filesDir, "course_packages/tmp_${System.currentTimeMillis()}")
        tempRoot.mkdirs()

        try {
            var entryCount = 0
            var totalWritten = 0L
            context.contentResolver.openInputStream(zipUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    val canonicalRoot = tempRoot.canonicalPath
                    val buffer = ByteArray(16 * 1024)
                    while (entry != null) {
                        entryCount++
                        if (entryCount > MAX_ZIP_ENTRIES) {
                            error("课程包文件数量超出安全上限 ($MAX_ZIP_ENTRIES)")
                        }
                        val outFile = File(tempRoot, entry.name)
                        if (!outFile.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                            throw SecurityException("非法压缩包路径: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            outFile.outputStream().use { out ->
                                var read = zis.read(buffer)
                                while (read >= 0) {
                                    totalWritten += read
                                    if (totalWritten > MAX_UNZIPPED_BYTES) {
                                        error("课程包解压体积超出安全上限")
                                    }
                                    out.write(buffer, 0, read)
                                    read = zis.read(buffer)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("无法读取所选课程包文件")

            val manifestFile = File(tempRoot, "course_package.json")
            if (!manifestFile.exists() || manifestFile.length() > MAX_MANIFEST_BYTES) {
                error("课程包缺少有效的 course_package.json")
            }

            val spec = CoursePackageParser.parse(manifestFile.readText(Charsets.UTF_8))
            require(SAFE_PACKAGE_ID.matches(spec.packageId)) {
                "非法课程包标识: ${spec.packageId}"
            }
            val targetDir = File(context.filesDir, "course_packages/${spec.packageId}")
            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!tempRoot.renameTo(targetDir)) {
                tempRoot.copyRecursively(targetDir, overwrite = true)
                tempRoot.deleteRecursively()
            }

            importSpec(spec, targetDir)
        } catch (t: Throwable) {
            tempRoot.deleteRecursively()
            throw t
        }
    }

    suspend fun importSpec(spec: CoursePackageSpec, packageRootDir: File? = null): CourseImportResult {
        var totalDays = 0
        database.withTransaction {
            database.subjectDao().insert(
                SubjectEntity(
                    subjectId = spec.subjectId,
                    name = spec.subjectName,
                    description = "导入课程包: ${spec.packageId}",
                    iconKey = spec.subjectId,
                    isEnabled = true
                )
            )
            database.stageDao().insert(
                StageEntity(
                    stageId = spec.stageId,
                    subjectId = spec.subjectId,
                    name = spec.stageName,
                    order = 1,
                    strategyType = spec.strategyType,
                    ageRangeMinMonths = null,
                    ageRangeMaxMonths = null,
                    entryCriteria = null
                )
            )

            spec.weeks.forEachIndexed { index, week ->
                val existingWeek = database.weekPlanDao().getBySubjectAndWeekNumber(spec.subjectId, week.weekNumber)
                val weekPlanId = existingWeek?.id ?: database.weekPlanDao().insert(
                    WeekPlan(
                        subjectId = spec.subjectId,
                        stageId = spec.stageId,
                        weekNumber = week.weekNumber,
                        title = week.title,
                        coreGoal = week.coreGoal,
                        coreVocabulary = week.coreVocabulary,
                        coreSong = week.coreSong,
                        isLocked = index != 0
                    )
                )

                week.days.forEach { day ->
                    totalDays++
                    val dailyPlanId = database.dailyPlanDao().insert(
                        DailyPlan(
                            weekPlanId = weekPlanId,
                            dayNumber = day.dayNumber,
                            content = day.description.ifBlank { day.title.ifBlank { "第${day.dayNumber}天" } },
                            isKeyDay = day.dayNumber <= 3,
                            canSkip = day.dayNumber > 3
                        )
                    )

                    day.steps.forEachIndexed { order, step ->
                        val resolvedUri = resolvePackageMediaUri(step.mediaPath, packageRootDir)
                        if (resolvedUri != null) {
                            val existingMedia = database.mediaResourceDao().getByPath(resolvedUri)
                            val mediaId = existingMedia?.id ?: database.mediaResourceDao().insert(
                                MediaResourceEntity(
                                    title = step.title,
                                    type = if (step.modality == LessonModality.VIDEO_CLIP) "video" else "audio",
                                    path = resolvedUri,
                                    duration = if (step.endMs > step.startMs && step.endMs < Long.MAX_VALUE) {
                                        ((step.endMs - step.startMs) / 1000L).toInt()
                                    } else {
                                        0
                                    },
                                    source = spec.packageId,
                                    theme = spec.subjectName,
                                    stage = spec.stageName
                                )
                            )
                            val segmentId = database.mediaSegmentDao().insert(
                                MediaSegment(
                                    mediaResourceId = mediaId,
                                    startTime = step.startMs.coerceAtLeast(0L),
                                    endTime = step.endMs,
                                    title = step.title,
                                    orderIndex = order
                                )
                            )
                            database.dailyPlanMediaDao().insert(
                                DailyPlanMedia(
                                    dailyPlanId = dailyPlanId,
                                    mediaSegmentId = segmentId,
                                    playOrder = order,
                                    commandKey = step.commandKey,
                                    stepType = step.stepType.name,
                                    modality = step.modality.name,
                                    payloadJson = step.payloadJson
                                )
                            )
                        }
                    }
                }
            }
        }
        return CourseImportResult(
            packageId = spec.packageId,
            subjectName = spec.subjectName,
            importedWeeks = spec.weeks.size,
            importedDays = totalDays
        )
    }

    private fun resolvePackageMediaUri(mediaPath: String?, packageRootDir: File?): String? {
        if (mediaPath.isNullOrBlank()) return null
        if (mediaPath.startsWith("asset://", ignoreCase = true) ||
            mediaPath.startsWith("file://", ignoreCase = true)
        ) {
            return mediaPath
        }
        return if (packageRootDir != null) {
            Uri.fromFile(File(packageRootDir, mediaPath.trimStart('/'))).toString()
        } else {
            "asset:///${mediaPath.trimStart('/')}"
        }
    }
}

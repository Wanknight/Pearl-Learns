package com.example.myapp.curriculum

import android.content.Context
import com.example.myapp.database.AppDatabase
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.WeekPlan
import com.example.myapp.media.catalog.MediaCatalogNormalizer
import com.example.myapp.runtime.CourseScene
import com.example.myapp.runtime.CourseSceneType
import com.example.myapp.runtime.SceneItem
import com.example.myapp.runtime.TprCourseSceneAdapter
import com.example.myapp.tpr.config.TprManifestLoader
import com.example.myapp.tpr.lesson.TprLessonOrchestrator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface SubjectCourseProvider {
    fun supports(subjectId: String): Boolean
    suspend fun resolveScenes(weekPlan: WeekPlan, dailyPlan: DailyPlan): List<CourseScene>
}

class TprSubjectCourseProvider(
    context: Context
) : SubjectCourseProvider {
    private val appContext = context.applicationContext

    override fun supports(subjectId: String): Boolean =
        subjectId.isBlank() || subjectId.equals("english_tpr", ignoreCase = true)

    override suspend fun resolveScenes(weekPlan: WeekPlan, dailyPlan: DailyPlan): List<CourseScene> =
        withContext(Dispatchers.IO) {
            val vocab = weekPlan.coreVocabulary
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val orchestrator = TprLessonOrchestrator(TprManifestLoader(appContext))
            val plan = orchestrator.buildLesson(
                stageId = weekPlan.stageId,
                weekNo = weekPlan.weekNumber,
                dayNo = dailyPlan.dayNumber,
                coreVocabulary = vocab
            ).copy(
                coreSong = MediaCatalogNormalizer.cleanDisplayTitle(weekPlan.coreSong)
            )
            TprCourseSceneAdapter.fromTprLessonPlan(plan)
        }
}

class ImportedDatabaseCourseProvider(
    private val database: AppDatabase
) : SubjectCourseProvider {
    override fun supports(subjectId: String): Boolean = true

    override suspend fun resolveScenes(weekPlan: WeekPlan, dailyPlan: DailyPlan): List<CourseScene> =
        withContext(Dispatchers.IO) {
            val mediaLinks = database.dailyPlanMediaDao().getAllByDailyPlanId(dailyPlan.id)
            if (mediaLinks.isEmpty()) {
                return@withContext listOf(
                    CourseScene(
                        sceneId = "pkg_warmup_${weekPlan.id}_${dailyPlan.id}",
                        type = CourseSceneType.WARMUP,
                        title = weekPlan.title,
                        subtitle = dailyPlan.content
                    )
                )
            }

            val scenes = mutableListOf<CourseScene>()
            scenes += CourseScene(
                sceneId = "pkg_warmup_${weekPlan.id}_${dailyPlan.id}",
                type = CourseSceneType.WARMUP,
                title = weekPlan.title,
                subtitle = dailyPlan.content.ifBlank { weekPlan.coreGoal }
            )

            mediaLinks.groupBy { link -> mapStepToSceneType(link.stepType, link.modality) }
                .entries
                .forEachIndexed { groupIdx, (sceneType, links) ->
                    val items = links.mapIndexedNotNull { idx, link ->
                        val segment = database.mediaSegmentDao().getById(link.mediaSegmentId) ?: return@mapIndexedNotNull null
                        val resource = database.mediaResourceDao().getById(segment.mediaResourceId)
                        val isVideo = resource?.type?.equals("video", ignoreCase = true) == true
                        SceneItem(
                            itemId = "pkg_${dailyPlan.id}_${link.id}_$idx",
                            commandKey = link.commandKey.ifBlank { "step_$idx" },
                            title = MediaCatalogNormalizer.cleanDisplayTitle(segment.title.orEmpty().ifBlank { "互动片段 ${idx + 1}" }),
                            subtitleCn = dailyPlan.content,
                            audioUri = if (!isVideo) resource?.path else null,
                            audioStartMs = if (!isVideo) segment.startTime else 0L,
                            audioEndMs = if (!isVideo && segment.endTime > segment.startTime) segment.endTime else Long.MAX_VALUE,
                            videoUri = if (isVideo) resource?.path else null,
                            videoStartMs = if (isVideo) segment.startTime else 0L,
                            videoEndMs = if (isVideo && segment.endTime > segment.startTime) segment.endTime else Long.MAX_VALUE,
                            vttUri = resource?.subtitlePath,
                            payloadJson = link.payloadJson
                        )
                    }
                    if (items.isNotEmpty()) {
                        scenes += CourseScene(
                            sceneId = "pkg_scene_${dailyPlan.id}_$groupIdx",
                            type = sceneType,
                            title = sceneTitleForType(sceneType, weekPlan.title),
                            subtitle = dailyPlan.content,
                            allowVideo = items.any { it.videoUri != null },
                            items = items
                        )
                    }
                }

            scenes
        }

    private fun mapStepToSceneType(stepType: String, modality: String): CourseSceneType {
        val normalizedStep = stepType.uppercase()
        val normalizedModality = modality.uppercase()
        return when {
            "QUIZ" in normalizedStep || "QUIZ" in normalizedModality -> CourseSceneType.INTERACTIVE_QUIZ
            "FOCUS" in normalizedStep || "TIMER" in normalizedModality -> CourseSceneType.FOCUS_TIMER
            "HTML" in normalizedModality || "SANDBOX" in normalizedStep -> CourseSceneType.SANDBOX_HTML
            "SLIDE" in normalizedModality || "PICTURE" in normalizedStep -> CourseSceneType.PICTURE_SLIDE
            "PRACTICE" in normalizedStep -> CourseSceneType.TPR_PRACTICE
            else -> CourseSceneType.TPR_TEACHING
        }
    }

    private fun sceneTitleForType(type: CourseSceneType, fallback: String): String = when (type) {
        CourseSceneType.TPR_TEACHING -> "互动跟学"
        CourseSceneType.TPR_PRACTICE -> "听音小挑战"
        CourseSceneType.INTERACTIVE_QUIZ -> "趣味问答"
        CourseSceneType.PICTURE_SLIDE -> "绘本浏览"
        CourseSceneType.FOCUS_TIMER -> "专注小挑战"
        CourseSceneType.SANDBOX_HTML -> "互动教具"
        else -> fallback
    }
}

class UnifiedCourseSessionResolver(
    private val tprProvider: TprSubjectCourseProvider,
    private val importedProvider: ImportedDatabaseCourseProvider
) {
    private val customProviders = mutableListOf<SubjectCourseProvider>()

    fun registerProvider(provider: SubjectCourseProvider) {
        customProviders.add(0, provider)
    }

    suspend fun resolveSessionScenes(weekPlan: WeekPlan, dailyPlan: DailyPlan): List<CourseScene> {
        val matchedCustom = customProviders.firstOrNull { it.supports(weekPlan.subjectId) }
        if (matchedCustom != null) {
            return matchedCustom.resolveScenes(weekPlan, dailyPlan)
        }
        return if (tprProvider.supports(weekPlan.subjectId)) {
            tprProvider.resolveScenes(weekPlan, dailyPlan)
        } else {
            importedProvider.resolveScenes(weekPlan, dailyPlan)
        }
    }
}

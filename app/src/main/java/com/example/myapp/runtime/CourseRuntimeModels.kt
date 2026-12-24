package com.example.myapp.runtime

import com.example.myapp.tpr.lesson.LessonSegmentType
import com.example.myapp.tpr.lesson.TprLessonPlan
import com.example.myapp.tpr.mapping.TprClipMapping

/**
 * 通用课堂场景类型（同时覆盖英语 TPR、OpenMAIC 导出课件及未来语文/数学/逻辑/专注力学科）
 */
enum class CourseSceneType {
    WARMUP,            // 开场仪式
    FULL_SONG_LISTEN,  // 整曲磨耳朵（先听全曲再精练片段）
    TPR_TEACHING,      // TPR 多词跟做教学（音视频 + 绘本卡片 + 片段循环）
    TPR_PRACTICE,      // TPR 纯音频指令互动练习
    CLOSURE,           // 收尾仪式
    PICTURE_SLIDE,     // 绘本/课件图文页（映射 OpenMAIC slide）
    INTERACTIVE_QUIZ,  // 低龄语音点选问答（映射 OpenMAIC quiz）
    FOCUS_TIMER,       // 专注力可视化计时任务
    SANDBOX_HTML       // 离线受控 HTML 互动教具（映射 OpenMAIC interactive）
}

data class SceneItem(
    val itemId: String,
    val commandKey: String,
    val title: String,
    val subtitleCn: String = "",
    val parentHint: String = "",
    val audioUri: String? = null,
    val audioStartMs: Long = 0L,
    val audioEndMs: Long = Long.MAX_VALUE,
    val videoUri: String? = null,
    val videoStartMs: Long = 0L,
    val videoEndMs: Long = Long.MAX_VALUE,
    val vttUri: String? = null,
    val lyricLine: String = "",
    val challengeAudioUri: String? = null,
    val challengeStartMs: Long = 0L,
    val challengeEndMs: Long = Long.MAX_VALUE,
    val timelineHighlights: Map<String, List<Pair<Long, Long>>> = emptyMap(),
    val payloadJson: String? = null
)

data class CourseScene(
    val sceneId: String,
    val type: CourseSceneType,
    val title: String,
    val subtitle: String = "",
    val targetDurationMs: Long = 30_000L,
    val allowVideo: Boolean = false,
    val items: List<SceneItem> = emptyList()
)

data class CourseSessionState(
    val subjectId: String = "english_tpr",
    val stageId: String = "S1",
    val weekNumber: Int = 1,
    val dayNumber: Int = 1,
    val scenes: List<CourseScene> = emptyList(),
    val currentSceneIndex: Int = 0,
    val currentItemIndex: Int = 0,
    val starsEarned: Int = 0,
    val completedItemIds: Set<String> = emptySet(),
    val isFinished: Boolean = false
) {
    val currentScene: CourseScene?
        get() = scenes.getOrNull(currentSceneIndex)

    val currentItem: SceneItem?
        get() = currentScene?.items?.getOrNull(currentItemIndex)

    val totalScenes: Int
        get() = scenes.size

    val hasNextItemInScene: Boolean
        get() {
            val count = currentScene?.items?.size ?: 0
            return count > 0 && currentItemIndex < count - 1
        }

    val hasPreviousItemInScene: Boolean
        get() = currentItemIndex > 0

    val hasNextScene: Boolean
        get() = currentSceneIndex < scenes.lastIndex
}

/**
 * 通用多学科日课模板策略接口：
 * 将“第几天如何组合课堂场景”与具体学科数据解耦，便于未来语文/数学/专注力/OpenMAIC 课件复用。
 */
interface DayTemplateStrategy {
    fun buildScenes(plan: TprLessonPlan, context: DaySceneComponents): List<CourseScene>
}

data class DaySceneComponents(
    val fullSongScene: CourseScene?,
    val warmupScene: CourseScene,
    val teachingScene: CourseScene,
    val practiceScene: CourseScene,
    val shuffledPracticeScene: CourseScene,
    val closureScene: CourseScene
)

/**
 * 2.5~3 岁 TPR 10 天标准单元策略：
 * - Day 1~3：每次聚焦 2 词精练（可看视频）→ 小挑战 → 尾声整曲磨耳朵
 * - Day 4：先听整曲建立韵律 → 全词顺听跟做（1轮，防疲劳）
 * - Day 5：整曲双语初合练 → 自由补练（脱视频）
 * - Day 6：整曲纯音频热身 → 纯音频顺序快反
 * - Day 7：打乱词序抽卡快反 + 亲子生活迁移任务
 * - Day 8：整曲双语跟跳哼唱 → 精选3词快反巩固
 * - Day 9：亲子趣味挑战（支持加速版切换 / 家长故意做错让宝宝纠正）
 * - Day 10：整曲毕业秀（支持加速版切换）→ 毕业徽章收尾
 * - 复习周：轻量化随机听音快反闯关
 */
object Tpr10DayTemplateStrategy : DayTemplateStrategy {
    override fun buildScenes(plan: TprLessonPlan, context: DaySceneComponents): List<CourseScene> {
        val day = plan.dayNo.coerceIn(1, 10)
        if (plan.isReviewUnit) {
            val reviewPractice = if (day <= 3) {
                context.practiceScene.copy(
                    title = "音频顺序快反",
                    subtitle = "听声音立刻做动作，家长点亮小星星"
                )
            } else {
                context.shuffledPracticeScene.copy(
                    title = "随机听音闯关 · 第${day}天",
                    subtitle = if (day == 7) {
                        "亲子角色反转：家长故意做错，让宝宝当小老师纠正！"
                    } else {
                        "跨曲随机抽卡快反，看看宝宝能拿几颗星！"
                    }
                )
            }
            return listOf(reviewPractice, context.closureScene)
        }

        val fullSong = context.fullSongScene
        return when (day) {
            1, 2, 3 -> buildList {
                add(context.teachingScene.copy(
                    title = "新词拆解精练 · 第${day}天",
                    subtitle = "单句循环跟做，可按住下方按钮看动作示范"
                ))
                add(context.practiceScene.copy(
                    title = "今日动作小挑战",
                    subtitle = "听到指令做出动作，家长轻点给宝宝发星星"
                ))
                if (fullSong != null) {
                    add(fullSong.copy(
                        title = "尾声 · 听一遍整曲",
                        subtitle = "带着刚学会的动作听听整首歌，感受旋律（可随时结束）"
                    ))
                }
                add(context.closureScene)
            }
            4 -> buildList {
                add(fullSong?.copy(
                    title = "先听整曲磨耳朵",
                    subtitle = "第一次完整听全曲，跟着双语歌词和亮起的动作词摇摆"
                ) ?: context.warmupScene)
                add(context.teachingScene.copy(
                    title = "全词顺序串联",
                    subtitle = "按歌曲顺序完整过一遍全部动作，需要时按住看示范"
                ))
                add(context.closureScene)
            }
            5 -> buildList {
                add(fullSong?.copy(
                    title = "整曲双语初合练",
                    subtitle = "跟着整首歌曲一起做动作，留意亮起的动作提示"
                ) ?: context.warmupScene)
                add(context.teachingScene.copy(
                    title = "生疏动作自由补练",
                    subtitle = "左右切换挑 1~2 个不熟的词循环巩固，练好直接进入收尾",
                    allowVideo = false
                ))
                add(context.closureScene)
            }
            6 -> buildList {
                add(fullSong?.copy(
                    title = "纯音频整曲热身",
                    subtitle = "脱离视频，用耳朵听节奏活动身体"
                ) ?: context.warmupScene)
                add(context.practiceScene.copy(
                    title = "纯音频顺序快反",
                    subtitle = "听声音立刻做动作，家长发星星鼓励"
                ))
                add(context.closureScene)
            }
            7 -> listOf(
                context.shuffledPracticeScene.copy(
                    title = "打乱词序大挑战",
                    subtitle = plan.lifeSceneTip.ifBlank { "词序已随机打乱！听指令快反，并在生活场景里玩起来" }
                ),
                context.closureScene
            )
            8 -> buildList {
                add(fullSong?.copy(
                    title = "整曲跟跳与哼唱",
                    subtitle = "边跳边鼓励宝宝跟着双语歌词哼唱高频关键词"
                ) ?: context.warmupScene)
                val top3 = context.shuffledPracticeScene.items.take(3)
                if (top3.isNotEmpty()) {
                    add(context.shuffledPracticeScene.copy(
                        title = "精选 3 词快反巩固",
                        subtitle = "快速巩固 3 个高频动作，轻松拿星星",
                        items = top3
                    ))
                }
                add(context.closureScene)
            }
            9 -> buildList {
                add(fullSong?.copy(
                    title = "亲子趣味挑战",
                    subtitle = if (plan.challengeSongClip != null) {
                        "可点击下方切换「加速版挑战」，或家长故意做错让宝宝当小老师纠正！"
                    } else {
                        "趣味玩法：家长故意做错一个动作，让宝宝当小老师来纠正你！"
                    }
                ) ?: context.shuffledPracticeScene)
                add(context.closureScene)
            }
            else -> buildList {
                add(fullSong?.copy(
                    title = "整曲毕业秀 🎉",
                    subtitle = "跟着完整歌曲展示全部动作，准备领取本单元毕业徽章！"
                ) ?: context.practiceScene)
                add(context.closureScene.copy(
                    title = "单元毕业啦！",
                    subtitle = "10 天坚持太棒了！和小珍珠击掌领毕业星星吧"
                ))
            }
        }
    }
}

/**
 * 将 TprLessonPlan 适配为通用的 CourseScene 序列
 * 完整尊重 TprLessonPlan.isReviewUnit、vocabItems（中英/提示/时间戳）以及 10 天差异化模板策略
 */
object TprCourseSceneAdapter {
    private fun normalizeMediaUri(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("file://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return TprClipMapping.normalizeToAssetUri(trimmed)
    }

    private fun resolveVttUri(vttPath: String?, audioUri: String?): String? {
        val raw = vttPath?.takeIf { it.isNotBlank() }
        if (raw != null) return normalizeMediaUri(raw)
        val audio = audioUri?.takeIf { it.isNotBlank() } ?: return null
        return when {
            audio.endsWith(".mp3", ignoreCase = true) -> audio.dropLast(4) + ".vtt"
            audio.endsWith(".mp4", ignoreCase = true) -> audio.dropLast(4) + ".vtt"
            else -> null
        }
    }

    fun fromTprLessonPlan(
        plan: TprLessonPlan,
        strategy: DayTemplateStrategy = Tpr10DayTemplateStrategy
    ): List<CourseScene> {
        val isReviewWeek = plan.isReviewUnit
        val teachingSegment = plan.segments.firstOrNull { it.type == LessonSegmentType.TEACHING }
        val practiceSegment = plan.segments.firstOrNull { it.type == LessonSegmentType.PRACTICE }
        val vocabByKey = plan.vocabItems.associateBy { it.commandKey.trim().lowercase() }

        val teachingItems = plan.commandKeys.mapIndexed { idx, key ->
            val audioClip = teachingSegment?.audioClips?.firstOrNull { it.commandKey == key }
                ?: teachingSegment?.audioClips?.getOrNull(idx)
                ?: teachingSegment?.audioClips?.firstOrNull()
            val videoClip = if (!isReviewWeek && plan.dayNo <= 4) {
                teachingSegment?.videoClips?.firstOrNull { it.commandKey == key }
                    ?: teachingSegment?.videoClips?.getOrNull(idx)
                    ?: teachingSegment?.videoClips?.firstOrNull()
            } else {
                null
            }
            val unitVocab = vocabByKey[key.trim().lowercase()]
            val fallbackMeta = TprIllustrationResolver.resolveMeta(key)
            val audioUri = audioClip?.let { normalizeMediaUri(it.outputAssetPath) }
            SceneItem(
                itemId = "teach_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}_${key}_$idx",
                commandKey = key,
                title = unitVocab?.displayEn?.takeIf { it.isNotBlank() } ?: fallbackMeta.englishDisplay,
                subtitleCn = unitVocab?.displayZh?.takeIf { it.isNotBlank() } ?: fallbackMeta.chineseLabel,
                parentHint = unitVocab?.gestureHint?.takeIf { it.isNotBlank() } ?: fallbackMeta.parentTip,
                audioUri = audioUri,
                audioStartMs = audioClip?.startMs?.coerceAtLeast(0L) ?: 0L,
                audioEndMs = audioClip?.endMs?.takeIf { it > 0L } ?: Long.MAX_VALUE,
                videoUri = videoClip?.let { normalizeMediaUri(it.outputAssetPath) },
                videoStartMs = videoClip?.startMs?.coerceAtLeast(0L) ?: 0L,
                videoEndMs = videoClip?.endMs?.takeIf { it > 0L } ?: Long.MAX_VALUE,
                vttUri = resolveVttUri(audioClip?.trace?.vttPath, audioUri),
                lyricLine = unitVocab?.lyricLine?.takeIf { it.isNotBlank() }
                    ?: audioClip?.trace?.lyricLine.orEmpty()
            )
        }

        val practiceItems = plan.commandKeys.mapIndexed { idx, key ->
            val audioClip = practiceSegment?.audioClips?.firstOrNull { it.commandKey == key }
                ?: practiceSegment?.audioClips?.getOrNull(idx)
                ?: practiceSegment?.audioClips?.firstOrNull()
            val unitVocab = vocabByKey[key.trim().lowercase()]
            val fallbackMeta = TprIllustrationResolver.resolveMeta(key)
            val audioUri = audioClip?.let { normalizeMediaUri(it.outputAssetPath) }
            SceneItem(
                itemId = "prac_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}_${key}_$idx",
                commandKey = key,
                title = unitVocab?.displayEn?.takeIf { it.isNotBlank() } ?: fallbackMeta.englishDisplay,
                subtitleCn = unitVocab?.displayZh?.takeIf { it.isNotBlank() } ?: fallbackMeta.chineseLabel,
                parentHint = unitVocab?.gestureHint?.takeIf { it.isNotBlank() } ?: fallbackMeta.parentTip,
                audioUri = audioUri,
                audioStartMs = audioClip?.startMs?.coerceAtLeast(0L) ?: 0L,
                audioEndMs = audioClip?.endMs?.takeIf { it > 0L } ?: Long.MAX_VALUE,
                vttUri = resolveVttUri(audioClip?.trace?.vttPath, audioUri),
                lyricLine = unitVocab?.lyricLine?.takeIf { it.isNotBlank() }
                    ?: audioClip?.trace?.lyricLine.orEmpty()
            )
        }

        val shuffledPracticeItems = practiceItems.shuffled(
            kotlin.random.Random(plan.weekNo * 100 + plan.dayNo)
        )

        val allowTeachingVideo = !isReviewWeek && teachingItems.any { it.videoUri != null }

        val timelineHighlights: Map<String, List<Pair<Long, Long>>> = plan.vocabItems.associate { v ->
            val windows = if (v.songTimelineWindows.isNotEmpty()) {
                v.songTimelineWindows.map { it.startMs to it.endMs }
            } else {
                listOf(v.clipStartMs to v.clipEndMs)
            }
            v.commandKey to windows
        }

        val fullSongClip = plan.fullSongClip
        val challengeClip = plan.challengeSongClip
        val fullSongScene = if (fullSongClip != null) {
            val fullSongAudioUri = normalizeMediaUri(fullSongClip.outputAssetPath)
            CourseScene(
                sceneId = "fullsong_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
                type = CourseSceneType.FULL_SONG_LISTEN,
                title = "先听整曲磨耳朵",
                subtitle = plan.coreSong.ifBlank { "先完整听一遍歌曲，感受整体节奏" },
                targetDurationMs = 120_000L,
                items = listOf(
                    SceneItem(
                        itemId = "fullsong_item_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
                        commandKey = plan.commandKeys.joinToString(","),
                        title = plan.coreSong.ifBlank { plan.unitTitle.ifBlank { "今日主题歌谣" } },
                        subtitleCn = "跟着双语歌词和亮起的动作词一起动起来",
                        parentHint = plan.lifeSceneTip,
                        audioUri = fullSongAudioUri,
                        audioStartMs = fullSongClip.startMs.coerceAtLeast(0L),
                        audioEndMs = fullSongClip.endMs.takeIf { it > 0L } ?: Long.MAX_VALUE,
                        vttUri = resolveVttUri(fullSongClip.trace?.vttPath, fullSongAudioUri),
                        challengeAudioUri = challengeClip?.let { normalizeMediaUri(it.outputAssetPath) },
                        challengeStartMs = challengeClip?.startMs?.coerceAtLeast(0L) ?: 0L,
                        challengeEndMs = challengeClip?.endMs?.takeIf { it > 0L } ?: Long.MAX_VALUE,
                        timelineHighlights = timelineHighlights
                    )
                )
            )
        } else {
            null
        }

        val warmupScene = CourseScene(
            sceneId = "warmup_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
            type = CourseSceneType.WARMUP,
            title = plan.unitTitle.ifBlank { "热身准备" },
            subtitle = plan.lifeSceneTip.ifBlank { "和小珍珠一起打个招呼，放松小手小脚" },
            targetDurationMs = 15_000L
        )

        val teachingScene = CourseScene(
            sceneId = "teach_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
            type = CourseSceneType.TPR_TEACHING,
            title = if (isReviewWeek) "音频复习" else "跟做学习",
            subtitle = if (isReviewWeek) "复习周纯音频跟做，听声音做动作" else "边听边做，慢慢模仿就可以",
            targetDurationMs = 120_000L,
            allowVideo = allowTeachingVideo,
            items = teachingItems
        )

        val practiceScene = CourseScene(
            sceneId = "practice_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
            type = CourseSceneType.TPR_PRACTICE,
            title = if (plan.isFullSongDay) "整曲律动挑战" else "听音小挑战",
            subtitle = "听到指令做出动作，家长轻点给宝宝发星星",
            targetDurationMs = 90_000L,
            allowVideo = false,
            items = practiceItems
        )

        val shuffledPracticeScene = practiceScene.copy(
            sceneId = "practice_shuffle_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
            items = shuffledPracticeItems
        )

        val closureScene = CourseScene(
            sceneId = "closure_${plan.stageId}_w${plan.weekNo}_d${plan.dayNo}",
            type = CourseSceneType.CLOSURE,
            title = "今日完成",
            subtitle = "太棒了！和小珍珠击掌收尾吧",
            targetDurationMs = 15_000L
        )

        return strategy.buildScenes(
            plan = plan,
            context = DaySceneComponents(
                fullSongScene = fullSongScene,
                warmupScene = warmupScene,
                teachingScene = teachingScene,
                practiceScene = practiceScene,
                shuffledPracticeScene = shuffledPracticeScene,
                closureScene = closureScene
            )
        )
    }
}

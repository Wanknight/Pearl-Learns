package com.example.myapp.farm

import com.example.myapp.activity.PauseReason
import java.io.Serializable
import java.util.UUID
import kotlin.random.Random

enum class FarmWeek(val number: Int, val title: String, val subtitle: String) {
    W1(1, "第 1 周 · 初遇农场好朋友", "小鸭 & 小猪 · 草丛捉迷藏"),
    W2(2, "第 2 周 · 草地上的大朋友", "奶牛 & 小马 · 听声 + 分碗"),
    W3(3, "第 3 周 · 谷仓里的晨光", "绵羊 & 公鸡 · 红谷仓 + 记忆"),
    W4(4, "第 4 周 · 农场大派对", "全 6 位朋友 · 巡游 & 小老师")
}

enum class FarmPropType(val spriteName: String, val label: String) {
    BUSH("prop_bush_front", "草丛"),
    BARN("prop_barn_front", "红谷仓")
}

enum class FarmCourseId(
    val unitId: String,
    val title: String,
    val emoji: String,
    val badgeId: String,
    val goal: String,
    val week: FarmWeek,
    val heroAnimal: String = "duck"
) {
    // Week 1 · duck & pig
    DUCK_HIDE_SEEK("farm_duck_hide_seek", "小鸭子藏在哪儿", "🦆", "sticker_pilot_016", "听 Duck，做鸭嘴，摇摇走", FarmWeek.W1, "duck"),
    PIG_HIDE_SEEK("farm_pig_hide_seek", "小猪躲猫猫", "🐷", "sticker_pilot_016_pig", "听 Pig，顶鼻尖，扭一扭", FarmWeek.W1, "pig"),
    LISTEN_MIX("farm_listen_mix", "听声找朋友（鸭&猪）", "👂", "farm_mix", "看两只朋友，听英语指一指", FarmWeek.W1, "duck"),
    PARADE("farm_parade", "农场巡游（鸭&猪）", "👣", "farm_parade", "放下手机，听口令换动作", FarmWeek.W1, "pig"),

    // Week 2 · cow & horse + bowl cognition
    COW_HIDE_SEEK("farm_cow_hide_seek", "奶牛躲猫猫", "🐮", "farm_cow", "听 Cow，弯牛角，慢慢走", FarmWeek.W2, "cow"),
    HORSE_HIDE_SEEK("farm_horse_hide_seek", "小马哒哒跑", "🐴", "farm_horse", "听 Horse，拍膝盖，哒哒跑", FarmWeek.W2, "horse"),
    MEADOW_MIX("farm_meadow_mix", "草地大点名（牛&马）", "🌾", "farm_meadow_mix", "奶牛和小马换位，听英语找", FarmWeek.W2, "cow"),
    BOWL_SHARE("farm_bowl_share", "农场开饭（分小碗）", "🥣", "sticker_pilot_016_bowl", "给每位朋友一个碗", FarmWeek.W2, "duck"),

    // Week 3 · sheep & rooster + red barn + memory
    SHEEP_BARN_SEEK("farm_sheep_barn_seek", "小羊躲谷仓", "🐑", "farm_sheep", "听 Sheep，画卷儿，轻轻跳", FarmWeek.W3, "sheep"),
    ROOSTER_BARN_SEEK("farm_rooster_barn_seek", "公鸡起床啦", "🐓", "farm_rooster", "听 Rooster，做鸡冠，扇翅膀", FarmWeek.W3, "rooster"),
    BARN_MIX("farm_barn_mix", "谷仓听声找（羊&鸡）", "🏠", "farm_barn_mix", "红谷仓里听英语找羊和鸡", FarmWeek.W3, "rooster"),
    MEMORY("farm_memory", "记住藏身处", "🌱", "farm_memory", "先看位置，再找藏起来的朋友", FarmWeek.W3, "sheep"),

    // Week 4 · all 6 animals party + real-world transfer + 6-animal teacher board
    PARTY_PARADE("farm_party_parade", "大朋友巡游（牛/马/羊/鸡）", "🎉", "farm_party_parade", "放下手机，四位新朋友轮流变动作", FarmWeek.W4, "horse"),
    BIG_FRIENDS_QUIZ("farm_big_friends_quiz", "全明星找朋友", "🌈", "farm_big_friends_quiz", "草丛和红谷仓，全 6 位朋友混编", FarmWeek.W4, "cow"),
    TABLE_PLAY("farm_table_play", "玩偶来做客", "🧸", "farm_table", "两个玩偶和三个真碗", FarmWeek.W4, "pig"),
    TEACHER_BOARD("farm_teacher_board", "宝宝当小老师（全 6 位）", "🌟", "farm_teacher", "点哪只动物，大人就学哪只", FarmWeek.W4, "rooster")
}

enum class FarmStageMode {
    OPEN_HIDE, INTRO_MEET, FIND_IN_BUSH, WADDLE_WALK, POND_HOME, BOWL_SHARE, TEACHER_BOARD,
    PAIR_INTRO, MEMORY_PEEK, MEMORY_FIND, LISTEN_MOVE, TABLE_SETUP, TABLE_GIVE, TABLE_CHECK, GOODBYE
}

data class FarmAnimal(val id: String, val name: String, val face: String, val action: String) {
    val english get() = id.replaceFirstChar { it.uppercase() }
    val wordVoice get() = animalWordVoice(id)
    val demoVoice get() = animalDemoVoice(id)
}

fun animalWordVoice(id: String): String =
    if (id == "duck" || id == "pig") "c_016_${id}_en_cue" else "farm_${id}_en"

fun animalDemoVoice(id: String): String =
    if (id == "duck" || id == "pig") "c_016_${id}_zh_demo" else "farm_${id}_zh"

fun findFarmAnimal(id: String): FarmAnimal =
    farmAnimals.firstOrNull { it.id == id } ?: farmAnimals.first { it.id == "duck" }

val farmAnimals = listOf(
    FarmAnimal("cow", "奶牛", "🐮", "双手弯成牛角"),
    FarmAnimal("horse", "小马", "🐴", "轮流轻拍膝盖"),
    FarmAnimal("pig", "小猪", "🐷", "轻轻顶鼻尖"),
    FarmAnimal("sheep", "绵羊", "🐑", "在耳边画卷儿"),
    FarmAnimal("duck", "小鸭", "🦆", "合起小手做鸭嘴"),
    FarmAnimal("rooster", "公鸡", "🐓", "手掌放头顶做鸡冠")
)

data class FarmStepSpec(
    val stepId: String,
    val mode: FarmStageMode,
    val targetAnimal: String,         // "duck" | "pig" | "cow" | "horse" | "sheep" | "rooster"
    val targetId: String,             // "english_tpr:duck" | "cognition:one_to_one"
    val displayTitle: String,
    val caregiverHint: String,
    val voiceId: String,
    val followUpVoiceId: String? = null,
    val waitAfterMs: Long = 0L,
    val isSameSessionAfterDemo: Boolean = false,
    val layoutFlip: Boolean = false,
    val distractorAnimal: String = if (targetAnimal == "duck") "pig" else "duck",
    val propType: FarmPropType = FarmPropType.BUSH,
    val boardAnimals: List<String> = listOf("duck", "pig")
) : Serializable {
    val isChoice get() = mode == FarmStageMode.FIND_IN_BUSH || mode == FarmStageMode.MEMORY_FIND
    val isObservation get() = isChoice || mode == FarmStageMode.LISTEN_MOVE ||
        mode == FarmStageMode.BOWL_SHARE || mode == FarmStageMode.TABLE_GIVE
    val animalName get() = findFarmAnimal(targetAnimal).name
    val distractorName get() = findFarmAnimal(distractorAnimal).name
}

enum class FarmOutcome {
    INDEPENDENT,
    PROMPTED,
    TRY_AGAIN,
    NOT_OBSERVED,
    UNKNOWN
}


data class FarmTrial(
    val stepId: String,
    val targetId: String,
    val task: FarmStageMode,
    val sameSessionDemoShown: Boolean,
    val animal: String,
    val firstTap: String? = null,
    val outcome: FarmOutcome? = null
) : Serializable {
    val domain get() = if (targetId.startsWith("cognition:")) "cognition" else "english"
    val instructionLanguage get() = if (domain == "english") "en" else "zh"
    val question get() = when (task) {
        FarmStageMode.MEMORY_FIND -> "记得${animal}藏在哪里吗？"
        FarmStageMode.LISTEN_MOVE -> "听到口令做出${animal}的动作了吗？"
        FarmStageMode.BOWL_SHARE -> "给两只朋友各分一个碗了吗？"
        FarmStageMode.TABLE_GIVE -> "给每位客人各放一个真碗了吗？"
        else -> "听英语指出${animal}了吗？"
    }
}

data class FarmSessionState(
    val courseId: FarmCourseId = FarmCourseId.DUCK_HIDE_SEEK,
    val steps: List<FarmStepSpec> = emptyList(),
    val stepIndex: Int = 0,
    val activeToken: Long = 1L,
    val isPlayingPrompt: Boolean = false,
    val waitingRemainingMs: Long = 0L,
    val waitingTotalMs: Long = 0L,
    val targetOnLeft: Boolean = true,
    val revealState: String = "HIDDEN", // HIDDEN | WRONG_POP | FOUND | TIMEOUT_REVEAL
    val assignedBowlCount: Int = 0,
    val duckHasBowl: Boolean = false,
    val pigHasBowl: Boolean = false,
    val activePauseReasons: Set<PauseReason> = emptySet(),
    val isCompleted: Boolean = false,
    val settlementStatus: String = "IDLE", // IDLE | SAVING | SAVED | FAILED
    val earlyExit: Boolean = false,
    val firstAttemptResult: String? = null, // null | "CORRECT" | "WRONG" | "TIMEOUT"
    val sessionId: String = UUID.randomUUID().toString(),
    val visitId: String = UUID.randomUUID().toString(),
    val initialLeft: Boolean = true,
    val usedBowls: Set<Int> = emptySet(),
    val selectedBowl: Int? = null,
    val teacherPicks: Set<String> = emptySet(),
    val trials: List<FarmTrial> = emptyList(),
    val elapsedMs: Long = 0L,
    val error: Boolean = false
) : Serializable {
    val lastObservation get() = trials.lastOrNull { it.outcome != null }
    val leftAnimalId: String
        get() {
            val step = currentStep ?: return "duck"
            return if (targetOnLeft) step.targetAnimal else step.distractorAnimal
        }
    val rightAnimalId: String
        get() {
            val step = currentStep ?: return "pig"
            return if (targetOnLeft) step.distractorAnimal else step.targetAnimal
        }
    val duckOnLeft get() = leftAnimalId == "duck"
    val canInteract get() = !isPaused && !isCompleted && !isPlayingPrompt && !error
    val readyToFinish get() = canInteract && when (currentStep?.mode) {
        FarmStageMode.TEACHER_BOARD -> teacherPicks.isNotEmpty()
        FarmStageMode.TABLE_CHECK -> true
        else -> false
    }
    val currentStep: FarmStepSpec? get() = steps.getOrNull(stepIndex)
    val isPaused: Boolean get() = activePauseReasons.isNotEmpty()
    val progressFraction: Float
        get() = if (steps.isEmpty()) 0f else ((stepIndex + 1).toFloat() / steps.size).coerceIn(0f, 1f)
}

object FarmCourseCatalog {
    private val defaultDistractor = mapOf(
        "duck" to "pig",
        "pig" to "duck",
        "cow" to "horse",
        "horse" to "cow",
        "sheep" to "rooster",
        "rooster" to "sheep"
    )

    private val openVoice = mapOf(
        "duck" to "farm_a1_open_zh",
        "pig" to "farm_pig_open_zh",
        "cow" to "farm_cow_open_zh",
        "horse" to "farm_horse_open_zh",
        "sheep" to "farm_sheep_open_zh",
        "rooster" to "farm_rooster_open_zh"
    )

    private val meetVoice = mapOf(
        "duck" to "farm_a2_meet_zh",
        "pig" to "c_016_pig_zh_demo",
        "cow" to "farm_cow_zh",
        "horse" to "farm_horse_zh",
        "sheep" to "farm_sheep_zh",
        "rooster" to "farm_rooster_zh"
    )

    private val findEnVoice = mapOf(
        "duck" to "farm_a3_find_en",
        "pig" to "farm_pig_find_en",
        "cow" to "farm_cow_find_en",
        "horse" to "farm_horse_find_en",
        "sheep" to "farm_sheep_find_en",
        "rooster" to "farm_rooster_find_en"
    )

    private val walkEnVoice = mapOf(
        "duck" to "farm_a4_walk_en",
        "pig" to "farm_pig_walk_en",
        "cow" to "farm_cow_walk_en",
        "horse" to "farm_horse_walk_en",
        "sheep" to "farm_sheep_walk_en",
        "rooster" to "farm_rooster_walk_en"
    )

    private val walkTitle = mapOf(
        "duck" to "Walk like a duck!",
        "pig" to "Wiggle like a pig!",
        "cow" to "Walk like a cow!",
        "horse" to "Gallop like a horse!",
        "sheep" to "Hop like a sheep!",
        "rooster" to "Flap like a rooster!"
    )

    private val moveZhVoice = mapOf(
        "duck" to "farm_a4_walk_zh",
        "pig" to "farm_pig_move_zh",
        "cow" to "farm_cow_move_zh",
        "horse" to "farm_horse_move_zh",
        "sheep" to "farm_sheep_move_zh",
        "rooster" to "farm_rooster_move_zh"
    )

    private val moveHint = mapOf(
        "duck" to "双手放身旁，摇摆走两步。坐着晃也行",
        "pig" to "跟小猪扭扭身体，坐着也能玩",
        "cow" to "双手弯成牛角，慢慢走两步",
        "horse" to "小手轮流轻拍膝盖，哒哒跑起来",
        "sheep" to "双手在耳边画小卷儿，轻轻跳一跳",
        "rooster" to "手掌放头顶做鸡冠，轻轻扇翅膀"
    )

    private val meetHint = mapOf(
        "duck" to "合起双手当鸭嘴，张一张",
        "pig" to "轻轻顶起鼻尖，学小猪",
        "cow" to "双手放头顶弯成小牛角",
        "horse" to "小手轮流拍膝盖，哒哒哒",
        "sheep" to "双手在耳边画圆圆的卷儿",
        "rooster" to "张开手掌放头顶当红鸡冠"
    )

    private fun propFor(animal: String): FarmPropType =
        if (animal == "sheep" || animal == "rooster") FarmPropType.BARN else FarmPropType.BUSH

    fun stepsFor(courseId: FarmCourseId, isReplay: Boolean = false, random: Random = Random.Default): List<FarmStepSpec> {
        val duck = "duck"
        val pig = "pig"
        val cow = "cow"
        val horse = "horse"
        val sheep = "sheep"
        val rooster = "rooster"

        fun find(
            id: String,
            animal: String,
            distractor: String = defaultDistractor.getValue(animal),
            prop: FarmPropType = propFor(animal),
            demo: Boolean = false,
            flip: Boolean = false
        ) = FarmStepSpec(
            stepId = id,
            mode = FarmStageMode.FIND_IN_BUSH,
            targetAnimal = animal,
            targetId = "english_tpr:$animal",
            displayTitle = "Find the $animal!",
            caregiverHint = "等一等，让宝宝先指。也可以轻点${prop.label}",
            voiceId = findEnVoice.getValue(animal),
            waitAfterMs = 6500,
            isSameSessionAfterDemo = demo,
            layoutFlip = flip,
            distractorAnimal = distractor,
            propType = prop
        )

        fun move(animal: String, show: Boolean, prop: FarmPropType = propFor(animal)) = FarmStepSpec(
            stepId = "move_${animal}_$show",
            mode = if (show) FarmStageMode.WADDLE_WALK else FarmStageMode.LISTEN_MOVE,
            targetAnimal = animal,
            targetId = "english_tpr:move_$animal",
            displayTitle = if (!show) "听一听，动一动" else walkTitle.getValue(animal),
            caregiverHint = if (!show) "大人先等一等，看看宝宝会做什么动作" else moveHint.getValue(animal),
            voiceId = walkEnVoice.getValue(animal),
            followUpVoiceId = if (!show) null else moveZhVoice.getValue(animal),
            waitAfterMs = if (show) 4200 else 6000,
            isSameSessionAfterDemo = !show,
            propType = prop
        )

        fun soloCourse(animal: String, ending: FarmStepSpec? = null): List<FarmStepSpec> = buildList {
            val info = findFarmAnimal(animal)
            val target = "english_tpr:$animal"
            val prop = propFor(animal)
            val other = defaultDistractor.getValue(animal)
            if (!isReplay) add(
                FarmStepSpec(
                    "${animal}_open", FarmStageMode.OPEN_HIDE, animal, target,
                    courseId.title, "手机放稳，陪宝宝看${prop.label}动一动",
                    openVoice.getValue(animal), waitAfterMs = 700,
                    distractorAnimal = other, propType = prop
                )
            )
            add(
                FarmStepSpec(
                    "${animal}_meet", FarmStageMode.INTRO_MEET, animal, target,
                    "${info.english} · ${info.name}", meetHint.getValue(animal),
                    meetVoice.getValue(animal), animalWordVoice(animal), 3200,
                    distractorAnimal = other, propType = prop
                )
            )
            add(find("${animal}_find", animal, other, prop, demo = true))
            add(move(animal, true, prop))
            add(
                ending ?: FarmStepSpec(
                    "bye", FarmStageMode.GOODBYE, animal, "", "朋友们，下次见",
                    "挥挥小手，和朋友们说再见", "common_goodbye_saved",
                    waitAfterMs = 700, distractorAnimal = other, propType = prop
                )
            )
        }

        val bye = FarmStepSpec(
            "bye", FarmStageMode.GOODBYE, duck, "", "朋友们，下次见",
            "挥挥小手，和朋友们说再见", "common_goodbye_saved", waitAfterMs = 700
        )
        val bowls = "cognition:one_to_one"

        return buildList {
            when (courseId) {
                FarmCourseId.DUCK_HIDE_SEEK -> addAll(
                    soloCourse(
                        duck,
                        FarmStepSpec(
                            "pond", FarmStageMode.POND_HOME, duck, "english_tpr:duck",
                            "小鸭游回池塘啦", "挥挥手，送小鸭回家", "farm_a5_pond_zh", waitAfterMs = 1000
                        )
                    )
                )
                FarmCourseId.PIG_HIDE_SEEK -> addAll(soloCourse(pig))
                FarmCourseId.COW_HIDE_SEEK -> addAll(soloCourse(cow))
                FarmCourseId.HORSE_HIDE_SEEK -> addAll(soloCourse(horse))
                FarmCourseId.SHEEP_BARN_SEEK -> addAll(soloCourse(sheep))
                FarmCourseId.ROOSTER_BARN_SEEK -> addAll(soloCourse(rooster))

                FarmCourseId.LISTEN_MIX -> {
                    val pair = listOf(duck, pig)
                    add(FarmStepSpec("mix_intro", FarmStageMode.PAIR_INTRO, duck, "", "听声找朋友（鸭&猪）",
                        "听完口令再指，不用翻译", "farm_mix_zh", distractorAnimal = pig))
                    val order = (pair + pair.random(random)).shuffled(random)
                    order.forEachIndexed { index, animal ->
                        add(find("find_$index", animal, if (animal == duck) pig else duck, FarmPropType.BUSH,
                            demo = animal in order.take(index),
                            flip = (index == 1) xor (animal == pig)))
                    }
                    add(bye)
                }
                FarmCourseId.MEADOW_MIX -> {
                    val pair = listOf(cow, horse)
                    add(FarmStepSpec("meadow_intro", FarmStageMode.PAIR_INTRO, cow, "", "草地大点名（牛&马）",
                        "听英语指奶牛或小马，不用翻译", "farm_meadow_mix_zh",
                        distractorAnimal = horse, propType = FarmPropType.BUSH))
                    val order = listOf(cow, horse, cow, horse).shuffled(random)
                    order.forEachIndexed { index, animal ->
                        add(find("meadow_find_$index", animal, if (animal == cow) horse else cow, FarmPropType.BUSH,
                            demo = animal in order.take(index),
                            flip = (index % 2 == 1) xor (animal == horse)))
                    }
                    add(bye.copy(targetAnimal = cow, distractorAnimal = horse))
                }
                FarmCourseId.BARN_MIX -> {
                    val pair = listOf(sheep, rooster)
                    add(FarmStepSpec("barn_intro", FarmStageMode.PAIR_INTRO, sheep, "", "谷仓听声找（羊&鸡）",
                        "红谷仓里躲着谁？听完口令再指", "farm_barn_mix_zh",
                        distractorAnimal = rooster, propType = FarmPropType.BARN))
                    val order = listOf(sheep, rooster, sheep, rooster).shuffled(random)
                    order.forEachIndexed { index, animal ->
                        add(find("barn_find_$index", animal, if (animal == sheep) rooster else sheep, FarmPropType.BARN,
                            demo = animal in order.take(index),
                            flip = (index % 2 == 1) xor (animal == rooster)))
                    }
                    add(bye.copy(targetAnimal = sheep, distractorAnimal = rooster, propType = FarmPropType.BARN))
                }
                FarmCourseId.PARADE -> {
                    val pair = listOf(duck, pig)
                    add(FarmStepSpec("start", FarmStageMode.PAIR_INTRO, duck, "", "农场巡游（鸭&猪）",
                        "手机放稳，腾出双手", "farm_parade_zh"))
                    pair.forEach { add(move(it, true)) }
                    add(FarmStepSpec("listen", FarmStageMode.PAIR_INTRO, duck, "", "轮到宝宝带队",
                        "只听声音，先让宝宝自己动", "farm_listen_zh"))
                    pair.shuffled(random).forEach { add(move(it, false)) }
                    add(bye)
                }
                FarmCourseId.PARTY_PARADE -> {
                    val quartet = listOf(cow, horse, sheep, rooster)
                    add(FarmStepSpec("party_start", FarmStageMode.PAIR_INTRO, cow, "", "大朋友巡游",
                        "手机放稳，一起学四位新朋友", "farm_party_parade_zh",
                        distractorAnimal = horse, propType = FarmPropType.BARN))
                    quartet.forEach { add(move(it, true)) }
                    add(FarmStepSpec("party_listen", FarmStageMode.PAIR_INTRO, sheep, "", "只听英语动起来",
                        "大人先等一等，看看宝宝记得几个", "farm_listen_zh",
                        distractorAnimal = rooster, propType = FarmPropType.BARN))
                    quartet.shuffled(random).take(2).forEach { add(move(it, false)) }
                    add(bye.copy(targetAnimal = horse, distractorAnimal = sheep))
                }
                FarmCourseId.BIG_FRIENDS_QUIZ -> {
                    add(FarmStepSpec("big_intro", FarmStageMode.PAIR_INTRO, cow, "", "全明星找朋友",
                        "草丛和红谷仓都有好朋友，听完再指", "farm_big_quiz_zh",
                        distractorAnimal = rooster, propType = FarmPropType.BARN))
                    val rounds = listOf(
                        Triple(duck, cow, FarmPropType.BUSH),
                        Triple(pig, sheep, FarmPropType.BARN),
                        Triple(cow, pig, FarmPropType.BUSH),
                        Triple(horse, rooster, FarmPropType.BARN),
                        Triple(sheep, duck, FarmPropType.BARN),
                        Triple(rooster, horse, FarmPropType.BUSH)
                    ).shuffled(random)
                    rounds.forEachIndexed { index, (target, other, prop) ->
                        add(find("big_find_$index", target, other, prop,
                            demo = false, flip = index % 2 == 1))
                    }
                    add(bye.copy(targetAnimal = cow, distractorAnimal = duck, propType = FarmPropType.BARN))
                }
                FarmCourseId.MEMORY -> {
                    val pair = listOf(duck, pig)
                    pair.shuffled(random).forEachIndexed { n, a ->
                        val flip = (n == 1) xor (a == pig)
                        add(FarmStepSpec("peek_$n", FarmStageMode.MEMORY_PEEK, a, "cognition:location",
                            "记住两位朋友的位置", "先看一看，等朋友们藏好",
                            if (n == 0) "farm_memory_zh" else "farm_change_zh", waitAfterMs = 2000,
                            layoutFlip = flip, distractorAnimal = if (a == duck) pig else duck))
                        add(FarmStepSpec("where_$n", FarmStageMode.MEMORY_FIND, a, "cognition:location",
                            if (a == duck) "小鸭藏在哪边？" else "小猪藏在哪边？",
                            "不提示左右，等宝宝先指一指", "farm_where_${a}_zh", waitAfterMs = 7000,
                            layoutFlip = flip, distractorAnimal = if (a == duck) pig else duck))
                    }
                    add(bye)
                }
                FarmCourseId.BOWL_SHARE -> {
                    add(FarmStepSpec("bowl", FarmStageMode.BOWL_SHARE, duck, bowls, "一位朋友一个碗",
                        "把碗拖给朋友，或先点碗再点朋友", "farm_bowl_intro_zh"))
                    add(FarmStepSpec("done", FarmStageMode.GOODBYE, duck, bowls, "还剩一个，留在桌上",
                        "看看两位朋友和桌上多出的碗", "farm_bowl_done_zh", waitAfterMs = 1200))
                }
                FarmCourseId.TABLE_PLAY -> {
                    add(FarmStepSpec("setup", FarmStageMode.TABLE_SETUP, duck, bowls, "请两位客人来",
                        "两个玩偶、三个空碗。也可以请家人来", "farm_table_zh"))
                    add(FarmStepSpec("give", FarmStageMode.TABLE_GIVE, duck, bowls, "给客人摆碗",
                        "大人先别伸手，留点时间给宝宝", "farm_give_zh", waitAfterMs = 12000))
                    add(FarmStepSpec("check", FarmStageMode.TABLE_CHECK, duck, bowls, "一起看看小餐桌",
                        "每人一个，另外一个放旁边。慢慢来", "farm_check_zh"))
                }
                FarmCourseId.TEACHER_BOARD -> add(
                    FarmStepSpec(
                        stepId = "teacher",
                        mode = FarmStageMode.TEACHER_BOARD,
                        targetAnimal = duck,
                        targetId = "",
                        displayTitle = "这回听宝宝的（全 6 位）",
                        caregiverHint = "宝宝点哪只，大人就学哪只动作",
                        voiceId = "farm_teacher_six_zh",
                        boardAnimals = listOf(duck, pig, cow, horse, sheep, rooster)
                    )
                )
            }
        }
    }
}

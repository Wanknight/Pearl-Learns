package com.example.myapp.tpr.config

data class DailyPlanSeed(
    val dayNumber: Int,
    val content: String,
    val isKeyDay: Boolean,
    val canSkip: Boolean
)

data class WeekPlanSeed(
    val stageId: String = "S1",
    val weekNumber: Int,
    val title: String = "第${weekNumber}周",
    val coreGoal: String,
    val coreVocabulary: List<String>,
    val coreSong: String,
    val isLocked: Boolean,
    val dailyPlans: List<DailyPlanSeed>
)

object Stage1WeekSeeds {
    private fun songDailyPlans(
        part1Label: String,
        part2Label: String,
        hasChallenge: Boolean = false
    ): List<DailyPlanSeed> {
        val day9Text = if (hasChallenge) {
            "亲子趣味挑战：支持一键切换加速版挑战，或家长故意做错让宝宝当小老师纠正"
        } else {
            "亲子角色反转：家长故意做错动作，让宝宝当小老师纠正并领做（纯音频）"
        }
        val day10Text = if (hasChallenge) {
            "整曲毕业秀：原速/加速自由切换完成全套动作，领取单元毕业徽章"
        } else {
            "整曲毕业秀：跟随整首歌曲完成全套动作，领取单元毕业徽章"
        }
        return listOf(
            DailyPlanSeed(1, "新词拆解①（每次2词）：精学前2个核心动作（可按住看示范，结尾听全曲）", true, false),
            DailyPlanSeed(2, "新词拆解②（温故知新）：复习前2词 + 精学第3~4词（$part1Label）", true, false),
            DailyPlanSeed(3, "新词拆解③（稳步推进）：巩固前词 + 精学第5~6词（$part2Label）", true, false),
            DailyPlanSeed(4, "全词顺序串联：先听整曲建立韵律，再按歌序完整跟做一轮（可按住看示范）", true, false),
            DailyPlanSeed(5, "整曲初合练：完整双语歌词跟跳 + 挑1~2个生疏动作循环补练", false, true),
            DailyPlanSeed(6, "纯音频顺序快反：脱离视频，听声音立刻做动作赢星星（纯音频）", false, true),
            DailyPlanSeed(7, "打乱词序大挑战：随机抽卡听音快反 + 亲子生活场景迁移打卡（纯音频）", false, true),
            DailyPlanSeed(8, "整曲跟跳与哼唱：跟着双语歌词大声哼唱高频关键词 + 难点巩固（纯音频）", false, true),
            DailyPlanSeed(9, day9Text, false, true),
            DailyPlanSeed(10, day10Text, true, true)
        )
    }

    private fun reviewDailyPlans(summary: String): List<DailyPlanSeed> {
        return listOf(
            DailyPlanSeed(1, "复习前半段：$summary（纯音频快反，不出现视频）", true, false),
            DailyPlanSeed(2, "复习后半段：$summary（纯音频快反，不出现视频）", true, false),
            DailyPlanSeed(3, "跨曲顺序串联：按顺序听音做动作（纯音频）", true, false),
            DailyPlanSeed(4, "随机快反闯关①：随机抽卡听指令做动作（纯音频）", false, true),
            DailyPlanSeed(5, "随机快反闯关②：提高反应速度，家长发星星鼓励（纯音频）", false, true),
            DailyPlanSeed(6, "亲子生活迁移：把核心英语指令融入起床/穿衣/玩耍场景（纯音频）", false, true),
            DailyPlanSeed(7, "亲子角色反转：家长故意做错，宝宝当小老师纠正（纯音频）", false, true),
            DailyPlanSeed(8, "随机串烧闯关③：跨曲高频动作混合点播（纯音频）", false, true),
            DailyPlanSeed(9, "开口跟读挑战：鼓励宝宝边做动作边说出英文关键词（纯音频）", false, true),
            DailyPlanSeed(10, "阶段复习毕业：完成全部核心动作打卡，领取阶段徽章（纯音频）", true, true)
        )
    }

    val stage1Weeks: List<WeekPlanSeed> = listOf(
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 1,
            title = "第1周 · 问候拍手动起来",
            coreGoal = "听到问候与身体热身指令，做出拍手、伸展、摸脚趾、转圈、挥手、跺脚动作",
            coreVocabulary = listOf("clap", "stretch", "touch-toes", "turn-around", "say-hello", "stamp"),
            coreSong = "213.Hello Hello!",
            isLocked = false,
            dailyPlans = songDailyPlans("clap / stretch / touch-toes", "turn-around / say-hello / stamp")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 2,
            title = "第2周 · 一根手指指身体",
            coreGoal = "用食指从头到脚依次指认身体部位，建立听词定位反射",
            coreVocabulary = listOf("head", "nose", "chin", "arm", "leg", "foot"),
            coreSong = "023.One Little Finger",
            isLocked = true,
            dailyPlans = songDailyPlans("head / nose / chin", "arm / leg / foot")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 3,
            title = "第3周 · 头肩膝脚与五官（学唱版）",
            coreGoal = "用慢速学唱版掌握8个身体与五官部位，第7天可解锁加速版亲子挑战",
            coreVocabulary = listOf("head", "shoulders", "knees", "toes", "eyes", "ears", "mouth", "nose"),
            coreSong = "013.Head Shoulders Knees & Toes (Learn It)",
            isLocked = true,
            dailyPlans = songDailyPlans("head / shoulders / knees / toes", "eyes / ears / mouth / nose", hasChallenge = true)
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 4,
            title = "第4周 · 复习单元（问候与身体部位）",
            coreGoal = "纯音频巩固前3周核心问候动作与身体部位词汇，全程不出现视频",
            coreVocabulary = listOf("clap", "head", "shoulders", "knees", "chin", "eyes", "foot", "stamp"),
            coreSong = "213 Hello + 023 One Little Finger + 013 Head Shoulders",
            isLocked = true,
            dailyPlans = reviewDailyPlans("问候动作 + 身体五官部位")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 5,
            title = "第5周 · 小手张合与反义词",
            coreGoal = "通过经典原版手指谣掌握张合、大小、快慢、大声小声与躲猫猫动作",
            coreVocabulary = listOf("open-shut", "lap", "big-small", "please-thank-you", "fast-slow", "loud-quiet", "peekaboo"),
            coreSong = "189.Open Shut Them",
            isLocked = true,
            dailyPlans = songDailyPlans("open-shut / lap / big-small", "please-thank-you / fast-slow / loud-quiet / peekaboo")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 6,
            title = "第6周 · 大肌肉走跑跳停",
            coreGoal = "在空间移动中反应走、跳、跑、停、踮脚、游泳、睡觉 8 个核心大动作",
            coreVocabulary = listOf("walk", "hop", "run", "stop", "tiptoe", "jump", "swim", "sleep"),
            coreSong = "091.Walking Walking",
            isLocked = true,
            dailyPlans = songDailyPlans("walk / hop / run / stop", "tiptoe / jump / swim / sleep")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 7,
            title = "第7周 · 快乐洗澡歌",
            coreGoal = "将清洗动作与身体部位结合，在洗澡生活场景中实现听指令自发搓洗",
            coreVocabulary = listOf("wash-hair", "wash-feet", "wash-face", "wash-knees", "wash-shoulders", "wash-toes", "wash-hands", "wash-nose"),
            coreSong = "063.The Bath Song",
            isLocked = true,
            dailyPlans = songDailyPlans("wash-hair / feet / face / knees", "wash-shoulders / toes / hands / nose")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 8,
            title = "第8周 · 出门穿衣四件套",
            coreGoal = "在出门穿衣流程中听懂鞋子、外套、围巾、帽子指令并做出穿戴动作",
            coreVocabulary = listOf("shoes", "jacket", "scarf", "hat"),
            coreSong = "040.Put On Your Shoes",
            isLocked = true,
            dailyPlans = songDailyPlans("shoes / jacket", "scarf / hat")
        ),
        WeekPlanSeed(
            stageId = "S1",
            weekNumber = 9,
            title = "第9周 · 萌芽期毕业总复习",
            coreGoal = "纯音频跨曲串烧复习萌芽期全部核心动作与生活场景指令，完成萌芽期毕业",
            coreVocabulary = listOf("open-shut", "peekaboo", "walk", "stop", "wash-hands", "wash-face", "shoes", "hat"),
            coreSong = "189 Open Shut + 091 Walking + 063 Bath + 040 Shoes",
            isLocked = true,
            dailyPlans = reviewDailyPlans("手指动作 + 走跑跳 + 洗澡 + 穿衣")
        )
    )

    val stage2Weeks: List<WeekPlanSeed> = listOf(
        WeekPlanSeed(
            stageId = "S2",
            weekNumber = 1,
            title = "联动第1周 · 手拉手围圆圈",
            coreGoal = "在亲子拉手互动中理解大圆、小圆、转圈、举高、蹲下、坐下空间指令",
            coreVocabulary = listOf("circle-big-small", "circle-round", "circle-up-down"),
            coreSong = "069.Make A Circle",
            isLocked = false,
            dailyPlans = songDailyPlans("circle-big-small / circle-round", "circle-up-down")
        ),
        WeekPlanSeed(
            stageId = "S2",
            weekNumber = 2,
            title = "联动第2周 · 跟我一起做动作",
            coreGoal = "脱离静态指认，按连续快节奏口令完成 12 个组合模仿动作",
            coreVocabulary = listOf("clap", "spin-around", "bend-knees", "touch-ground", "wiggle-fingers", "tiptoe", "stretch", "wave-hello", "flap-arms", "stamp", "pat-back", "take-seat"),
            coreSong = "154.Follow Me",
            isLocked = true,
            dailyPlans = songDailyPlans("clap / spin / bend-knees / touch-ground", "wiggle / tiptoe / stretch / wave / flap / stamp / pat-back / take-seat")
        ),
        WeekPlanSeed(
            stageId = "S2",
            weekNumber = 3,
            title = "联动第3周 · 进阶反义词大挑战",
            coreGoal = "在熟悉的手指谣框架中掌握远近、干净脏、高低、空满、开关 5 组抽象反义词",
            coreVocabulary = listOf("open-shut", "near-far", "clean-dirty", "high-low", "empty-full", "on-off"),
            coreSong = "209.Open Shut Them #4",
            isLocked = true,
            dailyPlans = songDailyPlans("open-shut / near-far / clean-dirty", "high-low / empty-full / on-off")
        ),
        WeekPlanSeed(
            stageId = "S2",
            weekNumber = 4,
            title = "联动第4周 · 晚安拥抱表达爱",
            coreGoal = "结合早中晚时间意象学会表达 I love you 与亲子拥抱互动",
            coreVocabulary = listOf("i-love-you", "morning-afternoon", "evening-moon"),
            coreSong = "047.Skidamarink (Animated Version)",
            isLocked = true,
            dailyPlans = songDailyPlans("i-love-you", "morning-afternoon / evening-moon")
        )
    )

    val stage3Weeks: List<WeekPlanSeed> = listOf(
        WeekPlanSeed(
            stageId = "S3",
            weekNumber = 1,
            title = "爆发第1周 · 农场动物拟声大合唱",
            coreGoal = "在农场情境中模仿 6 种动物动作与拟声词，触发主动开口跟唱",
            coreVocabulary = listOf("cow", "horse", "pig", "sheep", "duck", "rooster"),
            coreSong = "016.Old MacDonald Had A Farm",
            isLocked = false,
            dailyPlans = songDailyPlans("cow / horse / pig", "sheep / duck / rooster")
        ),
        WeekPlanSeed(
            stageId = "S3",
            weekNumber = 2,
            title = "爆发第2周 · 五只小猴倒数跳",
            coreGoal = "用手指比划 5→1 倒数，在故事角色扮演中理解跳跃、摔倒与打电话给医生",
            coreVocabulary = listOf("five-monkeys", "four-monkeys", "three-monkeys", "two-monkeys", "one-monkey"),
            coreSong = "001.Five Little Monkeys",
            isLocked = true,
            dailyPlans = songDailyPlans("five-monkeys / four-monkeys", "three-monkeys / two-monkeys / one-monkey")
        )
    )

    // 保留 weeks 别名，兼容既有引用
    val weeks: List<WeekPlanSeed> = stage1Weeks

    val allSeedWeeks: List<WeekPlanSeed> = stage1Weeks + stage2Weeks + stage3Weeks
}

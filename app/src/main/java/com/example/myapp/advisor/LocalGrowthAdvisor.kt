package com.example.myapp.advisor

enum class ParentingScenario(
    val title: String,
    val emojiTag: String,
    val promptTemplate: String
) {
    RESTLESS(
        title = "坐不住 · 满屋跑",
        emojiTag = "走动探索",
        promptTemplate = "听英语时坐不住、喜欢满屋跑，不看屏幕"
    ),
    RESIST_VIDEO(
        title = "抗拒跟做 · 只看不动",
        emojiTag = "观察蓄力",
        promptTemplate = "看示范时只盯着看不愿意动小手，喊做动作会躲开"
    ),
    SHY_SILENT(
        title = "只做动作 · 不开口说",
        emojiTag = "沉默吸收期",
        promptTemplate = "能听懂 Clap / Jump 做动作，但完全不跟着开口说英语"
    ),
    SHORT_ATTENTION(
        title = "一分钟就划走 · 抢手机",
        emojiTag = "抢夺屏幕",
        promptTemplate = "总是想自己乱点屏幕按钮，不到两分钟就转移注意力"
    )
}

object LocalGrowthAdvisor {
    fun analyze(ageMonths: Int, observation: String, scenario: ParentingScenario? = null): BehaviorAnalysisResult {
        val clampedAge = ageMonths.coerceIn(6, 72)
        val stageDesc = when {
            clampedAge < 18 -> "12~18月龄（感官萌芽期）"
            clampedAge <= 24 -> "19~24月龄（动作联动期）"
            clampedAge <= 36 -> "25~36月龄（语言爆发期）"
            else -> "3岁+（自主表达期）"
        }
        val text = "${scenario?.promptTemplate.orEmpty()} $observation"

        return when {
            scenario == ParentingScenario.SHY_SILENT || "不开口" in text || "不说" in text -> BehaviorAnalysisResult(
                isOfflineFallback = true,
                summary = "$stageDesc 出现「听得懂做得出、但不跟读开口」正是 TPR 启蒙最健康的「沉默吸收期（Silent Period）」。",
                psychologicalNeed = "幼儿大脑正在将英语声音信号与肢体运动皮层建立直接连接，强迫跟读会触发防御心理。",
                actionSteps = listOf(
                    "绝对不要说「来，跟妈妈念 Clap」，改为「看谁先拍拍手！」用动作抢答代替口头抽查。",
                    "家长在生活场景（穿鞋、洗澡、下楼梯）自然哼唱课堂单句，给足 3~6 个月无压力输入。",
                    "当孩子偶然蹦出尾音或拟声词（如 Moo / Quack）时，立刻击掌欢呼强化成就感。"
                ),
                recommendedFocus = "tpr_silent_period"
            )
            scenario == ParentingScenario.SHORT_ATTENTION || "抢手机" in text || "乱点" in text -> BehaviorAnalysisResult(
                isOfflineFallback = true,
                summary = "$stageDesc 对发光屏幕充满掌控欲，「抢手机乱点」说明屏幕离孩子太近，喧宾夺主盖过了亲子互动。",
                psychologicalNeed = "低龄幼儿需要真实的面对面眼神与肢体接触，而非独自操作电子设备。",
                actionSteps = listOf(
                    "确认顶部「儿童防误触锁」处于开启状态，进入课堂后把手机放到孩子够不到的高处支架上。",
                    "只把 App 当作「家庭音乐节拍器」：家长先看一眼动作提示，然后转身面向宝宝做夸张示范。",
                    "多用「小书架」音频背景磨耳朵，在搭积木或吃水果时无感播放。"
                ),
                recommendedFocus = "audio_background"
            )
            scenario == ParentingScenario.RESIST_VIDEO || "抗拒" in text || "只看不动" in text -> BehaviorAnalysisResult(
                isOfflineFallback = true,
                summary = "$stageDesc 「只看不动或轻微抗拒」通常意味着陌生指令带来了不确定感，孩子正在通过观察建立安全预期。",
                psychologicalNeed = "自主感与安全预期需求——幼儿在确认「这个游戏很好玩且没有考核压力」前会选择旁观。",
                actionSteps = listOf(
                    "允许孩子当「小观众」：家长自己或者拉着毛绒玩偶的小手跟着音乐拍手转圈，演得越开心越好。",
                    "尝试「角色反转法」：家长故意把摸头做成摸脚，笑着问「哎呀妈妈做对了吗？」，激发孩子伸手纠正。",
                    "单次看到孩子扭头就立刻温和收尾领星星，宁可意犹未尽，绝不拖堂。"
                ),
                recommendedFocus = "role_reversal"
            )
            else -> BehaviorAnalysisResult(
                isOfflineFallback = true,
                summary = "$stageDesc 注意力持续窗口仅约 2~5 分钟，「边跑边听、坐不住」恰恰符合 TPR 全身反应法的天性。",
                psychologicalNeed = "大运动释放需求——婴幼儿是通过全身跑跳而非端坐看屏来加工韵律与语义的。",
                actionSteps = listOf(
                    "无需把孩子按在座位上！直接跟着他一边满屋走一边唱 Walking walking / Hop hop hop。",
                    "每天只抓固定仪式时间点（如早起穿衣或晚饭后亲子玩耍的 4 分钟），建立生物钟期待。",
                    "每完成 1~2 个动作词就及时和孩子击掌，把屏幕里的星星转化为现实中的拥抱与欢呼。"
                ),
                recommendedFocus = "kinesthetic_play"
            )
        }
    }
}

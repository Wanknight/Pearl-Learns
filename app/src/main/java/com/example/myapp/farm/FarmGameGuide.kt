package com.example.myapp.farm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

/**
 * 快乐农场 7 大类玩法说明卡（第一次进入某类玩法自动弹出，也可在顶部「?」随时重看）。
 */
enum class FarmGameType(
    val id: String,
    val title: String,
    val emoji: String,
    val kidTip: String,
    val parentTip: String,
    val flow: List<Pair<String, String>>
) {
    HIDE_AND_SEEK(
        id = "hide_and_seek",
        title = "捉迷藏 · 认识朋友",
        emoji = "🫣",
        kidTip = "看草丛或红谷仓晃一晃，点开打招呼！",
        parentTip = "手机放稳，陪宝宝一起学动作，不用催宝宝开口念英语。",
        flow = listOf("👀" to "看晃动", "👆" to "点一点", "🤲" to "学动作")
    ),
    FIND_CHOICE(
        id = "find_choice",
        title = "听英语找朋友",
        emoji = "👂",
        kidTip = "先听完英语名字，再点出对应的动物！",
        parentTip = "听到口令先等 3 秒，让宝宝自己指，不提前翻译也不指答案。",
        flow = listOf("🔊" to "听英语", "⏳" to "等 3 秒", "👆" to "指出来")
    ),
    TPR_MOVE(
        id = "tpr_move",
        title = "听口令动起来",
        emoji = "💃",
        kidTip = "不用盯着屏幕，跟着小动物摇摇、跳跳、拍膝盖！",
        parentTip = "把手机放稳在桌上，大人先带头做动作，坐着晃也算参与。",
        flow = listOf("📱" to "放稳手机", "👂" to "听口令", "🎉" to "一起动")
    ),
    MEMORY_GAME(
        id = "memory_game",
        title = "记住藏身处",
        emoji = "🧠",
        kidTip = "先看清两位朋友各在哪边，等它们藏好再找出来！",
        parentTip = "藏好后别说“在左边/右边”，留时间让宝宝自己回忆。",
        flow = listOf("👀" to "记位置", "🌿" to "藏好啦", "👆" to "找出来")
    ),
    BOWL_SHARE(
        id = "bowl_share",
        title = "农场分小碗",
        emoji = "🥣",
        kidTip = "给两位好朋友各送 1 个小碗，多的那 1 个留在桌上！",
        parentTip = "可以先把碗拖给朋友，也可以「先点碗、再点朋友」。",
        flow = listOf("🥣" to "选小碗", "👉" to "送朋友", "✨" to "多1个留着")
    ),
    TABLE_TRANSFER(
        id = "table_transfer",
        title = "桌面实物来分碗",
        emoji = "🧸",
        kidTip = "拿出 2 个玩偶（或家人）和 3 个真碗，现场分一分！",
        parentTip = "手机放一边，让宝宝自己摆完，再一起看看每人有没有 1 个，点「玩好啦」。",
        flow = listOf("🧸" to "摆2偶3碗", "🤲" to "自己分", "✅" to "看一看")
    ),
    TEACHER_BOARD(
        id = "teacher_board",
        title = "宝宝当小老师",
        emoji = "🌟",
        kidTip = "想点哪只小动物就点哪只，听真实叫声和英语！",
        parentTip = "宝宝点谁，大人就夸张模仿它的动作。玩够了点下面「玩好啦」。",
        flow = listOf("👆" to "宝宝点", "🔊" to "真叫声", "😄" to "大人学")
    );
}

val FarmStageMode.gameType: FarmGameType
    get() = when (this) {
        FarmStageMode.OPEN_HIDE, FarmStageMode.INTRO_MEET, FarmStageMode.POND_HOME,
        FarmStageMode.PAIR_INTRO, FarmStageMode.GOODBYE -> FarmGameType.HIDE_AND_SEEK
        FarmStageMode.FIND_IN_BUSH -> FarmGameType.FIND_CHOICE
        FarmStageMode.WADDLE_WALK, FarmStageMode.LISTEN_MOVE -> FarmGameType.TPR_MOVE
        FarmStageMode.MEMORY_PEEK, FarmStageMode.MEMORY_FIND -> FarmGameType.MEMORY_GAME
        FarmStageMode.BOWL_SHARE -> FarmGameType.BOWL_SHARE
        FarmStageMode.TABLE_SETUP, FarmStageMode.TABLE_GIVE, FarmStageMode.TABLE_CHECK -> FarmGameType.TABLE_TRANSFER
        FarmStageMode.TEACHER_BOARD -> FarmGameType.TEACHER_BOARD
    }

val FarmStageMode.shortPillLabel: String
    get() = when (this) {
        FarmStageMode.OPEN_HIDE -> "藏"
        FarmStageMode.INTRO_MEET -> "认"
        FarmStageMode.PAIR_INTRO -> "开"
        FarmStageMode.FIND_IN_BUSH -> "找"
        FarmStageMode.WADDLE_WALK -> "动"
        FarmStageMode.LISTEN_MOVE -> "听"
        FarmStageMode.MEMORY_PEEK -> "记"
        FarmStageMode.MEMORY_FIND -> "找"
        FarmStageMode.BOWL_SHARE -> "碗"
        FarmStageMode.TABLE_SETUP -> "摆"
        FarmStageMode.TABLE_GIVE -> "分"
        FarmStageMode.TABLE_CHECK -> "看"
        FarmStageMode.TEACHER_BOARD -> "师"
        FarmStageMode.POND_HOME -> "回"
        FarmStageMode.GOODBYE -> "拜"
    }

val FarmStageMode.sectionName: String
    get() = when (this) {
        FarmStageMode.OPEN_HIDE -> "藏猫猫开场"
        FarmStageMode.INTRO_MEET -> "认识新朋友"
        FarmStageMode.PAIR_INTRO -> "本节小任务"
        FarmStageMode.FIND_IN_BUSH -> "听英语找朋友"
        FarmStageMode.WADDLE_WALK -> "跟着做动作"
        FarmStageMode.LISTEN_MOVE -> "听口令动起来"
        FarmStageMode.MEMORY_PEEK -> "记住它们的位置"
        FarmStageMode.MEMORY_FIND -> "回忆藏在哪里"
        FarmStageMode.BOWL_SHARE -> "一人一个小碗"
        FarmStageMode.TABLE_SETUP -> "准备小餐桌"
        FarmStageMode.TABLE_GIVE -> "动手摆真碗"
        FarmStageMode.TABLE_CHECK -> "一起检查一下"
        FarmStageMode.TEACHER_BOARD -> "宝宝当小老师"
        FarmStageMode.POND_HOME -> "送小鸭回家"
        FarmStageMode.GOODBYE -> "挥手说再见"
    }

fun FarmCourseId.previewFlowLabel(): String {
    val flow = when (this) {
        FarmCourseId.DUCK_HIDE_SEEK, FarmCourseId.PIG_HIDE_SEEK,
        FarmCourseId.COW_HIDE_SEEK, FarmCourseId.HORSE_HIDE_SEEK,
        FarmCourseId.SHEEP_BARN_SEEK, FarmCourseId.ROOSTER_BARN_SEEK,
        FarmCourseId.DOG_HIDE_SEEK, FarmCourseId.CAT_HIDE_SEEK,
        FarmCourseId.FROG_POND_SEEK ->
            "藏猫猫 › 认识 › 找朋友 › 做动作 · 约 2 分钟"
        FarmCourseId.LISTEN_MIX, FarmCourseId.MEADOW_MIX, FarmCourseId.BARN_MIX,
        FarmCourseId.YARD_MIX, FarmCourseId.POND_MIX ->
            "开场 › 4 轮听英语找朋友 · 约 2 分钟"
        FarmCourseId.PARADE ->
            "开场 › 示范 2 动作 › 听口令自己动 · 约 2 分钟"
        FarmCourseId.PARTY_PARADE ->
            "开场 › 4 新朋友巡游 › 听口令考验 · 约 3 分钟"
        FarmCourseId.BIG_FRIENDS_QUIZ ->
            "开场 › 9 轮全明星草丛+谷仓 · 约 4 分钟"
        FarmCourseId.MEMORY ->
            "看位置 › 藏起来找 › 互换再来 · 约 2 分钟"
        FarmCourseId.BOWL_SHARE ->
            "选小碗 › 送给 2 位朋友 · 约 1 分钟"
        FarmCourseId.TABLE_PLAY ->
            "摆玩偶真碗 › 宝宝分碗 › 一起检查 · 约 3 分钟"
        FarmCourseId.TEACHER_BOARD ->
            "9 只动物自由点读 › 听真叫声 · 随时结束"
    }
    val stepCount = FarmCourseCatalog.stepsFor(this, isReplay = false).size
    return "$stepCount 节 · $flow"
}

/**
 * 分节进度纸片条：清晰标示当前是第几节、每一节是什么类型、已完成与待完成界限。
 */
@Composable
internal fun FarmStepBoundaryBar(
    steps: List<FarmStepSpec>,
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    LaunchedEffect(currentIndex) {
        scroll.animateScrollTo((currentIndex * 72 - 120).coerceAtLeast(0))
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, spec ->
            val done = idx < currentIndex
            val active = idx == currentIndex
            val bg = when {
                active -> Ink.ButterTape
                done -> Ink.MintFelt
                else -> Ink.PaperSheetWarm.copy(alpha = 0.85f)
            }
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(bg)
                    .then(
                        if (active) Modifier.border(2.dp, Ink.TerracottaHero, shape)
                        else Modifier.border(1.dp, Ink.PaperFoldBack.copy(alpha = 0.6f), shape)
                    )
                    .padding(horizontal = if (active) 10.dp else 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (done) "✓" else "${idx + 1}",
                    fontFamily = PearlDisplayFont,
                    fontSize = 11.sp,
                    color = if (active || done) Ink.InkPrimary else Ink.InkSecondary
                )
                Text(
                    text = spec.mode.shortPillLabel,
                    fontFamily = if (active) PearlDisplayFont else PearlBodyFont,
                    fontSize = if (active) 12.sp else 11.sp,
                    color = if (active || done) Ink.InkPrimary else Ink.InkSecondary
                )
            }
        }
    }
}

/**
 * 单类玩法图文指引卡（首次进入自动弹出 + 「? 玩法」随时重看 + 玩法速查列表复用）。
 */
@Composable
internal fun FarmGameGuideCard(
    guide: FarmGameType,
    primaryLabel: String = "看懂啦，开始！",
    scrollable: Boolean = true,
    onDismiss: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .shadow(if (scrollable) 6.dp else 2.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Ink.PaperSheetCream)
            .border(2.dp, Ink.ButterTape, RoundedCornerShape(28.dp))
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "${guide.emoji}  ${guide.title}",
            fontFamily = PearlDisplayFont,
            fontSize = 21.sp,
            color = Ink.InkPrimary,
            textAlign = TextAlign.Center
        )
        // 3-step visual flow strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            guide.flow.forEachIndexed { idx, (icon, label) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Ink.PaperSheetWarm)
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(icon, fontSize = 24.sp)
                    Text(
                        text = "${idx + 1}. $label",
                        fontFamily = PearlDisplayFont,
                        fontSize = 12.sp,
                        color = Ink.InkPrimary,
                        textAlign = TextAlign.Center
                    )
                }
                if (idx < guide.flow.lastIndex) {
                    Text("›", fontFamily = PearlDisplayFont, fontSize = 20.sp, color = Ink.TerracottaHero)
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Ink.MintFelt.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("宝宝怎么玩", fontFamily = PearlDisplayFont, fontSize = 13.sp, color = Ink.InkPrimary)
            Text(guide.kidTip, fontFamily = PearlBodyFont, fontSize = 15.sp, color = Ink.InkPrimary)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Ink.ButterTape.copy(alpha = 0.72f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("家长小提示", fontFamily = PearlDisplayFont, fontSize = 13.sp, color = Ink.InkPrimary)
            Text(guide.parentTip, fontFamily = PearlBodyFont, fontSize = 14.sp, color = Ink.InkPrimary)
        }
        if (onDismiss != null) {
            FarmButton(primaryLabel, Modifier.fillMaxWidth(), Ink.MintFelt, onClick = onDismiss)
        }
    }
}

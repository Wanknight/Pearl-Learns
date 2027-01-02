package com.example.myapp.farm

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.TextUnit
import com.example.myapp.profile.ChildProfile

internal enum class FarmPage(val title: String) {
    COURSES("选玩法"), MAP("地图"), FRIENDS("图鉴"), HISTORY("记录")
}

@Composable
internal fun FarmLabel(text: String, color: Color = Ink.PaperSheetWarm, modifier: Modifier = Modifier) {
    Text(text, color = Ink.InkPrimary, fontFamily = PearlDisplayFont, fontSize = 18.sp,
        textAlign = TextAlign.Center, modifier = modifier.clip(RoundedCornerShape(18.dp))
            .background(color).padding(horizontal = 14.dp, vertical = 6.dp))
}

@Composable
internal fun FarmButton(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = Ink.ButterTape,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.heightIn(min = 48.dp).shadow(2.dp, shape).clip(shape)
        .background(if (enabled) color else Ink.PaperFoldBack)
        .bouncyClickable(enabled = enabled, playSound = false, onClickLabel = label, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (enabled) Ink.InkPrimary else Ink.InkSecondary,
            fontFamily = PearlDisplayFont, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun FarmText(text: String, large: Boolean = false, modifier: Modifier = Modifier) {
    Text(text, fontSize = if (large) 20.sp else 15.sp,
        fontFamily = if (large) PearlDisplayFont else PearlBodyFont,
        color = if (large) Ink.InkPrimary else Ink.InkSecondary,
        textAlign = TextAlign.Center, modifier = modifier)
}

@Composable
internal fun PaperPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.widthIn(max = 620.dp).fillMaxWidth()
        .shadow(5.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
        .background(Ink.PaperSheetCream).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

internal typealias Observe = (String, String, FarmOutcome?) -> Unit

@Composable
internal fun FarmBook(
    page: FarmPage,
    profile: ChildProfile,
    onPage: (FarmPage) -> Unit,
    onCourse: (FarmCourseId) -> Unit,
    onAnimal: (FarmAnimal, Boolean) -> Unit,
    onObserve: Observe,
    onSong: () -> Unit,
    onClose: () -> Unit
) {
    val journal = profile.farmJournal
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FarmPage.entries.forEach {
                FarmButton(it.title, Modifier.weight(1f), if (page == it) Ink.ButterTape else Ink.PaperSheetWarm) { onPage(it) }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
            key(page) {
                PaperPanel {
                    when (page) {
                        FarmPage.COURSES -> {
                            var selectedWeek by rememberSaveable { mutableStateOf(0) } // 0 = 全部 4 周
                            var showAllGuides by rememberSaveable { mutableStateOf(false) }
                            val done = FarmCourseId.entries.count { course -> course.badgeId in profile.unlockedStickers }
                            FarmText("快乐农场 · $done / ${FarmCourseId.entries.size} 枚贴纸", true)
                            FarmText("挑喜欢的玩，随时可以停")
                            FarmButton(
                                if (showAllGuides) "收起 7 类游戏玩法指引 ▲" else "📖 第一次玩？点看 7 类游戏玩法指引 ▼",
                                Modifier.fillMaxWidth(),
                                Ink.SkyPaper
                            ) { showAllGuides = !showAllGuides }
                            if (showAllGuides) {
                                FarmGameType.entries.forEach { guide ->
                                    FarmGameGuideCard(guide = guide, scrollable = false, onDismiss = null)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(0 to "全部", 1 to "初遇", 2 to "草地", 3 to "谷仓", 4 to "院塘", 5 to "派对").forEach { (weekNum, label) ->
                                    FarmButton(
                                        label,
                                        Modifier.weight(1f),
                                        if (selectedWeek == weekNum) Ink.ButterTape else Ink.PaperSheetWarm
                                    ) { selectedWeek = weekNum }
                                }
                            }
                            val weeksToShow = FarmWeek.entries.filter { selectedWeek == 0 || it.number == selectedWeek }
                            weeksToShow.forEach { week ->
                                val weekCourses = FarmCourseId.entries.filter { it.week == week }
                                val weekDone = weekCourses.count { it.badgeId in profile.unlockedStickers }
                                Column(
                                    Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            week.title.substringAfter(" · "),
                                            fontFamily = PearlDisplayFont,
                                            fontSize = 15.sp,
                                            color = Ink.InkPrimary
                                        )
                                        Text(
                                            "$weekDone / ${weekCourses.size} 枚",
                                            fontFamily = PearlBodyFont,
                                            fontSize = 12.sp,
                                            color = Ink.InkSecondary
                                        )
                                    }
                                    Text(
                                        week.subtitle,
                                        fontFamily = PearlBodyFont,
                                        fontSize = 12.sp,
                                        color = Ink.InkSecondary
                                    )
                                    weekCourses.forEach { course ->
                                        val color = when (course.week) {
                                            FarmWeek.W1 -> Ink.ButterTape
                                            FarmWeek.W2 -> Ink.MintFelt
                                            FarmWeek.W3 -> Ink.SkyPaper
                                            FarmWeek.W4 -> Ink.PeachPaper
                                            FarmWeek.W5 -> Ink.LavenderPaper
                                        }
                                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                                            .background(Ink.PaperSheetWarm)
                                            .bouncyClickable(onClickLabel = course.title, playSound = false) { onCourse(course) }
                                            .padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            FarmLabel(course.emoji, color)
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(course.title, fontFamily = PearlDisplayFont, fontSize = 17.sp, color = Ink.InkPrimary)
                                                Text(course.goal, fontFamily = PearlBodyFont, fontSize = 13.sp, color = Ink.InkSecondary)
                                                Text(
                                                    course.previewFlowLabel(),
                                                    fontFamily = PearlBodyFont,
                                                    fontSize = 11.sp,
                                                    color = Ink.TerracottaHero
                                                )
                                            }
                                            FarmText(if (course.badgeId in profile.unlockedStickers) "✓" else "›", true)
                                        }
                                    }
                                }
                            }
                            FarmButton("♫  只听完整儿歌", Modifier.fillMaxWidth(), Ink.PeachPaper, onClick = onSong)
                        }
                        FarmPage.MAP -> {
                            var detailAnimal by remember { mutableStateOf<FarmAnimal?>(null) }
                            FarmWorldMap(
                                profile = profile,
                                onSelectAnimal = { animal ->
                                    if (animal.masteryTier(profile) != FarmMasteryTier.LOCKED) {
                                        onAnimal(animal, false)
                                    }
                                    detailAnimal = animal
                                },
                                onPlayCourse = onCourse
                            )
                            detailAnimal?.let { animal ->
                                FarmAnimalDetailDialog(
                                    animal = animal,
                                    tier = animal.masteryTier(profile),
                                    onPlaySound = { onAnimal(animal, false) },
                                    onPlayDemo = { onAnimal(animal, true) },
                                    onStartCourse = {
                                        detailAnimal = null
                                        onCourse(animal.soloCourse)
                                    },
                                    onDismiss = { detailAnimal = null }
                                )
                            }
                        }
                        FarmPage.FRIENDS -> {
                            var selectedHabitat by rememberSaveable { mutableStateOf("all") }
                            var detailAnimal by remember { mutableStateOf<FarmAnimal?>(null) }
                            val metCount = farmAnimals.count { it.masteryTier(profile) != FarmMasteryTier.LOCKED }
                            val friendCount = farmAnimals.count { it.masteryTier(profile) == FarmMasteryTier.FRIEND }
                            FarmText("农场动物图鉴", true)
                            FarmText("已遇见 $metCount / ${farmAnimals.size} 位  ·  好朋友 $friendCount / ${farmAnimals.size}")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "all" to "全部",
                                    FarmHabitat.POND.id to "池塘",
                                    FarmHabitat.MEADOW.id to "草地",
                                    FarmHabitat.BARN.id to "谷仓",
                                    FarmHabitat.YARD.id to "院子"
                                ).forEach { (id, label) ->
                                    FarmButton(
                                        label,
                                        Modifier.weight(1f),
                                        if (selectedHabitat == id) Ink.ButterTape else Ink.PaperSheetWarm
                                    ) { selectedHabitat = id }
                                }
                            }
                            val shown = farmAnimals.filter { selectedHabitat == "all" || it.habitat.id == selectedHabitat }
                            shown.chunked(3).forEach { rowItems ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { animal ->
                                        val tier = animal.masteryTier(profile)
                                        val cardBg = when (tier) {
                                            FarmMasteryTier.FRIEND -> Ink.ButterTape
                                            FarmMasteryTier.MET -> Ink.PaperSheetWarm
                                            FarmMasteryTier.LOCKED -> Ink.PaperFoldBack.copy(alpha = 0.55f)
                                        }
                                        Column(
                                            Modifier.weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(cardBg)
                                                .then(
                                                    if (tier == FarmMasteryTier.FRIEND)
                                                        Modifier.border(2.dp, Ink.TerracottaHero, RoundedCornerShape(18.dp))
                                                    else Modifier
                                                )
                                                .bouncyClickable(
                                                    onClickLabel = if (tier == FarmMasteryTier.LOCKED) "待解锁朋友" else animal.name,
                                                    playSound = false
                                                ) {
                                                    if (tier != FarmMasteryTier.LOCKED) {
                                                        onAnimal(animal, false)
                                                    }
                                                    detailAnimal = animal
                                                }
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (tier == FarmMasteryTier.LOCKED) {
                                                Box(
                                                    Modifier
                                                        .size(58.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Ink.PaperSheetWarm.copy(alpha = 0.72f))
                                                        .border(1.5.dp, Ink.InkSecondary.copy(alpha = 0.25f), RoundedCornerShape(50)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("?", fontFamily = PearlDisplayFont, fontSize = 24.sp, color = Ink.InkSecondary)
                                                }
                                            } else {
                                                PaperSprite(
                                                    "char_${animal.id}_" + if (tier == FarmMasteryTier.FRIEND) "happy" else "idle",
                                                    Modifier.size(58.dp),
                                                    animal.name
                                                )
                                            }
                                            Text(
                                                if (tier == FarmMasteryTier.LOCKED) "???" else animal.english,
                                                fontFamily = PearlDisplayFont,
                                                fontSize = 13.sp,
                                                color = if (tier == FarmMasteryTier.LOCKED) Ink.InkSecondary else Ink.InkPrimary
                                            )
                                            Text(
                                                when (tier) {
                                                    FarmMasteryTier.FRIEND -> "${animal.name} ⭐"
                                                    FarmMasteryTier.MET -> "${animal.name} ✓"
                                                    FarmMasteryTier.LOCKED -> "待解锁"
                                                },
                                                fontFamily = PearlBodyFont,
                                                fontSize = 11.sp,
                                                color = Ink.InkSecondary
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            FarmButton("♫  听完整儿歌", Modifier.fillMaxWidth(), Ink.SkyPaper, onClick = onSong)
                            detailAnimal?.let { animal ->
                                FarmAnimalDetailDialog(
                                    animal = animal,
                                    tier = animal.masteryTier(profile),
                                    onPlaySound = { onAnimal(animal, false) },
                                    onPlayDemo = { onAnimal(animal, true) },
                                    onStartCourse = {
                                        detailAnimal = null
                                        onCourse(animal.soloCourse)
                                    },
                                    onDismiss = { detailAnimal = null }
                                )
                            }
                        }
                        FarmPage.HISTORY -> {
                            FarmText("家人交接", true)
                            FarmText(journal.handoff() ?: "第一次来，先陪宝宝认识小鸭吧")
                            FarmButton("接着玩 · ${journal.recommend().title}", Modifier.fillMaxWidth(), Ink.MintFelt) {
                                onCourse(journal.recommend())
                            }
                            FarmText("最近 ${journal.visits.size} 段 · 点开可以补记或更正")
                            FarmText("只统计家人看到的表现。同轮示范、没看清和屏幕点选不计入独立完成。")
                            val goals = journal.visits.flatMap { it.trials }.distinctBy { it.targetId to it.task }
                            goals.forEach { trial ->
                                val (ok, total) = journal.evidence(trial.targetId, trial.task)
                                val score = if (total == 0) "暂无独立观察" else "自己做了 $ok / $total 次"
                                FarmText("${trial.goalTitle} · $score")
                            }
                            journal.visits.forEach { visit ->
                                key(visit.id) {
                                    var open by rememberSaveable { mutableStateOf(false) }
                                    val summary = when {
                                        !visit.completed -> "提前结束"
                                        visit.trials.isEmpty() -> "自由玩"
                                        visit.trials.any { it.outcome != null } -> "已观察"
                                        else -> "待观察"
                                    }
                                    FarmButton("${visit.date.drop(5)}  ${visit.course.title} · $summary",
                                        Modifier.fillMaxWidth(), Ink.PaperSheetWarm) { open = !open }
                                    if (open) {
                                        FarmText("${visit.date} · 玩了 ${visit.seconds} 秒" +
                                            if (visit.stars > 0) "  ⭐ +${visit.stars}" else "")
                                        ObservationCard(visit, onObserve)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FarmButton("返回", Modifier.fillMaxWidth(), Ink.PaperSheetWarm, onClick = onClose)
    }
}

private val FarmTrial.goalTitle get() = when (task) {
    FarmStageMode.MEMORY_FIND -> "认知 · 记位置"
    FarmStageMode.TABLE_GIVE -> "认知 · 实物分碗"
    FarmStageMode.BOWL_SHARE -> "认知 · 屏幕分碗"
    FarmStageMode.LISTEN_MOVE -> "英语 · 学${animal}动"
    else -> "英语 · 找$animal"
}

@Composable
internal fun ObservationCard(visit: FarmVisit, onObserve: Observe) {
    visit.trials.forEachIndexed { i, trial ->
        val detail = when (trial.firstTap) {
            "TIMEOUT" -> "没有点屏"
            "CORRECT" -> "首次点中"
            "WRONG" -> "首次点了另一边"
            "REPEATED" -> "曾送给同一位"
            "PAIRED" -> "两位都有碗"
            else -> null
        }
        FarmText(listOfNotNull(if (visit.trials.size > 1) "第 ${i+1} 次" else null, trial.goalTitle,
                if (trial.sameSessionDemoShown) "本轮已示范或复听" else null, detail).joinToString(" · "))
        FarmText(trial.question, true)
        listOf(FarmOutcome.INDEPENDENT, FarmOutcome.PROMPTED, FarmOutcome.TRY_AGAIN, FarmOutcome.NOT_OBSERVED)
            .chunked(2).forEach { choices ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { choice ->
                        val checked = trial.outcome == choice
                        FarmButton((if (checked) "✓ " else "") + choice.label, Modifier.weight(1f),
                            if (checked) Ink.MintFelt else Ink.PaperSheetWarm) {
                            onObserve(visit.id, trial.stepId, if (checked) null else choice)
                        }
                    }
                }
            }
        if (trial.outcome != null) FarmText("已记下，再点选中项可删除")
    }
}

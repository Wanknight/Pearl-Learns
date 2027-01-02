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
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex

@Composable
internal fun PaperSprite(id: String, modifier: Modifier, label: String? = null) {
    val context = LocalContext.current
    val bitmap = remember(id, context) { FarmSpriteLoader.load(context, id) }
    if (bitmap != null) Image(bitmap, label, modifier)
    else Text(when {
        "duck" in id -> "🦆"
        "pig" in id -> "🐷"
        "cow" in id -> "🐮"
        "horse" in id -> "🐴"
        "sheep" in id -> "🐑"
        "rooster" in id -> "🐓"
        "dog" in id -> "🐶"
        "cat" in id -> "🐱"
        "frog" in id -> "🐸"
        "barn" in id -> "🏠"
        "bowl" in id -> "🥣"
        else -> "🌿"
    }, fontSize = 52.sp)
}

@Composable
private fun Animal(id: String, happy: Boolean, modifier: Modifier) {
    PaperSprite("char_${id}_" + if (happy) "happy" else "idle", modifier)
}

@Composable
internal fun FarmStage(
    state: FarmSessionState,
    animate: Boolean,
    onChoice: (Boolean) -> Unit,
    onBowl: (Int, String?) -> Unit,
    onAnimal: (String) -> Unit
) {
    val step = state.currentStep ?: return
    val motion = if (animate && !state.isPaused) {
        val clock = rememberInfiniteTransition(label = "farm")
        clock.animateFloat(-1f, 1f, infiniteRepeatable(
            tween(if (step.mode == FarmStageMode.WADDLE_WALK) 450 else 940, easing = EaseInOutSine),
            RepeatMode.Reverse), label = "sway")
    } else remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth * .80f, maxHeight * .90f, 335.dp)
        when (step.mode) {
            FarmStageMode.OPEN_HIDE, FarmStageMode.INTRO_MEET, FarmStageMode.POND_HOME,
            FarmStageMode.WADDLE_WALK -> {
                val walk = step.mode == FarmStageMode.WADDLE_WALK
                val pond = step.mode == FarmStageMode.POND_HOME
                val opening = step.mode == FarmStageMode.OPEN_HIDE
                var taps by remember { mutableIntStateOf(0) }
                Box(Modifier.size(size).then(if (walk) Modifier else Modifier.bouncyClickable(
                    playSound = false, onClickLabel = step.animalName) {
                    taps++
                    if (state.canInteract && !opening && !pond) onAnimal(step.targetAnimal)
                }), contentAlignment = Alignment.Center) {
                    if (pond) {
                        PaperSprite("prop_pond", Modifier.fillMaxWidth().offset(y = size * .16f))
                        if (animate) PondRippleOverlay(taps + 1, Modifier.fillMaxSize())
                    }
                    val isBarn = step.propType == FarmPropType.BARN
                    Animal(step.targetAnimal, walk || pond || taps > 0,
                        Modifier.size(size * if (walk) .80f else .62f)
                            .offset(y = size * when {
                                opening && isBarn -> -.18f
                                opening -> -.03f
                                walk -> 0f
                                pond -> -.12f
                                isBarn -> -.16f
                                else -> -.06f
                            }).graphicsLayer {
                                rotationZ = motion.value * when {
                                    walk && step.targetAnimal == "rooster" -> 9f
                                    walk -> 12f
                                    else -> 4f
                                }
                                if (walk && step.targetAnimal in listOf("duck", "cow", "dog", "cat")) {
                                    translationX = motion.value * size.toPx() * if (step.targetAnimal == "duck") .12f else .08f
                                }
                                if (walk && step.targetAnimal in listOf("pig", "horse", "sheep", "rooster", "frog")) {
                                    val bounce = when (step.targetAnimal) {
                                        "frog" -> 22.dp
                                        "horse", "sheep" -> 18.dp
                                        else -> 12.dp
                                    }
                                    translationY = -kotlin.math.abs(motion.value) * bounce.toPx()
                                }
                            })
                    if (!walk && !pond) {
                        PaperSprite(
                            step.propType.spriteName,
                            Modifier.fillMaxWidth(if (isBarn) 0.84f else 1f)
                                .offset(y = size * if (opening) (if (isBarn) .14f else .07f) else (if (isBarn) .24f else .25f))
                                .graphicsLayer { rotationZ = motion.value * if (isBarn) 2f else 4f }
                        )
                        if (animate) LeafPuffOverlay(taps, Modifier.fillMaxSize())
                    }
                }
            }
            FarmStageMode.TEACHER_BOARD, FarmStageMode.MEMORY_FIND, FarmStageMode.MEMORY_PEEK,
            FarmStageMode.PAIR_INTRO, FarmStageMode.FIND_IN_BUSH, FarmStageMode.GOODBYE -> {
                if (state.courseId == FarmCourseId.BOWL_SHARE) {
                    BowlTable(state, onBowl)
                    return@BoxWithConstraints
                }
                val teacher = step.mode == FarmStageMode.TEACHER_BOARD
                if (teacher && step.boardAnimals.size > 2) {
                    val columns = 3
                    val rows = step.boardAnimals.chunked(columns)
                    val cardSize = minOf(
                        (maxWidth - 28.dp) / columns,
                        (maxHeight - 28.dp) / rows.size,
                        148.dp
                    )
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        rows.forEach { rowAnimals ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowAnimals.forEach { id ->
                                    val info = findFarmAnimal(id)
                                    val picked = id in state.teacherPicks
                                    var taps by remember { mutableIntStateOf(0) }
                                    val happy = picked || taps > 0
                                    val scale by animateFloatAsState(
                                        if (happy && animate) 1.09f else 1f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "board_$id"
                                    )
                                    Column(
                                        Modifier.size(cardSize)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(if (picked) Ink.ButterTape else Ink.PaperSheetWarm)
                                            .bouncyClickable(
                                                enabled = !state.isPaused,
                                                playSound = false,
                                                onClickLabel = info.name
                                            ) {
                                                taps++
                                                onAnimal(id)
                                            }
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Animal(
                                            id,
                                            happy,
                                            Modifier.weight(1f).aspectRatio(1f).graphicsLayer {
                                                scaleX = scale
                                                scaleY = scale
                                                rotationZ = if (picked) motion.value * 4f else 0f
                                            }
                                        )
                                        Text(
                                            "${info.english} · ${info.name}",
                                            color = Ink.InkPrimary,
                                            fontFamily = PearlDisplayFont,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                    return@BoxWithConstraints
                }
                val isBarn = step.propType == FarmPropType.BARN
                val tile = minOf(maxWidth * .47f, maxHeight * .80f, 246.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(true, false).forEach { left ->
                        val id = if (left) state.leftAnimalId else state.rightAnimalId
                        val animalInfo = findFarmAnimal(id)
                        val correctSide = left == state.targetOnLeft
                        val revealed = state.revealState in listOf("FOUND", "TIMEOUT_REVEAL")
                        val wrong = !correctSide && state.revealState == "WRONG_POP"
                        val hidden = step.mode == FarmStageMode.MEMORY_FIND && !revealed && !wrong
                        val name = if (hidden) (if (left) "左边${step.propType.label}" else "右边${step.propType.label}")
                            else animalInfo.name
                        var taps by remember { mutableIntStateOf(0) }
                        val happy = (revealed && correctSide) || (teacher && taps > 0) || step.mode == FarmStageMode.GOODBYE
                        val scale by animateFloatAsState(if (happy && animate) 1.15f else 1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "peek")
                        Box(Modifier.size(tile).then(if (teacher)
                            Modifier.clip(RoundedCornerShape(30.dp)).background(Ink.PaperSheetWarm)
                            else Modifier).bouncyClickable(
                            enabled = (step.isChoice && !revealed || teacher) && !state.isPaused,
                            playSound = false, onClickLabel = name
                        ) {
                            taps++
                            if (teacher) onAnimal(id) else onChoice(left)
                        }, contentAlignment = Alignment.Center) {
                            if (!hidden) Animal(id, happy, Modifier.size(tile * .72f)
                                .offset(y = tile * if (happy) -.18f else -.10f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    rotationZ = if (wrong) -16f else motion.value * 3f
                                })
                            if (teacher) {
                                Text(animalInfo.english, color = Ink.InkPrimary,
                                    fontFamily = PearlDisplayFont, fontSize = 18.sp,
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
                            } else {
                                PaperSprite(
                                    step.propType.spriteName,
                                    Modifier.size(tile * if (isBarn) .82f else 1f)
                                        .offset(y = if (hidden) 0.dp else tile * if (isBarn) .28f else .30f)
                                )
                            }
                            if (animate) LeafPuffOverlay(taps + if (happy) 1 else 0, Modifier.fillMaxSize())
                        }
                    }
                }
                if (step.isChoice && state.canInteract && state.revealState == "HIDDEN") {
                    FarmLabel(
                        "👆 点一点藏着的朋友！",
                        Ink.PaperSheetCream.copy(alpha = 0.92f),
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                    )
                }
            }
            FarmStageMode.BOWL_SHARE -> BowlTable(state, onBowl)
            FarmStageMode.LISTEN_MOVE, FarmStageMode.TABLE_SETUP, FarmStageMode.TABLE_GIVE,
            FarmStageMode.TABLE_CHECK -> {
                val setup = step.mode == FarmStageMode.TABLE_SETUP
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (setup) {
                        Text("🧸    🧸", fontSize = (size.value * .22f).sp)
                        Text("🥣  🥣  🥣", fontSize = (size.value * .16f).sp)
                    } else {
                        Text(if (step.mode == FarmStageMode.LISTEN_MOVE) "👂" else "🧸", fontSize = 62.sp)
                        FarmLabel("放下手机，和宝宝一起玩", Ink.MintFelt)
                    }
                }
            }
        }
    }
}

/** Drag is hit-tested against the actual two slots, in root pixels. Never infer a destination. */
@Composable
private fun BowlTable(state: FarmSessionState, onBowl: (Int, String?) -> Unit) {
    val slots = remember { mutableMapOf<String, Rect>() }
    val enabled = state.canInteract && state.assignedBowlCount < 2
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val slot = minOf(maxWidth * .43f, maxHeight * .55f, 205.dp)
        val bowl = minOf(maxWidth * .28f, maxHeight * .29f, 106.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("duck", "pig").forEach { id ->
                    val served = if (id == "duck") state.duckHasBowl else state.pigHasBowl
                    Box(Modifier.size(slot).onGloballyPositioned { slots[id] = it.boundsInRoot() }
                        .bouncyClickable(enabled = enabled, playSound = false,
                            onClickLabel = if (id == "duck") "送给小鸭" else "送给小猪") {
                            onBowl(state.selectedBowl ?: -1, id)
                        }, contentAlignment = Alignment.TopCenter) {
                        Animal(id, served, Modifier.size(slot * .74f))
                        Box(Modifier.align(Alignment.BottomCenter).size(slot * .60f, slot * .35f)
                            .clip(RoundedCornerShape(24.dp)).background(Ink.PaperSheetWarm.copy(alpha = .75f))) {
                            if (served) PaperSprite("prop_wood_bowl", Modifier.fillMaxSize(), "分好了")
                        }
                    }
                }
            }
            if (enabled) {
                FarmLabel(
                    "👇 先点下面的碗，再点朋友（也可直接拖过去）",
                    Ink.PaperSheetCream.copy(alpha = 0.92f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(3) { index ->
                    val available = index !in state.usedBowls
                    val selected = state.selectedBowl == index
                    var drag by remember { mutableStateOf(Offset.Zero) }
                    var center by remember { mutableStateOf(Offset.Zero) }
                    val latest by rememberUpdatedState(onBowl)
                    Box(Modifier.size(bowl).zIndex(if (drag != Offset.Zero) 1f else 0f)
                        .onGloballyPositioned { center = it.boundsInRoot().center }
                        .then(if (enabled && available) Modifier.pointerInput(index, state.activeToken, available) {
                            detectDragGestures(
                                onDragCancel = { drag = Offset.Zero },
                                onDragEnd = {
                                    val hit = slots.entries.firstOrNull { (center + drag) in it.value }?.key
                                    drag = Offset.Zero
                                    if (hit != null) latest(index, hit)
                                }
                            ) { change, amount -> change.consume(); drag += amount }
                        } else Modifier)
                        .bouncyClickable(enabled = enabled && available, playSound = false, onClickLabel = "选一个碗") {
                            onBowl(index, null)
                        }, contentAlignment = Alignment.Center) {
                        if (available) PaperSprite("prop_wood_bowl", Modifier.fillMaxSize()
                            .graphicsLayer { translationX = drag.x; translationY = drag.y }
                            .then(if (selected) Modifier.border(3.dp, Ink.ButterTape, RoundedCornerShape(22.dp))
                            else Modifier), if (state.assignedBowlCount == 2) "多出来的空碗" else "小木碗")
                    }
                }
            }
        }
    }
}

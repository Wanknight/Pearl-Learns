package com.example.myapp.runtime

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.WashiTapeBadge
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QuizChoiceOption(
    val commandKey: String,
    val englishTitle: String,
    val chineseSubtitle: String,
    val isTarget: Boolean
)

@Composable
fun TprListeningChallengeCard(
    scene: CourseScene,
    item: SceneItem,
    babyAgeMonths: Int,
    isPlaying: Boolean,
    isCompleted: Boolean,
    onReplayAudio: () -> Unit,
    onSolvedAndAdvance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var useQuizMode by remember(babyAgeMonths >= 20) {
        mutableStateOf(babyAgeMonths >= 20)
    }
    var isFlipRevealed by remember(scene.sceneId, item.itemId) {
        mutableStateOf(false)
    }
    var solvedChoice by remember(scene.sceneId, item.itemId) {
        mutableStateOf(false)
    }
    var gentleRetryHint by remember(scene.sceneId, item.itemId) {
        mutableStateOf(false)
    }
    val wrongShakeX = remember(scene.sceneId, item.itemId) { Animatable(0f) }

    LaunchedEffect(solvedChoice) {
        if (solvedChoice) {
            delay(680L)
            onSolvedAndAdvance()
        }
    }

    val choices = remember(scene.sceneId, item.itemId) {
        val targetMeta = TprIllustrationResolver.resolveMeta(item.commandKey)
        val siblingCandidate = scene.items
            .firstOrNull { other ->
                other.itemId != item.itemId &&
                    !other.commandKey.equals(item.commandKey, ignoreCase = true)
            }
        val distractorChoice = if (siblingCandidate != null) {
            QuizChoiceOption(
                commandKey = siblingCandidate.commandKey,
                englishTitle = siblingCandidate.title,
                chineseSubtitle = siblingCandidate.subtitleCn,
                isTarget = false
            )
        } else {
            val fallbackKey = TprIllustrationResolver.allSampleDistractorKeys().first { candidate ->
                val meta = TprIllustrationResolver.resolveMeta(candidate)
                !candidate.equals(item.commandKey, ignoreCase = true) &&
                    (meta.origamiKind != targetMeta.origamiKind || meta.illustrationType != targetMeta.illustrationType)
            }
            val fbMeta = TprIllustrationResolver.resolveMeta(fallbackKey)
            QuizChoiceOption(
                commandKey = fallbackKey,
                englishTitle = fbMeta.englishDisplay,
                chineseSubtitle = fbMeta.chineseLabel,
                isTarget = false
            )
        }

        val targetChoice = QuizChoiceOption(
            commandKey = item.commandKey,
            englishTitle = item.title,
            chineseSubtitle = item.subtitleCn,
            isTarget = true
        )

        val placeTargetFirst = ((scene.sceneId + item.itemId).hashCode() and 1) == 0
        if (placeTargetFirst) {
            listOf(targetChoice, distractorChoice)
        } else {
            listOf(distractorChoice, targetChoice)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WashiTapeBadge(
                text = if (useQuizMode) "🎯 听声音点选贴纸" else "👨‍👩‍👧 听声音亲子翻卡",
                tapeColor = CraftedPalette.ButterTape
            )

            Box(
                modifier = Modifier
                    .bouncyClickable { useQuizMode = !useQuizMode }
                    .clip(RoundedCornerShape(14.dp))
                    .background(PictureBookUiConstants.CARD_SURFACE)
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (useQuizMode) "切为亲子翻卡" else "切为点选挑战",
                    fontFamily = PearlBodyFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                )
            }
        }

        if (useQuizMode) {
            Text(
                text = when {
                    solvedChoice -> "太棒啦！找到「${item.subtitleCn.ifBlank { item.title }}」啦！"
                    gentleRetryHint -> "没关系，小耳朵再听一遍，点点另一张贴纸吧！"
                    else -> "听一听小珍珠唱的是哪张动作贴纸？点一点它！"
                },
                fontFamily = PearlBodyFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = when {
                    solvedChoice -> PictureBookUiConstants.SUCCESS_TEXT_COLOR
                    gentleRetryHint -> PictureBookUiConstants.ACCENT_TEXT_COLOR
                    else -> PictureBookUiConstants.TEXT_COLOR
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                choices.forEach { option ->
                    val meta = remember(option.commandKey) {
                        TprIllustrationResolver.resolveMeta(option.commandKey)
                    }
                    val isWinner = solvedChoice && option.isTarget
                    val winScale by animateFloatAsState(
                        targetValue = if (isWinner) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "quizWinScale"
                    )

                    PictureBookBaseCard(
                        size = CardSize.MEDIUM,
                        paperColor = if (isWinner) CraftedPalette.MintFelt else CraftedPalette.PaperSheetWarm,
                        onClick = {
                            if (solvedChoice) return@PictureBookBaseCard
                            if (option.isTarget) {
                                gentleRetryHint = false
                                solvedChoice = true
                                SoundEffectManager.playSparkle(context, ascendingStep = 3)
                            } else {
                                gentleRetryHint = true
                                onReplayAudio()
                                scope.launch {
                                    wrongShakeX.snapTo(0f)
                                    wrongShakeX.animateTo(-10f, tween(55))
                                    wrongShakeX.animateTo(10f, tween(55))
                                    wrongShakeX.animateTo(-6f, tween(50))
                                    wrongShakeX.animateTo(0f, tween(50))
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = winScale
                                scaleY = winScale
                                if (!option.isTarget) {
                                    translationX = wrongShakeX.value.dp.toPx()
                                }
                            }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(meta.accentColor.copy(alpha = 0.78f))
                                    .border(3.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (meta.illustrationType != ActionIllustrationType.NONE) {
                                    Week1ActionIllustration(
                                        type = meta.illustrationType,
                                        isPlaying = isPlaying,
                                        size = 104.dp
                                    )
                                } else {
                                    OrigamiVocabIllustration(
                                        kind = meta.origamiKind,
                                        isPlaying = isPlaying,
                                        size = 102.dp
                                    )
                                }
                            }

                            Text(
                                text = option.englishTitle,
                                fontFamily = PearlBodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = PictureBookUiConstants.TEXT_COLOR,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isWinner) {
                                WashiTapeBadge(
                                    text = "⭐ ${option.chineseSubtitle.ifBlank { "答对啦" }}",
                                    tapeColor = CraftedPalette.ButterTape
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (!isFlipRevealed) {
                PictureBookBaseCard(
                    size = CardSize.LARGE,
                    onClick = { isFlipRevealed = true },
                    paperColor = CraftedPalette.PaperSheetWarm,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PearlMascotAvatar(mood = PearlMood.LISTEN, size = 128.dp)
                        Text(
                            text = "小耳朵仔细听，做出动作后点卡揭晓！",
                            fontFamily = PearlDisplayFont,
                            fontSize = 21.sp,
                            color = PictureBookUiConstants.TEXT_COLOR,
                            textAlign = TextAlign.Center
                        )
                        if (item.parentHint.isNotBlank()) {
                            Text(
                                text = "家长提示：${item.subtitleCn}（${item.parentHint}）",
                                fontFamily = PearlBodyFont,
                                fontSize = 14.sp,
                                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                PictureBookFlashCard(
                    item = item,
                    isPlaying = isPlaying,
                    isCompleted = isCompleted,
                    bilingualLyric = null
                )
            }
        }
    }
}

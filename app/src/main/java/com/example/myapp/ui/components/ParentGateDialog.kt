package com.example.myapp.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import kotlin.random.Random

private data class MathChallenge(
    val prompt: String,
    val answer: Int,
    val choices: List<Int>
)

private fun generateMathChallenge(seedBump: Int): MathChallenge {
    val rnd = Random(System.currentTimeMillis() + seedBump)
    val a = rnd.nextInt(4, 10)
    val b = rnd.nextInt(3, 10)
    val answer = a + b
    val distractors = mutableSetOf<Int>()
    while (distractors.size < 5) {
        val candidate = (answer + rnd.nextInt(-4, 5)).coerceAtLeast(2)
        if (candidate != answer) distractors.add(candidate)
    }
    return MathChallenge(
        prompt = "$a + $b = ?",
        answer = answer,
        choices = (distractors + answer).shuffled(rnd)
    )
}

/**
 * 家长防误触验证门禁弹窗：
 * - 通过 6 选 1 算术题防止 1-3 岁儿童误触退出 App、跳过课程或修改设置
 */
@Composable
fun ParentGateDialog(
    title: String = "家长确认",
    subtitle: String = "为防止宝宝误触操作，请家长先回答下方小算术题：",
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var seedBump by remember { mutableIntStateOf(0) }
    val challenge = remember(seedBump) { generateMathChallenge(seedBump) }
    var wrongHint by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PictureBookUiConstants.PAPER_BACKGROUND,
        title = {
            Text(
                text = "🔒 $title",
                fontFamily = PearlDisplayFont,
                fontSize = 22.sp,
                color = PictureBookUiConstants.TEXT_COLOR
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = subtitle,
                    fontFamily = PearlBodyFont,
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(
                            1.5.dp,
                            PictureBookUiConstants.PRIMARY_COLOR.copy(alpha = 0.5f),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = challenge.prompt,
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                }

                if (wrongHint) {
                    Text(
                        text = "答案不对哦，已换了一题，请家长再选一次",
                        fontFamily = PearlBodyFont,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.ERROR_TEXT_COLOR,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3x2 选项网格
                challenge.choices.chunked(3).forEach { rowChoices ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowChoices.forEach { option ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .bouncyClickable {
                                        if (option == challenge.answer) {
                                            onVerified()
                                        } else {
                                            wrongHint = true
                                            seedBump++
                                        }
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(
                                        1.dp,
                                        PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f),
                                        RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.toString(),
                                    fontFamily = PearlBodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "返回继续学习",
                    fontFamily = PearlDisplayFont,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                )
            }
        }
    )
}

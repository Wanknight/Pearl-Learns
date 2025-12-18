package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PictureBookBaseCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .drawBehind {
                // 绘制手绘笔触轮廓
                drawCardStroke()
            },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS),
        colors = CardDefaults.cardColors(containerColor = PictureBookUiConstants.PAPER_BACKGROUND),
        elevation = CardDefaults.cardElevation(
            defaultElevation = PictureBookUiConstants.SHADOW_ELEVATION,
            pressedElevation = PictureBookUiConstants.SHADOW_ELEVATION * 2
        )
    ) {
        content()
    }
}

@Composable
fun PictureBookCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)? = null
) {
    PictureBookBaseCard(
        modifier = modifier
            .width(200.dp)
            .height(280.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // 绘本插画区域（占位，实际使用时替换为Image）
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .padding(16.dp)
                    .drawBehind {
                        // 绘制插画占位区域
                        drawRoundRect(
                            color = PictureBookUiConstants.PRIMARY_COLOR.copy(alpha = 0.2f),
                            size = size,
                            cornerRadius = CornerRadius(24.dp.toPx())
                        )
                        // 绘制插画手绘边框
                        drawRoundRect(
                            color = PictureBookUiConstants.STROKE_COLOR,
                            size = size,
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
                            )
                        )
                    }
            )

            // 绘本标题（手写字体）
            Text(
                text = title,
                fontSize = 20.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 可选内容（比如“翻页”按钮）
            content?.invoke()
        }
    }
}

// 绘制卡片笔触轮廓的扩展函数
private fun DrawScope.drawCardStroke() {
    val rect = Rect(
        offset = Offset(PictureBookUiConstants.STROKE_WIDTH.toPx() / 2, PictureBookUiConstants.STROKE_WIDTH.toPx() / 2),
        size = Size(
            width = size.width - PictureBookUiConstants.STROKE_WIDTH.toPx(),
            height = size.height - PictureBookUiConstants.STROKE_WIDTH.toPx()
        )
    )
    
    // 绘制手绘笔触轮廓
    drawRoundRect(
        color = PictureBookUiConstants.STROKE_COLOR,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(PictureBookUiConstants.CARD_CORNER_RADIUS.toPx()),
        style = Stroke(
            width = PictureBookUiConstants.STROKE_WIDTH.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 8f), 0f) // 手绘虚线笔触
        )
    )
}